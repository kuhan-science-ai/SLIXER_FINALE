# Slixer Android

Native Android foundation for Slixer, built with Kotlin, Jetpack Compose and Material 3. It is not a web wrapper. The project has no configured backend and the screens clearly identify sample content as preview data.

## Open and run

Open this folder in Android Studio, allow Gradle sync, then run the `app` configuration on an Android 8.0+ device or emulator. Java 17+ is required. The checked-in `gradle-wrapper.properties` pins Gradle; Android Gradle Plugin and libraries are pinned in `gradle/libs.versions.toml`.

To build from a terminal with a local Gradle installation: `gradle :app:assembleDebug`. To run unit tests: `gradle :app:testDebugUnitTest`.

## Current implementation

- Native Compose sign-in, registration and password reset forms with validation, connected to Supabase Auth with encrypted refresh-token storage.
- General and Anonymous spaces with independent selected navigation state, DM/group preview list, global chat and server/channel/voice/video navigation surfaces, anonymous discovery/profile/safety surfaces.
- Reusable message row and conversation UI. Authenticated message history and send/edit/delete API support is wired through Cloudflare; reply/reaction/attachment affordances are placeholders.
- Cloudflare Worker API with Supabase JWT verification, RLS scoped message operations, and short-lived LiveKit call token issuance. Android media/realtime clients remain to be added.
- Room persistence schema, account-scoped message DAO, memory cache, cache policy, cache-first repository, preloading limit, and realtime event sync handler.
- Hilt, DataStore, Room, OkHttp/Retrofit and Kotlin serialization foundations in the dependency catalog.

## Backend setup

The new `slixer_finale` Supabase project provides email auth and a membership-scoped message schema. The Cloudflare Worker verifies Supabase sessions for message sync/send/edit/delete and issues short-lived LiveKit room tokens. See [DEPLOYMENT.md](DEPLOYMENT.md) for project IDs, migration steps, and required secret configuration. Build with `-PSLIXER_API_URL=... -PSLIXER_SUPABASE_URL=... -PSLIXER_SUPABASE_ANON_KEY=...`.

The Android auth and message API clients are wired. Realtime message subscriptions and the LiveKit Android media SDK (including runtime mic/camera permissions) remain to be added before live message updates and audio/video calls work in the app.

## Android device

Enable developer options and USB debugging, connect the device, select it in Android Studio and run `app`. The app requests no microphone/camera permissions yet because calling is an integration boundary rather than a working call feature.
