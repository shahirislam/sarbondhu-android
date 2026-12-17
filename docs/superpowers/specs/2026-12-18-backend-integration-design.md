# Backend integration: design

Date: 2026-12-18

## Intent

The Android app (`sarbondhu_mobileApp`, Java, MVVM) runs entirely on
`assets/mock_data.json`. The backend (`Sarbondhu_backend`, Node/Express 5,
MongoDB/Mongoose, JWT, Cloudinary; github `anayatshorif/Sarbondhu_backend`, owned
by a teammate, user is a collaborator) already exists and covers most features.
Goal: fill the backend's gaps so it can serve every screen the app has today, then
switch the app from mock data to the API one screen group at a time.

## Goals

- Every current app screen works against the real API with the same behaviour
  (farmer browsing, dealer sales/history/dashboard/password, admin
  dashboard/fertilizers/dealers/stock).
- Backend changes are **additive**: new optional fields and new endpoints. Existing
  endpoints, response shapes and the Postman collection keep working.
- App screens and Bangla UI stay as they are, apart from the small changes listed below.

## Non-goals

- Weather stays local (mock value) for now.
- No dealer profile pictures, documents, approval flow, crop recommendations or
  nearby-dealer map in the app (backend has them; app does not use them yet).
- No offline cache. Session stays in memory (closing the app logs out, as today).

## Anti-goals

- Breaking or reshaping the teammate's existing endpoints.
- Committing secrets (`.env`) or wiping existing data in the cluster.

## Constraints

- Backend pushes go to `main` (user is a collaborator). Commit messages are short
  and plain; no AI co-author lines.
- Backend password rule is min 8 chars. App validation moves from 6 to 8.
- Backend ids are Mongo ObjectId strings; app ids are `int` today.
- ViewModels already run repository calls on background executors, so
  repositories can make blocking HTTP calls.

## Approaches (stock model)

1. **Backend supports the app's direct model (chosen).** Admin sets or adjusts a
   dealer's stock quantity and selling price directly. New endpoints, app's Stock
   tab unchanged. Less work, teammate's allocation flow untouched.
2. App adopts central stock + allocation. Rewrites admin stock screens and forms.
   Rejected: more work, no user-facing benefit right now.

User picked 1.

## Backend changes

### Model fields (all optional, additive)

- `Fertilizer`: `category` (string), `npkRatio` (string, e.g. "৪৬-০-০"),
  `usage` (string), `recommendedCrops` ([string]). Added to the public farmer
  field list and admin create/update validators.
- `Dealer`: `district`, `upazila` (strings). Owner name and phone come from the
  linked `User` (`name`, `phone`).
- `DealerStock`: `sellingPrice` (number, optional; falls back to fertilizer
  `pricePerUnit`). Returned by farmer `/fertilizers/:id/dealers`.
- `Sale`: `invoiceNo` (string, indexed). One `Sale` doc per line, lines of one
  cart share an `invoiceNo`, so existing reports keep working.
- New `Counter` model for invoice numbers (`SB-0001`, ...).
- New `ActivityLog` model: `{ action, targetType, targetName, details, performedBy }`
  written by admin fertilizer/dealer/stock services. Action is a code
  (`fertilizer_created`, `dealer_deactivated`, `stock_set`, ...); the app turns
  codes into Bangla text.

### New endpoints

| Method | Path | Purpose |
|---|---|---|
| PATCH | `/auth/password` | Logged-in user changes own password `{ currentPassword, newPassword }` |
| PATCH | `/admin/dealers/:id/password` | Admin resets dealer password `{ newPassword }` |
| GET | `/admin/dealers/:id/stock` | Dealer's stock rows (all active fertilizers, 0 where none) |
| PUT | `/admin/dealers/:id/stock/:fertilizerId` | Set `{ quantity, sellingPrice? }`; logs `dealer_adjust` movement |
| POST | `/admin/dealers/:id/stock/:fertilizerId/adjust` | `{ delta }`, never below 0; logs movement |
| GET | `/admin/activity` | Recent activity log entries |
| POST | `/dealer/invoices` | Multi-item sale `{ buyerName?, buyerPhone?, items: [{ fertilizerId, quantity }] }`, all-or-nothing, returns invoice |
| GET | `/dealer/invoices` | Own sales grouped by invoice, newest first, paginated |
| GET | `/dealer/dashboard` | Today/month invoice count and revenue, own stock, recent invoices |

`GET /admin/reports/dashboard` gains `lowStock` (dealer stock rows < 100) and
`totalDealerStock` if not already present (builder checks existing shape and only adds).

Direct stock set/adjust bypasses central stock on purpose (approach 1); the
movement entry records it as `dealer_adjust`.

Inactive dealers: confirm `PATCH /admin/dealers/:id { isActive }` also blocks
login and hides the dealer from farmer endpoints; fix if not.

### Data

Use the existing data in the real MongoDB cluster (database `sarbondu`, from the
user's `.env`): 4 fertilizers (Mock Urea/TSP/MOP/DAP), 3 approved dealers
(phones `01810000001..3`), 9 dealer stock rows, 9 sales, 1 admin. No new seed
script and no wiping. Writing to it is fine when needed (e.g. a test sale, filling
`sellingPrice`), kept small. The app must handle fertilizers without the new
Bangla fields (hide empty sections).

### Testing

Add `node:test` + `supertest` against `mongodb-memory-server` (already a dev
dependency) for the new endpoints; automated tests never touch the real cluster. Manual curl pass over all app-used endpoints.

## App changes

- `INTERNET` permission; OkHttp + existing Gson. `ApiClient` with base URL from
  `BuildConfig.API_BASE_URL`: debug `http://10.0.2.2:5000/api/v1` (emulator to
  local server, cleartext allowed in debug only); release URL set once the
  backend is deployed (ask user).
- Ids become `String` in models, `Session`, intent extras and adapters.
- `Session` stores the JWT; `ApiClient` adds `Authorization: Bearer`.
- Repositories keep their public methods but call the API instead of
  `MockDataStore`. Backend errors (status + message) map to existing
  `DataException` reasons and Bangla messages in `Errors`.
- Login screen: username field becomes mobile number.
- Dealer form: add licence number field (backend requires it). Fertilizer form:
  add type dropdown (backend requires `type` enum).
- Password rule: 8 chars.
- Fertilizer "delete" = deactivate on the backend; it disappears from lists.
- When all screens are migrated, remove `MockDataStore`, `JsonDataSource` and the
  mock JSON (weather keeps a small local default). Repository tests built on the
  mock store are replaced by parsing tests on sample API responses; util,
  session and form-validation tests stay.

### Order

1. Backend: run locally, audit, add fields/endpoints, tests, seed, push.
2. App: networking base + String ids.
3. Farmer screens (public): list, detail with shops.
4. Login + session token.
5. Dealer: dashboard, new sale, history, change password.
6. Admin: dashboard, fertilizers, dealers, stock.
7. Remove mock layer, final build and test pass.

Backend pushes go straight to `main`; redeploying the live backend is the
user's job later.

## Calls made after review (builder's)

- Invoice line price = dealer's `DealerStock.sellingPrice`, falling back to the
  fertilizer `pricePerUnit`. The client cannot override it on `/dealer/invoices`
  (old `/dealer/sales` still accepts `unitPrice` as before).
- Activity log also records sales (one entry per invoice) and dealer password
  changes, matching what the app's dashboard feed shows today.
- Admin is the existing one in the database (from `.env` `ADMIN_PHONE`).
- Extra fields on existing responses are only added, never renamed or removed,
  so other clients reading those responses are unaffected.

## Left to the builder

- Exact JSON shapes of new responses (follow existing `ApiResponse` style).
- Invoice counter race handling, transaction fallback on standalone Mongo
  (validate all lines first, conditional decrements, roll back on failure).
- How Bangla activity text is formatted from action codes.
