# Android Development Guide (from `docs/MOBILE.md`)

This file defines execution requirements and engineering standards for Android work in this repo.

## 1) Source of Truth

- Primary plan: `docs/MOBILE.md`
- Platform direction: Android-first client aligned to existing Laravel backend
- Priority: preserve backend policy parity and Laravel UI semantics

## 2) Non-Negotiable Product Requirements (v1)

- Auth: Sanctum token login with secure session persistence.
- Realtime: WebSocket updates with polling/delta-sync fallback.
- Payments: hosted web payment flow via Custom Tabs (not native card entry).
- Push: Firebase Cloud Messaging with device token registration lifecycle.
- Messaging policy: all active members may DM all active members.
- Feed scope: parity with web feed for posts, comments, replies, likes, visibility/moderation rules.
- Feed media scope: multi-image attachments for posts and comments/replies.
- Notification scope: messages, invoices, payments, announcements, events, and feed interactions.
- Design scope: Android UI must visually align with Laravel app patterns and semantics.

## 3) Required API Contracts

- Use `/api/mobile/*` endpoints only.
- Send `X-API-Version: mobile-v1`.
- Expect response envelopes:
  - Success: `{ "success": true, "data": {}, "meta": {} }`
  - Failure: `{ "success": false, "code": "...", "message": "...", "errors": {} }`
- Treat contract changes as breaking unless versioned and coordinated.
- Keep server-side authorization as source of truth; never trust client role assumptions.

## 4) Android Architecture Standards

- Language/UI: Kotlin + Jetpack Compose.
- Networking: Retrofit + OkHttp with typed DTOs and explicit mapping to domain models.
- Concurrency: Coroutines + Flow; avoid callback-based async flows in new code.
- Local data: Room for cache/offline-friendly reads.
- Background sync: WorkManager for periodic refresh and retry-safe jobs.
- Realtime: socket listener + reconnect handling + delta fetch on foreground/resume.
- Recommended layering:
  - `ui` (Compose + ViewModel)
  - `domain` (use cases, business logic)
  - `data` (API, DB, repositories, mappers)
  - `core` (network, auth/session, logging, feature flags)
- Use unidirectional data flow in ViewModels with immutable UI state.

## 5) Security and Privacy Requirements

- Store tokens in encrypted storage only.
- Add bearer token using a single OkHttp auth interceptor.
- On `401`: clear session and force re-auth in a deterministic flow.
- Never log tokens, full payment URLs, or sensitive user PII.
- Validate deep links and only process approved app link routes.

## 6) UI/UX Best Practices

- Mirror Laravel semantic tokens: `primary`, `success`, `warning`, `danger`, `neutral`.
- Keep typography, spacing, card hierarchy, badges, and alerts consistent across modules.
- Maintain a mapping doc: Laravel design token/component -> Compose equivalent.
- Build reusable Compose components for status chips, cards, list rows, and empty/error states.
- Ensure accessibility:
  - minimum touch target sizes
  - content descriptions where meaningful
  - color contrast compliance
  - scalable text handling

## 7) Feed and Messaging Implementation Rules

- Respect feed ordering: pinned first, then newest.
- Surface capability flags (`can_edit`, `can_delete`, `liked_by_me`) from backend and honor them in UI.
- Keep attachment ordering stable by `position`.
- Enforce upload constraints in client before upload:
  - accepted: jpeg/png/webp/heic/heif
  - max file size: 10 MB
  - max count: 10 per post, 4 per comment/reply
- Messaging UI must support direct, group, and staff broadcast paths where authorized.

## 8) Reliability, Observability, and Performance

- Add request IDs and correlation metadata to logs where available.
- Track key app metrics:
  - API errors/latency by feature
  - socket connect/reconnect behavior
  - push receipt/open rates
  - payment flow completion and failures
- Use retry with backoff for transient network failures.
- Use pagination/cursor loading for feed, conversations, and notifications.
- Avoid blocking main thread; profile startup and heavy Compose recompositions.

## 9) Testing and Quality Gates

- Unit tests: ViewModels, use cases, repositories, and mappers.
- Integration tests: auth, messaging, feed, billing, notifications flows.
- UI tests: login, inbox/thread, feed interactions, invoice detail/pay return flow, push/deep-link routing.
- Contract tests: keep JSON schemas stable for critical mobile endpoints.
- PRs should not merge without:
  - tests for changed behavior
  - error/loading/empty states covered
  - role/permission scenarios validated
  - basic accessibility checks completed

## 10) Release and Rollout Discipline

- Respect phased rollout: backend foundation -> internal alpha -> member beta -> GA.
- Feature-flag risky capabilities (feed API/images, new push types) and roll out incrementally.
- Add migration-safe changes only for v1 backend support.
- Confirm Definition of Done items from `docs/MOBILE.md` before GA sign-off.

## 11) Working Agreement for Contributors

- Prefer small, reversible PRs with clear scope.
- Keep naming explicit and domain-driven (`Conversation`, `Invoice`, `Notification`, `FeedPost`).
- Document assumptions and edge cases in code comments only where non-obvious.
- If backend behavior and Android expectation diverge, update contract docs and tests together.
