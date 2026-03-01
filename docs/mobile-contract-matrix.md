# Mobile Contract Matrix (Android)

Source of truth:
- `../ichsco-test/docs/mobile-api-contract.md`
- `../ichsco-test/docs/mobile-openapi.yaml`

## Cross-cutting contracts
- Base path: `/api/mobile/*` -> Implemented via Retrofit endpoint paths in `app/src/main/java/com/ichsco/android/core/network/MobileApis.kt`.
- Header: `X-API-Version: mobile-v1` -> Implemented in `VersionInterceptor`.
- Envelope shape (`success/data/meta` and `success/code/message/errors`) -> Enforced in `MobileEnvelope` + repository `requireData/requireSuccess` helpers.
- Auth header: Bearer token -> Implemented in `AuthHeaderInterceptor`.
- 401 handling: clear session and force re-auth -> Implemented in `UnauthorizedInterceptor` + session-observing navigation.

## Endpoints
- `POST /api/mobile/auth/login`: Implemented
- `POST /api/mobile/auth/logout`: Implemented
- `POST /api/mobile/auth/logout-all`: Implemented
- `GET /api/mobile/auth/notification-preferences`: Implemented
- `PUT /api/mobile/auth/notification-preferences`: Implemented
- `GET /api/mobile/me`: Implemented
- `GET /api/mobile/bootstrap`: Implemented

- `GET /api/mobile/feed/posts?limit=&cursor=&updated_after=`: Implemented
- `POST /api/mobile/feed/posts` (multipart + idempotency): Implemented
- `PATCH /api/mobile/feed/posts/{post}`: Implemented
- `DELETE /api/mobile/feed/posts/{post}`: Implemented
- `POST /api/mobile/feed/posts/{post}/like`: Implemented
- `DELETE /api/mobile/feed/posts/{post}/like`: Implemented
- `GET /api/mobile/feed/posts/{post}/comments?limit=&cursor=&updated_after=`: Implemented
- `POST /api/mobile/feed/posts/{post}/comments` (multipart + idempotency): Implemented
- `PATCH /api/mobile/feed/comments/{comment}`: Implemented
- `DELETE /api/mobile/feed/comments/{comment}`: Implemented
- `POST /api/mobile/feed/comments/{comment}/like`: Implemented
- `DELETE /api/mobile/feed/comments/{comment}/like`: Implemented

- `GET /api/mobile/messaging/conversations?limit=&cursor=&updated_after=`: Implemented
- `GET /api/mobile/messaging/conversations/{conversation}/messages`: Implemented
- `POST /api/mobile/messaging/conversations/{conversation}/read`: Implemented
- `GET /api/mobile/messaging/unread-summary`: Implemented
- `POST /api/mobile/messaging/conversations/direct`: Implemented
- `POST /api/mobile/messaging/conversations/group`: Implemented
- `POST /api/mobile/messaging/conversations/broadcast`: Implemented
- `GET /api/mobile/messaging/search`: Implemented
- `POST /api/mobile/messaging/conversations/{conversation}/messages`: Implemented

- `GET /api/mobile/invoices`: Implemented
- `GET /api/mobile/invoices/{invoice}`: Implemented
- `POST /api/mobile/invoices/{invoice}/pay-link`: Implemented
- `GET /api/mobile/invoices/{invoice}/payment-status`: Implemented

- `GET /api/mobile/notifications`: Implemented
- `POST /api/mobile/notifications/{notification}/read`: Implemented
- `POST /api/mobile/notifications/read-all`: Implemented

- `POST /api/mobile/devices/register` (idempotency): Implemented
- `POST /api/mobile/devices/unregister`: Implemented
- `POST /api/mobile/devices/heartbeat`: Implemented

- `GET /api/mobile/announcements`: Implemented
- `GET /api/mobile/events?from=&to=`: Implemented

## Notes
- DTOs in `MobileDtos.kt` use explicit `@Json(name=...)` mappings to match snake_case backend payloads.
- Feed and notifications are modeled as envelope `data` arrays with pagination in `meta` for feed.
