# ICHSCO Android

Android-first mobile client for community feed, messaging, billing, and notifications.

## Stack
- Kotlin + Jetpack Compose
- Retrofit + OkHttp
- Coroutines + Flow
- Room
- WorkManager
- Firebase Messaging

## Current Implementation
- Application shell with navigation and feature screens
- Secure session storage and auth header injection
- Mobile API contract interfaces under `/api/mobile/*`
- Feed + notifications cache with Room
- Periodic sync worker for fallback refresh
- FCM token registration service
- Upload policy guardrails for feed attachments

## API Contract Notes
All requests send `X-API-Version: mobile-v1` and expect envelope responses:

Success:
```json
{ "success": true, "data": {}, "meta": {} }
```

Failure:
```json
{ "success": false, "code": "SOME_CODE", "message": "Human readable", "errors": {} }
```

See `docs/ANDROID_IMPLEMENTATION.md` for detailed implementation and rollout sequencing.
