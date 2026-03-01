# Android Implementation Notes

## Architecture
- `app/`: app entrypoint, container, navigation host.
- `core/auth`: encrypted token storage.
- `core/network`: mobile API interfaces, DTOs, envelope, version header interceptor.
- `core/storage`: Room entities and DAOs for feed + notifications cache.
- `core/sync`: WorkManager periodic refresh worker.
- `core/notifications`: FCM token registration service.
- `core/design`: theme, tokens, and reusable UI components aligned to Laravel semantics.
- `feature/*`: Compose screens for auth/feed/messaging/billing/notifications/profile.

See `docs/STYLE_GUIDE.md` for the Laravel-to-Android design mapping and implementation rules.

## Implemented Contracts
- `POST /api/mobile/auth/login`
- `POST /api/mobile/auth/logout`
- `POST /api/mobile/auth/logout-all`
- `GET /api/mobile/me`
- `GET /api/mobile/bootstrap`
- `GET /api/mobile/feed/posts`
- `POST /api/mobile/feed/posts`
- `POST /api/mobile/feed/posts/{post}/like`
- `DELETE /api/mobile/feed/posts/{post}/like`
- `GET /api/mobile/messaging/unread-summary`
- `GET /api/mobile/invoices`
- `POST /api/mobile/invoices/{invoice}/pay-link`
- `GET /api/mobile/notifications`
- `POST /api/mobile/notifications/{notification}/read`
- `POST /api/mobile/notifications/read-all`
- `POST /api/mobile/devices/register`
- `POST /api/mobile/devices/unregister`

## Deep Links (App)
- `app://feed/post/{post_id}`
- `app://messages/conversation/{conversation_id}`
- `app://billing/invoice/{invoice_id}`
- `app://notifications`

## Security Defaults
- Token persisted in `EncryptedSharedPreferences`.
- Authorization bearer header injected centrally.
- Version header injected centrally.
- Sensitive values not logged intentionally in app code.

## Reliability Defaults
- WorkManager periodic fallback sync every 15 minutes.
- Feed and notifications cached to Room.
- FCM token refresh triggers device registration endpoint.

## Next Implementation Tasks
- Add realtime socket client + reconnect/delta-sync orchestration.
- Build complete feed thread/comment/reply/media upload UI.
- Implement invoice detail + Custom Tab payment return flow.
- Expand notifications deep-link routing and mark-read UX.
- Add instrumentation tests and CI workflow.
