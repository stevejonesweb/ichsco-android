# Mobile Application Plan (Android First)

## 1) Purpose

This document defines the implementation-ready plan for the Android app that will:

- Replace Facebook as the primary communication channel for co-op members.
- Provide a community feed with posts, comments, replies, likes, and images.
- Enable staff/director communication to all members quickly.
- Support member-to-member direct messaging.
- Support staff-to-member and staff-to-multi-member group messaging.
- Provide invoice viewing and payment capabilities.
- Deliver push notifications for new messages, invoices, payments, announcements, and events.

This plan is backend-aware and aligned with the existing Laravel + Livewire platform.

---

## 2) Product Goals

### Primary Goals
- Communication-first mobile experience for members and staff.
- Reliable real-time and push-driven updates.
- Billing visibility and payment continuity from mobile.
- Secure role-based access and data isolation by family/user permissions.
- Visual consistency with the Laravel application so members recognize patterns, hierarchy, and interaction behavior across web and Android.

### Android v1 Success Criteria
- Users can authenticate and stay signed in securely.
- Users can read/post/comment/reply/like in the community feed.
- Users can access conversations, send messages, and receive updates.
- Staff can create direct, group, and broadcast communications.
- Users can view invoices and initiate payment from mobile.
- Users receive push notifications for key events.
- Android styling reflects Laravel UI patterns (color system, card hierarchy, typography rhythm, spacing, and status/feedback components).
- Core flows are stable, tested, observable, and production-safe.

---

## 3) Locked Decisions

- **Auth model**: Sanctum token login for mobile.
- **Realtime model**: WebSocket realtime + polling fallback.
- **Payment model**: Hosted web payment flow opened from Android (Custom Tab).
- **Push provider**: Firebase Cloud Messaging (FCM) + device tokens.
- **Messaging policy (v1)**: All active members may DM all active members.
- **Community feed scope (v1)**: Web feed parity with posts, comments, replies, likes, and role-aware visibility.
- **Community image scope (v1)**: Multi-image carousel attachments on posts and comments/replies.
- **Design direction (v1)**: Android UI styling must take inspiration from the Laravel app and prioritize visual consistency over introducing a separate design language.
- **Notification scope (v1)**: Messages, invoices, payments applied, announcements, events.

---

## 4) Current Backend State (What Already Exists)

### Available
- Sanctum is installed and used for API auth.
- Messaging API endpoints exist under `/api/messaging/*` (feature-flagged).
- Conversations/messages domain models and service layer exist.
- Broadcast events/channels exist for conversation updates.
- Invoice and payment domain logic exists (web-first).
- Email notifications exist for invoices and payment received.

### Missing for Mobile Readiness
- Mobile-focused auth endpoints (token lifecycle contract).
- Mobile invoice/payment endpoints.
- Device token registration endpoints for FCM.
- Unified mobile notifications feed.
- Mobile bootstrap/config endpoint.
- Formalized API response contract/versioning for Android client stability.

---

## 5) Architecture Overview

### Client
- Android app (Kotlin + Jetpack Compose).

### Backend
- Laravel API (`/api/mobile/*` namespace recommended).
- Sanctum token auth.
- Messaging service + broadcast events.
- Queue workers for push dispatch.

### External
- FCM for push delivery.
- Existing hosted payment pages (opened in Custom Tabs).

---

## 6) Backend Implementation Plan

## 6.1 Mobile Auth Endpoints

Add:
- `POST /api/mobile/auth/login`
- `POST /api/mobile/auth/logout`
- `POST /api/mobile/auth/logout-all` (recommended)
- `GET /api/mobile/me`
- `GET /api/mobile/bootstrap`

### Login response
- User profile, roles/capabilities, token, expiry semantics (if applicable), feature flags subset.
- Device metadata accepted: `device_name`, `platform`, `app_version`.

### Security
- Rate limit login endpoints.
- Standardized error envelope.
- Revoke token on logout.

---

## 6.2 Messaging Endpoints (Mobile Contract Layer)

Use existing messaging logic but define stable mobile contract:

- `GET /api/mobile/messaging/conversations`
- `GET /api/mobile/messaging/conversations/{conversation}/messages`
- `POST /api/mobile/messaging/conversations/{conversation}/messages`
- `POST /api/mobile/messaging/conversations/direct`
- `POST /api/mobile/messaging/conversations/group`
- `POST /api/mobile/messaging/conversations/broadcast` (staff/director only)
- `POST /api/mobile/messaging/conversations/{conversation}/read`
- `GET /api/mobile/messaging/unread-summary`
- `GET /api/mobile/messaging/conversations?updated_after=...`

### Constraints
- Validate participant limits.
- Validate content length/type.
- Enforce role-based authorization for broadcast and participant management.

---

## 6.3 Invoices and Payment Endpoints

Add:
- `GET /api/mobile/invoices`
- `GET /api/mobile/invoices/{invoice}`
- `POST /api/mobile/invoices/{invoice}/pay-link`
- `GET /api/mobile/invoices/{invoice}/payment-status`

### Payment flow
1. Android requests pay link.
2. Backend returns signed, expiring hosted payment URL.
3. Android opens URL in Custom Tab.
4. Return to app (deep link/app link).
5. App refreshes invoice status via API.

### Authorization
- Member: only own family invoices.
- Staff/director/super_admin: role-appropriate access matching existing policy.

---

## 6.4 Push Notifications (FCM)

Create additive tables:

### `mobile_devices`
- `id`
- `user_id` (FK)
- `platform` (`android`)
- `fcm_token` (unique per active device token)
- `device_name` (nullable)
- `app_version` (nullable)
- `last_seen_at`
- `is_active`
- timestamps

### `mobile_notification_logs`
- `id`
- `user_id` (nullable)
- `mobile_device_id` (nullable)
- `event_type`
- `payload` (json)
- `provider_response` (json nullable)
- `status` (`sent|failed|skipped`)
- `error_message` (nullable)
- timestamps

Add endpoints:
- `POST /api/mobile/devices/register`
- `POST /api/mobile/devices/unregister`
- `POST /api/mobile/devices/heartbeat`

Add queued push service:
- Maps domain events to FCM payload templates.
- Retries with backoff.
- Logs delivery outcomes.

---

## 6.5 Unified Mobile Notifications Feed

Add:
- `GET /api/mobile/notifications`
- `POST /api/mobile/notifications/{notification}/read`
- `POST /api/mobile/notifications/read-all` (recommended)

Normalized notification payload:
- `id`
- `type`
- `title`
- `body`
- `created_at`
- `is_read`
- `deep_link`
- `meta`

Include items for:
- New message
- New invoice
- Payment applied
- New announcement
- New/updated event
- Feed comment/reply/mention/tag

---

## 6.6 Announcements and Events Mobile APIs

Add:
- `GET /api/mobile/announcements`
- `GET /api/mobile/events?from=...&to=...`

Return minimal mobile-friendly payloads with deep-link targets.

---

## 6.8 Community Feed (Facebook-like)

Build mobile feed APIs that mirror existing web social-feed behavior and policies.

### Existing behavior to preserve
- Post visibility by `audience_type` (`all`, `roles`, `users`, `tags`).
- Post/comment/reply threading and likes.
- Role-aware moderation actions (author or staff/director/super_admin).
- Mention/tag parsing behavior used in web feed creation.

### Additive database changes
Create new attachment tables:

1. `post_attachments`
- `id`
- `post_id` FK cascade
- `uploader_id` FK users nullable set null
- `disk`
- `path`
- `original_name`
- `mime_type`
- `size_bytes`
- `width` nullable
- `height` nullable
- `position`
- timestamps
- unique index on (`post_id`, `position`) with short index name

2. `comment_attachments`
- `id`
- `comment_id` FK cascade
- `uploader_id` FK users nullable set null
- `disk`
- `path`
- `original_name`
- `mime_type`
- `size_bytes`
- `width` nullable
- `height` nullable
- `position`
- timestamps
- unique index on (`comment_id`, `position`) with short index name

### Mobile feed API endpoints
Under `/api/mobile/feed`:

- `GET /api/mobile/feed/posts?cursor=&limit=`
- `POST /api/mobile/feed/posts`
- `PATCH /api/mobile/feed/posts/{post}`
- `DELETE /api/mobile/feed/posts/{post}`
- `POST /api/mobile/feed/posts/{post}/like`
- `DELETE /api/mobile/feed/posts/{post}/like`
- `GET /api/mobile/feed/posts/{post}/comments?cursor=&limit=`
- `POST /api/mobile/feed/posts/{post}/comments`
- `PATCH /api/mobile/feed/comments/{comment}`
- `DELETE /api/mobile/feed/comments/{comment}`
- `POST /api/mobile/feed/comments/{comment}/like`
- `DELETE /api/mobile/feed/comments/{comment}/like`

### Request/response behavior
- Keep standard mobile envelope and `X-API-Version: mobile-v1`.
- Feed ordering: pinned first, then newest (`is_pinned desc`, `created_at desc`, `id desc`).
- Include per-item flags: `liked_by_me`, `can_edit`, `can_delete`.
- Include `attachments[]` ordered by `position` for post/comment carousel rendering.

### Image upload rules
- Accepted mimes: `jpeg`, `png`, `webp`, `heic`, `heif`.
- Per-file limit: 10 MB.
- Max per post: 10 images.
- Max per comment/reply: 4 images.
- Storage paths:
  - `community-feed/posts/{post_uuid}/...`
  - `community-feed/comments/{comment_uuid}/...`
- Return `thumbnail_url`, `medium_url`, `original_url` in attachment payload.

### Notifications and deep links
Trigger mobile notifications for:
- New comment on my post
- New reply to my comment
- Mention/tag includes me

Use deep links:
- `app://feed/post/{post_id}`
- `app://feed/post/{post_id}?comment={comment_id}`

### Feature flags and rollout controls
- `community_feed_mobile_api` (default off)
- `community_feed_image_uploads` (default off)

Rollout sequence:
1. Read-only feed list/details
2. Text post/comment/reply and likes
3. Image upload + carousel payloads
4. Feed push notifications

---

## 6.7 API Standards for Mobile

- Prefix all new mobile endpoints with `/api/mobile`.
- Standard response envelope:

Success:
```json
{ "success": true, "data": {}, "meta": {} }
```

Failure:
```json
{ "success": false, "code": "SOME_CODE", "message": "Human readable", "errors": {} }
```

- Add API version header:
  - `X-API-Version: mobile-v1`
- Add request ID tracing where possible.

---

## 7) Android App Plan

## 7.1 Core Stack
- Kotlin
- Jetpack Compose
- Retrofit + OkHttp
- Kotlin Coroutines + Flow
- Room (local cache)
- WorkManager (background sync)
- Firebase Messaging SDK
- WebSocket client aligned with backend broadcast strategy

## 7.2 Main App Modules
- Auth module
- Community feed module
- Messaging module
- Billing module
- Notifications module
- Profile/settings module
- Infrastructure module (network, token storage, logging)

## 7.3 Visual System Alignment
- Reuse Laravel semantic color intent (primary, success, warning, danger, neutral).
- Mirror card and table-to-list hierarchy patterns from member dashboard and staff views.
- Keep button, badge, and alert semantics aligned with Laravel status states.
- Ensure feed, messaging, and billing screens share consistent spacing scale and typography hierarchy.
- Maintain an Android token mapping document (`Laravel web token -> Compose token`) as part of implementation.

## 7.3 Token Handling
- Store Sanctum token securely (encrypted preferences).
- Attach bearer token via interceptor.
- Handle 401 by token clear + forced re-auth flow.

## 7.4 Realtime + Sync Strategy
- Maintain socket subscription while app active.
- On reconnect/focus:
  - Pull deltas (`updated_after`) for conversations/messages.
- For community feed:
  - Poll feed cursor updates and notification deltas on app focus/resume.
- WorkManager periodic job:
  - Refresh unread summary, feed updates, and notifications feed.

## 7.5 Hosted Payment UX
- “Pay Now” opens signed URL in Custom Tab.
- Return URI deep link to app.
- Trigger invoice refresh and show status outcome.

---

## 8) Authorization and Policy Matrix

- Member:
  - Access own conversations and own family invoices.
- Staff/Director/Super Admin:
  - Broader communication capabilities.
  - Broadcast and group orchestration.
  - Staff billing visibility by existing policy.
- Enforce all checks server-side regardless of client role assumptions.

---

## 9) Testing Strategy

## Backend
- Feature tests for each `/api/mobile/*` endpoint.
- Feature tests for each `/api/mobile/feed/*` endpoint.
- Auth success/failure/rate-limit tests.
- Policy tests for messaging and invoice access.
- Policy tests for feed visibility and moderation actions.
- Device token register/unregister idempotency tests.
- Push dispatch job tests with fake provider.
- Notification feed and read-state tests.
- Feed image validation tests (mime, size, attachment count, ordering).
- Contract tests for JSON schema stability.

## Android
- Unit tests for repositories/use-cases.
- Integration tests for auth/messaging/billing APIs.
- UI tests for login, inbox, chat thread, invoice detail, notification tap routing.

---

## 10) Rollout Plan

## Phase 1: Backend Foundations
- Implement mobile auth, messaging contract, invoice APIs, device token endpoints.
- Keep features behind mobile flags if needed.

## Phase 2: Internal Android Alpha
- Staff/internal testers only.
- Validate messaging, push, invoice read/pay flows.

## Phase 3: Member Beta
- Limited cohort.
- Monitor errors, push delivery, websocket reliability, payment completion.

## Phase 4: General Availability
- Full release.
- Track key metrics and support feedback.

---

## 11) Observability and Operations

Track:
- API latency/error rates by endpoint.
- Push delivery success/failure by event type.
- Queue depth and retry counts.
- WebSocket connection/reconnect rates.
- Payment-link conversion rates.

Log with structured context:
- user_id, device_id, endpoint, event_type, request_id.

Alert on:
- Push failure spikes.
- API 5xx spikes.
- Queue backlog thresholds.

---

## 12) Risks and Mitigations

- **Realtime instability on mobile networks**
  - Mitigation: polling fallback + delta sync.
- **Push token churn**
  - Mitigation: heartbeat + token upsert + inactive cleanup.
- **Payment flow interruption**
  - Mitigation: idempotent payment status polling endpoint.
- **Policy drift between web and mobile**
  - Mitigation: reuse existing policy/service layer; add explicit tests.

---

## 13) Migration Safety

All database work in v1 is additive:
- New tables only (`mobile_devices`, `mobile_notification_logs`).
- No destructive schema changes.
- No breaking changes to existing messaging/invoice tables.

---

## 14) Deliverables Checklist

- [ ] `/api/mobile/auth/*` endpoints + tests
- [ ] `/api/mobile/me` + `/api/mobile/bootstrap`
- [ ] `/api/mobile/feed/*` endpoints + tests
- [ ] Community feed attachment tables + migration-safe rollout
- [ ] Feed image upload pipeline + attachment payload contracts
- [ ] `/api/mobile/messaging/*` contract wrappers + tests
- [ ] `/api/mobile/invoices/*` + hosted pay-link endpoint + tests
- [ ] `mobile_devices` + `mobile_notification_logs` migrations
- [ ] FCM registration/unregistration endpoints + tests
- [ ] Push dispatch service + queued jobs + tests
- [ ] `/api/mobile/notifications*` feed + read actions + tests
- [ ] `/api/mobile/announcements` + `/api/mobile/events`
- [ ] API contract documentation (request/response examples)
- [ ] Android alpha build consuming production-like staging APIs
- [ ] Android styling/token mapping document that traces Laravel UI patterns to Compose theme/components

---

## 15) Definition of Done (v1)

- Android can authenticate and maintain session securely.
- Members and staff can create/read/update/delete posts and comments/replies with policy parity.
- Feed likes and threaded replies work consistently with web.
- Feed image carousel attachments (post/comment/reply) upload and render correctly.
- Members and staff can communicate through app messaging flows.
- Staff can broadcast/group-message members.
- Users can view invoices and initiate/complete payment through hosted flow.
- Push notifications arrive for required event categories.
- Android UI passes visual consistency review against Laravel application reference screens (dashboard, feed, messaging, billing).
- All critical mobile backend endpoints and jobs are covered by automated tests.
- Rollout completed with acceptable error/performance metrics.
