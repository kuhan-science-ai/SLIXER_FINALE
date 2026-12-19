# Slixer Finale backend deployment

New isolated resources created for this app:

- Supabase: `slixer_finale`, project ref `huuehpjdsbepvbhhphpd` (Tokyo)
- LiveKit: `slixer_finale`, project ID `p_2hehenfxkmp` (Frankfurt)
- Cloudflare Worker: `slixer-finale-backend.kuhan200973.workers.dev`

The similarly named pre-existing projects were left untouched.

## Supabase

1. In Supabase SQL Editor for `slixer_finale`, run `supabase/migrations/20261213000000_slixer_finale.sql`.
2. Run `supabase/migrations/20261214000000_user_profiles.sql` to add unique usernames and display names.
3. Confirm Email signup is enabled in Auth settings. The Android app handles `slixer://auth/callback`.
4. Copy the project's public anon key (not the service role key) to `SLIXER_SUPABASE_ANON_KEY` in a local untracked `.env` file.

The migration keeps all message tables behind membership based RLS. The included SQL function `create_conversation(scope, title)` creates a conversation and its creator membership atomically. Use it instead of inserting a conversation row directly. Email confirmation is enabled by default in the new project, so confirm the Auth URL configuration before user signup.

## Cloudflare Worker

Install dependencies in `worker/`, then configure `SUPABASE_ANON_KEY`, `LIVEKIT_API_KEY`, and `LIVEKIT_API_SECRET` as Worker secrets. `SUPABASE_URL` and `LIVEKIT_URL` are Worker variables in `wrangler.toml`. Do not configure a service role key; request handling uses the caller's verified Supabase JWT and RLS. Deploy with `npm run deploy` from `worker/`.

The HTTP API provides `/health`, authenticated `/v1/conversations/global`, `/v1/messages` history/create, `/v1/messages/:id` edit/delete, and membership-checked `/v1/calls/token`. LiveKit credentials are only read by the Worker.

## Android

Set `SLIXER_API_URL` and `SLIXER_SUPABASE_ANON_KEY` in local Gradle properties or the CI secret store. Never put a Supabase service role key or LiveKit API secret in the Android app. Configure Supabase email confirmation redirect URLs and Android links before inviting users to register.

## Important current scope

The Android client subscribes to Supabase Realtime for global chat and uses the LiveKit Android SDK to join voice/video rooms with short-lived Worker-issued credentials. Test with a confirmed account and at least one other participant on a separate device.
