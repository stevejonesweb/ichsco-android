# Android Style Guide: Laravel Alignment (iChoose)

## 1. Purpose
This guide aligns Android Compose styling with the Laravel app in `../ichsco-test`.

Primary references:
- `../ichsco-test/tailwind.config.js`
- `../ichsco-test/resources/css/app.css`
- `../ichsco-test/resources/views/components/ui/button.blade.php`
- `../ichsco-test/resources/views/components/ui/badge.blade.php`
- `../ichsco-test/resources/views/components/member/card.blade.php`
- `../ichsco-test/resources/views/auth/login.blade.php`
- `../ichsco-test/resources/views/livewire/social-feed/feed.blade.php`
- `../ichsco-test/resources/views/livewire/messaging/chat.blade.php`
- `../ichsco-test/resources/views/livewire/billing/invoice-dashboard.blade.php`

## 2. Core Design Intent
- Preserve Laravel brand identity and hierarchy.
- Prefer tokenized styling over screen-level hardcoded values.
- Keep UX semantics consistent across auth, feed, messaging, billing, and notifications.

## 3. Token Mapping (Laravel -> Compose)

### 3.1 Brand
- `brand / primary`: `#FF6F00`
- `brand.dark`: `#E65C00`
- `brand.light`: `#FFE4BC`
- `brand.lighter`: `#FFD8A8`

### 3.2 Semantic States
- `success`: green family (`#16A34A` / light container)
- `warning`: yellow family (`#EAB308` / light container)
- `danger`: red family (`#DC2626` / light container)
- `info`: purple family (`#7C3AED` / light container)
- `neutral`: gray family (`#111827` to `#F9FAFB` scale)

### 3.3 Surface Hierarchy
- Page background: neutral 50.
- Primary content surfaces: white cards.
- Card accent option: top border stripe (`orange`, `red`, `yellow`).
- Divider and field borders: neutral 200/300.

### 3.4 Typography
- Laravel uses Figtree; Android uses sans-serif stack tuned to same weight rhythm.
- Headings: bold/semi-bold.
- Body: readable 14/16 scale.
- Action labels: uppercase compact labels for CTAs.

### 3.5 Spacing, Shape, Elevation
- Spacing scale: 4, 8, 12, 16, 24, 32dp.
- Radius: 8dp, 10dp, 16dp, pill.
- Card elevation targets: 4dp default, 6dp emphasized.

## 4. Component Contract

### 4.1 Buttons
Variants:
- `primary` orange filled
- `secondary` outlined orange on white
- `danger` red filled
- `warning` yellow filled
- `muted` neutral filled
- `ghost` subtle neutral outlined/low emphasis

### 4.2 Badges
Variants:
- `primary`, `secondary`, `success`, `warning`, `danger`, `info`, `muted`
- Pill treatment by default.

### 4.3 Cards
Patterns:
- Standard surface card.
- Accent-top card (`orange`, `red`, `yellow`) for status/priority.

### 4.4 Inputs
- Outlined fields with clear label states.
- Error state with supporting text.
- Focus treatment tied to primary brand.

### 4.5 System States
- Empty states: title + helper text centered.
- Status banners: semantic background/foreground by severity.

## 5. Core Flow Styling Spec

### 5.1 Auth
- Neutral page surface + prominent white card.
- Orange-accent card edge and primary sign-in CTA.
- Validation and server errors shown as danger status banner.

### 5.2 Feed
- White cards on neutral page background.
- Author + timestamp hierarchy.
- Body text optimized for readable line rhythm.

### 5.3 Messaging
- Header/title hierarchy mirrors Laravel chat shell.
- Summary status banner and info badge semantics.

### 5.4 Billing
- Large heading + muted subtitle.
- Accent card for hosted payment mode and contract cues.

### 5.5 Notifications
- Alert list with title/body/date hierarchy.
- Consistent card spacing and empty state treatment.

## 6. Accessibility Rules
- Minimum touch target: 48dp.
- Maintain contrast across semantic variants.
- Support text scaling without clipping.
- Avoid icon-only communication for critical states.

## 7. Engineering Rules
- New feature UI must use design tokens/components from `core/design`.
- Avoid hardcoded feature-level color literals.
- Any token or variant change requires updating this guide.

## 8. Android Implementation Map
Token files:
- `app/src/main/java/com/ichsco/android/core/design/tokens/ColorTokens.kt`
- `app/src/main/java/com/ichsco/android/core/design/tokens/TypographyTokens.kt`
- `app/src/main/java/com/ichsco/android/core/design/tokens/SpacingTokens.kt`
- `app/src/main/java/com/ichsco/android/core/design/tokens/ShapeTokens.kt`
- `app/src/main/java/com/ichsco/android/core/design/tokens/ElevationTokens.kt`

Components:
- `app/src/main/java/com/ichsco/android/core/design/components/IchscoButton.kt`
- `app/src/main/java/com/ichsco/android/core/design/components/IchscoBadge.kt`
- `app/src/main/java/com/ichsco/android/core/design/components/IchscoCard.kt`
- `app/src/main/java/com/ichsco/android/core/design/components/IchscoTextField.kt`
- `app/src/main/java/com/ichsco/android/core/design/components/IchscoEmptyState.kt`
- `app/src/main/java/com/ichsco/android/core/design/components/IchscoStatusBanner.kt`

Theme:
- `app/src/main/java/com/ichsco/android/core/design/Theme.kt`

## 9. QA Checklist
- Core flow screens use tokenized components.
- CTA, badges, cards, and fields match Laravel semantic intent.
- Empty/error states are present and consistent.
- No regressions in readability or touch target sizing.
