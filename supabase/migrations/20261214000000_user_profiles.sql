create table if not exists public.profiles (
  user_id uuid primary key references auth.users(id) on delete cascade,
  username text not null,
  display_name text not null,
  updated_at timestamptz not null default now(),
  constraint profiles_username_format check (username ~ '^[a-z0-9_.]{3,24}$'),
  constraint profiles_display_name_length check (char_length(display_name) between 1 and 48)
);

create unique index if not exists profiles_username_unique_ci on public.profiles (lower(username));
alter table public.profiles enable row level security;

drop policy if exists profiles_select_self on public.profiles;
create policy profiles_select_self on public.profiles for select to authenticated using (user_id = auth.uid());

create or replace function public.set_my_profile(requested_username text, requested_display_name text)
returns table(username text, display_name text)
language plpgsql security definer set search_path = public
as $$
declare
  normalized_username text := lower(trim(both '@' from btrim(requested_username)));
  normalized_display_name text := btrim(requested_display_name);
begin
  if auth.uid() is null then raise exception 'Authentication required'; end if;
  if normalized_username !~ '^[a-z0-9_.]{3,24}$' then raise exception 'Invalid username'; end if;
  if char_length(normalized_display_name) not between 1 and 48 then raise exception 'Invalid display name'; end if;
  insert into public.profiles(user_id, username, display_name, updated_at)
  values (auth.uid(), normalized_username, normalized_display_name, now())
  on conflict (user_id) do update set username = excluded.username, display_name = excluded.display_name, updated_at = now();
  return query select p.username, p.display_name from public.profiles p where p.user_id = auth.uid();
end;
$$;

revoke all on function public.set_my_profile(text, text) from public, anon;
grant select on public.profiles to authenticated;
grant execute on function public.set_my_profile(text, text) to authenticated;
