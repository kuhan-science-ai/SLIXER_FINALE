import { createClient } from "@supabase/supabase-js";
import { AccessToken } from "livekit-server-sdk";

interface Env {
  SUPABASE_URL: string;
  SUPABASE_ANON_KEY: string;
  LIVEKIT_URL: string;
  LIVEKIT_API_KEY: string;
  LIVEKIT_API_SECRET: string;
}

const json = (body: unknown, status = 200) => new Response(JSON.stringify(body), {
  status, headers: { "content-type": "application/json; charset=utf-8", "cache-control": "no-store" },
});

function supabase(env: Env, token?: string) {
  return createClient(env.SUPABASE_URL, env.SUPABASE_ANON_KEY, {
    auth: { persistSession: false, autoRefreshToken: false },
    global: token ? { headers: { Authorization: `Bearer ${token}` } } : undefined,
  });
}

async function requireUser(request: Request, env: Env) {
  const match = request.headers.get("Authorization")?.match(/^Bearer\s+(.+)$/i);
  if (!match) return { error: json({ error: "Authentication required" }, 401) } as const;
  const { data, error } = await supabase(env, match[1]).auth.getUser();
  if (error || !data.user) return { error: json({ error: "Invalid session" }, 401) } as const;
  return { user: data.user, client: supabase(env, match[1]) } as const;
}

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const url = new URL(request.url);
    if (request.method === "OPTIONS") return new Response(null, { status: 204, headers: { "access-control-allow-origin": "*", "access-control-allow-methods": "GET,POST,PUT,DELETE,OPTIONS", "access-control-allow-headers": "Authorization,Content-Type", "access-control-max-age": "86400" } });
    if (url.pathname === "/health" && request.method === "GET") return json({ status: "ok", service: "slixer-finale-backend" });

    const auth = await requireUser(request, env);
    if ("error" in auth) return auth.error!;

    try {
      if (url.pathname === "/v1/messages" && request.method === "GET") {
        const conversationId = url.searchParams.get("conversation_id");
        if (!conversationId) return json({ error: "conversation_id is required" }, 400);
        const before = url.searchParams.get("before");
        const limit = Math.max(1, Math.min(Number(url.searchParams.get("limit") ?? 50), 100));
        let query = auth.client.from("messages").select("id,conversation_id,sender_id,sender_label,body,created_at,reply_to_id,edited_at")
          .eq("conversation_id", conversationId).order("created_at", { ascending: true }).limit(limit);
        if (before) query = query.lt("created_at", new Date(Number(before)).toISOString());
        const { data, error } = await query;
        if (error) return json({ error: error.message }, 400);
        return json({ messages: data ?? [] });
      }

      if (url.pathname === "/v1/conversations/global" && request.method === "POST") {
        const { data, error } = await auth.client.rpc("ensure_global_chat");
        if (error) return json({ error: error.message }, 400);
        return json({ conversation_id: data });
      }

      if (url.pathname === "/v1/profile" && request.method === "GET") {
        const { data, error } = await auth.client.from("profiles").select("username,display_name").eq("user_id", auth.user.id).maybeSingle();
        if (error) return json({ error: error.message }, 400);
        return json({ profile: data });
      }

      if (url.pathname === "/v1/profile" && request.method === "PUT") {
        const body = await request.json() as { username?: string; display_name?: string };
        const username = body.username?.trim().replace(/^@/, "").toLowerCase();
        const displayName = body.display_name?.trim();
        if (!username || !/^[a-z0-9_.]{3,24}$/.test(username)) return json({ error: "Username must be 3–24 characters using lowercase letters, numbers, underscores, or periods." }, 400);
        if (!displayName || displayName.length > 48) return json({ error: "Display name must be between 1 and 48 characters." }, 400);
        const { data, error } = await auth.client.rpc("set_my_profile", { requested_username: username, requested_display_name: displayName });
        if (error) {
          if (error.code === "23505") return json({ error: "That username is already taken. Try another one." }, 409);
          return json({ error: error.message }, 400);
        }
        const profile = Array.isArray(data) ? data[0] : data;
        return json({ profile: profile ? { username: profile.username, display_name: profile.display_name } : null });
      }

      if (url.pathname === "/v1/messages" && request.method === "POST") {
        const body = await request.json() as { conversation_id?: string; body?: string; reply_to_id?: string };
        const messageBody = body.body?.trim();
        if (!body.conversation_id || !messageBody || messageBody.length > 10_000) return json({ error: "conversation_id and a message up to 10000 characters are required" }, 400);
        const { data: profile } = await auth.client.from("profiles").select("display_name").eq("user_id", auth.user.id).maybeSingle();
        const { data, error } = await auth.client.from("messages").insert({ conversation_id: body.conversation_id, sender_id: auth.user.id, sender_label: profile?.display_name ?? auth.user.email ?? "Member", body: messageBody, reply_to_id: body.reply_to_id ?? null }).select("id,conversation_id,sender_id,sender_label,body,created_at,reply_to_id,edited_at").single();
        if (error) return json({ error: error.message }, 400);
        return json({ message: data }, 201);
      }

      const edit = url.pathname.match(/^\/v1\/messages\/([^/]+)$/);
      if (edit && request.method === "PUT") {
        const body = await request.json() as { body?: string };
        const text = body.body?.trim();
        if (!text || text.length > 10_000) return json({ error: "A message up to 10000 characters is required" }, 400);
        const { data, error } = await auth.client.from("messages").update({ body: text, edited_at: new Date().toISOString() }).eq("id", edit[1]).eq("sender_id", auth.user.id).select("id").maybeSingle();
        if (error || !data) return json({ error: error?.message ?? "Message not found" }, 404);
        return json({ ok: true });
      }
      if (edit && request.method === "DELETE") {
        const { data, error } = await auth.client.from("messages").delete().eq("id", edit[1]).eq("sender_id", auth.user.id).select("id").maybeSingle();
        if (error || !data) return json({ error: error?.message ?? "Message not found" }, 404);
        return json({ ok: true });
      }

      if (url.pathname === "/v1/calls/token" && request.method === "POST") {
        if (!env.LIVEKIT_URL || !env.LIVEKIT_API_KEY || !env.LIVEKIT_API_SECRET) return json({ error: "Calling is not configured" }, 503);
        const body = await request.json() as { conversation_id?: string };
        const conversationId = body.conversation_id?.trim();
        if (!conversationId || !/^[0-9a-f-]{36}$/i.test(conversationId)) return json({ error: "A valid conversation_id is required" }, 400);
        const { data: membership, error: membershipError } = await auth.client.from("conversation_members").select("conversation_id").eq("conversation_id", conversationId).eq("user_id", auth.user.id).maybeSingle();
        if (membershipError || !membership) return json({ error: "You are not a member of this conversation" }, 403);
        const room = `slixer-${conversationId}`;
        const token = new AccessToken(env.LIVEKIT_API_KEY, env.LIVEKIT_API_SECRET, { identity: auth.user.id, name: String(auth.user.user_metadata.display_name ?? auth.user.email ?? "Member").slice(0, 64), ttl: "1h" });
        token.addGrant({ roomJoin: true, room, canPublish: true, canSubscribe: true, canPublishData: true });
        return json({ url: env.LIVEKIT_URL, token: await token.toJwt(), room });
      }
      return json({ error: "Not found" }, 404);
    } catch {
      return json({ error: "Request could not be processed" }, 500);
    }
  },
};
