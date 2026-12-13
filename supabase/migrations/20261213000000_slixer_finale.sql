create table if not exists public.conversations (
  id uuid primary key default gen_random_uuid(),
  scope text not null check (scope in ('general_dm','general_group','server_channel','global_chat','anonymous')),
  title text not null default '',
  created_by uuid not null references auth.users(id) on delete cascade,
  created_at timestamptz not null default now()
);

create table if not exists public.conversation_members (
  conversation_id uuid not null references public.conversations(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  joined_at timestamptz not null default now(),
  primary key (conversation_id, user_id)
);

create table if not exists public.messages (
  id uuid primary key default gen_random_uuid(),
  conversation_id uuid not null references public.conversations(id) on delete cascade,
  sender_id uuid not null references auth.users(id) on delete cascade,
  sender_label text not null,
  body text not null check (char_length(body) between 1 and 10000),
  reply_to_id uuid references public.messages(id) on delete set null,
  created_at timestamptz not null default now(),
  edited_at timestamptz
);

create index if not exists messages_conversation_created_idx on public.messages (conversation_id, created_at desc);

create or replace function public.is_conversation_member(target uuid)
returns boolean language sql stable security definer set search_path = public
as $$ select exists (select 1 from public.conversation_members where conversation_id = target and user_id = auth.uid()) $$;

create or replace function public.create_conversation(new_scope text, new_title text default '')
returns uuid language plpgsql security definer set search_path = public
as $$
declare conversation_id uuid;
begin
  if auth.uid() is null then raise exception 'Authentication required'; end if;
  if new_scope not in ('general_dm','general_group','server_channel','global_chat','anonymous') then raise exception 'Invalid conversation scope'; end if;
  insert into public.conversations(scope, title, created_by) values (new_scope, left(coalesce(new_title, ''), 120), auth.uid()) returning id into conversation_id;
  insert into public.conversation_members(conversation_id, user_id) values (conversation_id, auth.uid());
  return conversation_id;
end;
$$;

alter table public.conversations enable row level security;
alter table public.conversation_members enable row level security;
alter table public.messages enable row level security;

create policy conversations_select_member on public.conversations for select using (public.is_conversation_member(id) or created_by = auth.uid());
create policy conversations_insert_creator on public.conversations for insert with check (created_by = auth.uid());
create policy members_select_same_conversation on public.conversation_members for select using (public.is_conversation_member(conversation_id));
create policy messages_select_member on public.messages for select using (public.is_conversation_member(conversation_id));
create policy messages_insert_member on public.messages for insert with check (sender_id = auth.uid() and public.is_conversation_member(conversation_id));
create policy messages_update_sender on public.messages for update using (sender_id = auth.uid() and public.is_conversation_member(conversation_id)) with check (sender_id = auth.uid() and public.is_conversation_member(conversation_id));
create policy messages_delete_sender on public.messages for delete using (sender_id = auth.uid() and public.is_conversation_member(conversation_id));

grant select, insert, update, delete on public.conversations, public.messages to authenticated;
grant select on public.conversation_members to authenticated;
grant execute on function public.create_conversation(text, text) to authenticated;

create or replace function public.ensure_global_chat()
returns uuid language plpgsql security definer set search_path = public
as $$
declare cid uuid;
begin
  if auth.uid() is null then raise exception 'Authentication required'; end if;
  perform pg_advisory_xact_lock(731462);
  select id into cid from public.conversations where scope = 'global_chat' and title = 'Slixer Global Chat' order by created_at limit 1;
  if cid is null then
    insert into public.conversations(scope, title, created_by) values ('global_chat', 'Slixer Global Chat', auth.uid()) returning id into cid;
  end if;
  insert into public.conversation_members(conversation_id, user_id) values (cid, auth.uid()) on conflict do nothing;
  return cid;
end;
$$;
grant execute on function public.ensure_global_chat() to authenticated;

alter publication supabase_realtime add table public.messages;
