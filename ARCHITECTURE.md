# Architecture

The initial deliverable uses one Android Gradle module with package boundaries. This avoids premature module/plugin overhead while keeping subsystem contracts explicit; packages can become Gradle modules when ownership or release cadence warrants it.

## Dependencies

`feature → domain ← data`; UI code calls ViewModels/use cases/repositories, never Supabase, LiveKit, Room DAOs, or HTTP directly. `core` owns reusable design, local persistence, cache primitives, permissions and network configuration.

## Authentication

`domain.auth.AuthRepository` defines state, sign-in, registration, reset, restore and logout. `SupabaseAuthRepository` calls configured Supabase Auth endpoints and stores access/refresh tokens in Android encrypted preferences. Configuration is supplied through Gradle properties, not checked-in secrets.

## Messaging

`MessagingRepository` is the feature-facing contract. `SupabaseMessagingTransport` handles send/edit/delete and history sync through the authenticated Cloudflare Worker. Realtime event subscription and reactions are not implemented yet.

## Cache

`MemoryCache` is a bounded access-ordered cache keyed by account and conversation. `CachedMessageDao` stores account-scoped rows indexed by account, conversation and time. `MessagingRepositoryImpl.open` checks memory, then Room, and calls the transport only when no cached messages are present. `CachePolicy` varies retention by conversation scope. Logout integration must call cache and database account cleanup before exposing another account; secure database encryption/key management remains to be selected.

## Calling

`CallTransport` and `CallRepository` are separate from messaging. `LiveKitTokenTransport` obtains short-lived room credentials from the authenticated Worker. The LiveKit Android media SDK and microphone/camera controls still need implementation.

## Integration checklist

Provide deployed backend configuration; implement auth/session token storage and account cleanup; implement remote history and realtime transport; model reactions/attachments and delivery failures; add notification/work scheduling policy; implement LiveKit transport; complete permission UI; validate RLS and anonymous identity separation; then exercise offline, multi-account, lifecycle, and performance scenarios on devices.
