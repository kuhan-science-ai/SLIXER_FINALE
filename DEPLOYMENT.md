# Slixer Finale backend deployment

New isolated resources created for this app:

- Supabase: `slixer_finale`, project ref `huuehpjdsbepvbhhphpd` (Tokyo)
- LiveKit: `slixer_finale`, project ID `p_2hehenfxkmp` (Frankfurt)
- Cloudflare Worker: `slixer-finale-backend.kuhan200973.workers.dev`

The similarly named pre-existing projects were left untouched.

## Supabase

1. In Supabase SQL Editor for `slixer_finale`, run `supabase/migrations/20261213000000_slixer_finale.sql`.
2. Confirm Email signup is enabled in Auth settings. Use `slixer://auth/callback` only after the Android deep link is added.
3. Copy the project's public anon key (not the service role key) to `SLIXER_SUPABASE_ANON_KEY` in a local untracked `.env` file.

The migration keeps all message tables behind membership based RLS. The included SQL function `create_conversation(scope, title)` creates a conversation and its creator membership atomically. Use it instead of inserting a conversation row directly. Email confirmation is enabled by default in the new project, so confirm the Auth URL configuration before user signup.

## Cloudflare Worker

Install dependencies in `worker/`, then set secrets with `wrangler secret put` for `SUPABASE_ANON_KEY`, `SUPABASE_SERVICE_ROLE_KEY`, `LIVEKIT_URL`, `LIVEKIT_API_KEY`, and `LIVEKIT_API_SECRET`. The service role secret is currently reserved for future server-side admin workflows; request handling uses the caller's verified Supabase JWT and RLS. Deploy with `npm run deploy` from `worker/`.

The HTTP API provides `/health`, authenticated `/v1/messages` history/create, `/v1/messages/:id` edit/delete, and `/v1/calls/token`. LiveKit credentials are only read by the Worker.

## Android

Set `SLIXER_API_URL` and `SLIXER_SUPABASE_ANON_KEY` in local Gradle properties or the CI secret store. Never put a Supabase service role key or LiveKit API secret in the Android app. Configure Supabase email confirmation redirect URLs and Android links before inviting users to register.

## Important current scope

Realtime subscriptions and the Android LiveKit media SDK are separate client integrations and are not yet implemented by this foundation. The Worker API supplies the safe call-token tunnel; Android must connect using the returned URL/token and the official LiveKit SDK to make media calls. Likewise the message API supports sync/send/edit/delete while Supabase Realtime client subscription wiring is still required for live push updates.
