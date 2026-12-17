# Backend Integration Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Fill the backend's gaps so it serves every screen of the Android app, then switch the app from `mock_data.json` to the API.

**Architecture:** Backend (`/Volumes/Seagate/uni_stuff/Sarbondhu_backend`) keeps its Route → Validator → Controller → Service → Model layering; all changes are additive. App (`/Volumes/Seagate/uni_stuff/sarbondhu_mobileApp`) keeps its ViewModels and repository public methods; repositories swap `MockDataStore` for a blocking `ApiClient` (ViewModels already call repositories on background executors).

**Tech Stack:** Node 26, Express 5, Mongoose 9, express-validator, node:test + supertest + mongodb-memory-server. Android Java 17, OkHttp 4, Gson, JUnit 4 + OkHttp MockWebServer.

**Spec:** `docs/superpowers/specs/2026-12-18-backend-integration-design.md`

## Global Constraints

- Backend changes are additive: never rename/remove existing fields, endpoints or response keys.
- Commit messages short and plain (e.g. `add dealer invoices endpoint`). **No `Co-Authored-By` or any AI attribution.**
- Backend commits push to `origin main`. App commits push to `origin main` of `shahirislam/sarbondhu-android`.
- Never commit `.env`. Never wipe or bulk-delete data in the real cluster; small writes for manual checks are allowed.
- Automated backend tests run only against `mongodb-memory-server`, never `MONGO_URI` from `.env`.
- Password rule: min 8, max 72 characters (backend and app).
- Low stock threshold: quantity `< 100`.
- Invoice numbers: `SB-` + 4-digit zero-padded counter (`SB-0001`).
- Response envelope: `{ success, message, data }` / `{ success:false, message, errors:[{field,message}] }`.
- In this shell `npm` is a broken function: run it as `command npm`.
- App debug base URL: `http://10.0.2.2:5000/api/v1/`; cleartext allowed in debug build only.

## Review Focus

1. **Two lines of one invoice where the second has too little stock** → nothing is sold and the first line's stock is unchanged (test in Task B6).
2. **Server unreachable / no internet on the phone** → screen shows the existing Bangla load error, no crash (test in Task A1).
3. **Existing cluster fertilizers have no Bangla fields** (`category`, `npkRatio`, `usage`, `recommendedCrops` absent) → list and detail render, empty sections hidden (test in Task A3).
4. **Deactivated dealer** → cannot log in, existing token rejected, hidden from farmer endpoints (test in Task B2).
5. **Phone typed with Bangla digits at login** (`০১৮১০০০০০০০১`) → normalised to ASCII before sending (test in Task A4).

---

## Part B: Backend (`/Volumes/Seagate/uni_stuff/Sarbondhu_backend`)

### Task B1: Test harness

**Files:**
- Create: `tests/helpers.js`, `tests/health.test.js`
- Modify: `package.json` (devDeps `supertest`; script `"test": "node --test --test-concurrency=1 tests/"`)

**Interfaces:**
- Produces (`tests/helpers.js`):
  - `startDb(): Promise<void>` — starts `MongoMemoryReplSet` (1 node, so transactions work), `mongoose.connect`.
  - `stopDb(): Promise<void>`; `clearDb(): Promise<void>` (deleteMany on every collection).
  - `createAdmin(): Promise<{ user, token }>`
  - `createDealer(overrides?): Promise<{ user, dealer, token }>` — uses `createDealerAccount` with approved status, phone unique per call.
  - `createFertilizer(adminId, overrides?): Promise<Fertilizer>`
  - `api` = `supertest(app)` (import `app` from `src/app.js`; tokens via `signToken`).

- [ ] **Step 1:** `command npm i -D supertest`; add `test` script.
- [ ] **Step 2: Write `tests/health.test.js`:** `GET /api/v1/health` → `status 200`, `body.success === true`.
- [ ] **Step 3:** Run `command npm test` → 1 passing.
- [ ] **Step 4: Commit** `git commit -m "add api test setup"`

### Task B2: New optional fields + farmer endpoint fixes

**Files:**
- Modify: `src/models/Fertilizer.js`, `src/models/Dealer.js`, `src/models/DealerStock.js`, `src/validators/fertilizer.validator.js`, `src/validators/dealer.validator.js`, `src/services/fertilizer.service.js`, `src/services/dealer.service.js`, `src/services/farmer.service.js`
- Test: `tests/fields.test.js`

**Interfaces:**
- Produces fields: `Fertilizer.category` (≤100), `npkRatio` (≤50), `usage` (≤1000), `recommendedCrops: [String]` (each ≤50, max 20); `Dealer.district`, `Dealer.upazila` (≤100); `DealerStock.sellingPrice` (Number ≥0, optional).
- Farmer list `GET /farmer/fertilizers`: each item gains `dealerCount` (approved, active-user dealers with `availableQuantity > 0`).
- Farmer `GET /farmer/fertilizers/:id/dealers`: each item gains `sellingPrice` (= stock `sellingPrice ?? fertilizer.pricePerUnit`); `dealer` gains `district`, `upazila`.
- Admin create/update dealer accept `district`, `upazila`; create/update fertilizer accept the four new fields.

- [ ] **Step 1: Write tests:**
  - `admin creates fertilizer with bangla fields` → POST `/admin/fertilizers` with `{name:'ইউরিয়া', type:'Urea', pricePerUnit:27, category:'নাইট্রোজেন', npkRatio:'৪৬-০-০', usage:'...', recommendedCrops:['ধান']}` → 201; GET `/farmer/fertilizers/:id` returns those four fields.
  - `farmer list includes dealerCount` → dealer with stock 50 of F → item for F has `dealerCount === 1`.
  - `farmer dealers show sellingPrice with fallback` → stock with `sellingPrice: 30` → 30; stock without → fertilizer `pricePerUnit`.
  - `inactive dealer hidden and blocked` → PATCH `/admin/dealers/:id {isActive:false}`; farmer dealers list excludes it; `dealerCount` 0; login with its phone → 403; its old token on `/dealer/profile` → 401.
- [ ] **Step 2:** `command npm test` → new tests fail.
- [ ] **Step 3:** Implement. Inactive filter: populate `dealer.user` with `match: { isActive: true }` and drop rows whose `dealer.user` is null; `dealerCount` via one `DealerStock.aggregate` over the page's fertilizer ids, joined to dealers/users.
- [ ] **Step 4:** `command npm test` → all pass.
- [ ] **Step 5: Commit** `git commit -m "add bangla fertilizer fields, dealer district and selling price"`

### Task B3: Activity log

**Files:**
- Create: `src/models/ActivityLog.js`, `src/services/activity.service.js`, `src/controllers/activity.controller.js`, `src/routes/admin/activity.routes.js`
- Modify: `src/models/index.js`, `src/routes/admin/index.js` (`router.use('/activity', ...)`), `src/services/fertilizer.service.js`, `src/services/dealer.service.js`
- Test: `tests/activity.test.js`

**Interfaces:**
- Produces: `logActivity({ action, targetType, targetName, details?, performedBy }): Promise<void>` (never throws; logs and swallows errors so it can't break the main action).
- `action` codes: `fertilizer_created`, `fertilizer_updated`, `fertilizer_deactivated`, `dealer_created`, `dealer_updated`, `dealer_activated`, `dealer_deactivated`, `dealer_password_reset`, `dealer_password_changed`, `stock_set`, `stock_adjusted`, `sale_created`. `targetType`: `fertilizer|dealer|stock|sale|user`.
- `GET /admin/activity?limit=` (default 20, max 100) → `data: { activities: [{ _id, action, targetType, targetName, details, createdAt }] }` newest first.

- [ ] **Step 1: Write tests:** create fertilizer then dealer then deactivate dealer → `/admin/activity` returns actions `['dealer_deactivated','dealer_created','fertilizer_created']` in that order; dealer token on `/admin/activity` → 403.
- [ ] **Step 2:** Run → fail. **Step 3:** Implement, calling `logActivity` from fertilizer create/update/deactivate and dealer create/update (activated/deactivated when `isActive` changes, else `dealer_updated`). `targetName` = fertilizer name / shop name.
- [ ] **Step 4:** Run → pass. **Step 5: Commit** `git commit -m "add admin activity log"`

### Task B4: Passwords

**Files:**
- Modify: `src/routes/auth.routes.js`, `src/controllers/auth.controller.js`, `src/services/auth.service.js`, `src/validators/auth.validator.js`, `src/routes/admin/dealer.routes.js`, `src/controllers/dealer.controller.js`, `src/services/dealer.service.js`, `src/validators/dealer.validator.js`
- Test: `tests/password.test.js`

**Interfaces:**
- `PATCH /auth/password` (authenticated) body `{ currentPassword, newPassword }` → 200 `data: {}`; wrong current → 400 with `errors:[{field:'currentPassword'}]`. Logs `dealer_password_changed` when role is dealer.
- `PATCH /admin/dealers/:id/password` body `{ newPassword }` → 200; logs `dealer_password_reset`.
- Service: `changePassword(userId, currentPassword, newPassword)`, `resetDealerPassword(dealerId, newPassword, adminId)`; bcrypt rounds 12.

- [ ] **Step 1: Write tests:** dealer changes password → old fails login (401), new succeeds; wrong current → 400 `errors[0].field === 'currentPassword'`; `newPassword:'short'` → 400; admin reset → dealer logs in with new.
- [ ] **Step 2:** Run → fail. **Step 3:** Implement. **Step 4:** Run → pass.
- [ ] **Step 5: Commit** `git commit -m "add change and reset password endpoints"`

### Task B5: Admin dealer stock + dashboard low stock

**Files:**
- Create: `src/services/dealerStockAdmin.service.js`, `src/validators/dealerStockAdmin.validator.js`
- Modify: `src/routes/admin/dealer.routes.js`, `src/controllers/dealer.controller.js`, `src/services/report.service.js`
- Test: `tests/dealerStock.test.js`

**Interfaces:**
- `GET /admin/dealers/:id/stock` → `data: { stock: [{ fertilizer: {_id,name,type,unit,pricePerUnit}, quantity, sellingPrice, hasStock }] }` — one row per active fertilizer; `hasStock` false and quantity 0 when no DealerStock row; `sellingPrice` falls back to `pricePerUnit`.
- `PUT /admin/dealers/:id/stock/:fertilizerId` `{ quantity ≥0, sellingPrice? ≥0 }` → upsert; StockMovement `scope:'dealer', type:'dealer_adjust'` when quantity changes (skip when diff is 0); activity `stock_set`.
- `POST /admin/dealers/:id/stock/:fertilizerId/adjust` `{ delta ≠0 }` → 400 `Stock cannot go below zero` if result < 0; movement + activity `stock_adjusted`. Returns `{ quantity }`.
- `GET /admin/reports/dashboard` adds `lowStock: [{ dealer:{_id,shopName}, fertilizer:{_id,name,unit}, quantity }]` (rows with `availableQuantity < 100`, active fertilizers, sorted ascending, max 20) and `counts.activeDealers` (approved + active user).

- [ ] **Step 1: Write tests:** set 150 @ 30 → GET shows 150/30/hasStock; adjust −60 → 90 and dashboard `lowStock` contains it; adjust −200 → 400 and quantity still 90; movements count for that pair = 2.
- [ ] **Step 2:** Run → fail. **Step 3:** Implement using `runInTransaction` for adjust. **Step 4:** Run → pass.
- [ ] **Step 5: Commit** `git commit -m "let admin set and adjust dealer stock"`

### Task B6: Multi-item invoices

**Files:**
- Create: `src/models/Counter.js`, `src/services/invoice.service.js`, `src/controllers/invoice.controller.js`, `src/routes/dealer/invoice.routes.js`, `src/validators/invoice.validator.js`
- Modify: `src/models/Sale.js` (`invoiceNo: { type: String, index: true }`), `src/models/index.js`, `src/routes/dealer/index.js`
- Test: `tests/invoice.test.js`

**Interfaces:**
- `nextInvoiceNo(session): Promise<string>` — `Counter.findOneAndUpdate({_id:'invoice'}, {$inc:{seq:1}}, {upsert:true, new:true})` → `SB-0001`.
- `POST /dealer/invoices` `{ buyerName?, buyerPhone?, items: [{ fertilizerId, quantity > 0 }] (1..20, unique fertilizerIds) }` → 201 `data: { invoice }`.
- Invoice shape (used by GET too and by Task B7): `{ invoiceNo, buyerName, buyerPhone, soldAt, total, items: [{ fertilizer:{_id,name,unit}, quantity, unitPrice, totalPrice }] }`.
- Unit price = `DealerStock.sellingPrice ?? fertilizer.pricePerUnit` (no client override). One `Sale` per line with shared `invoiceNo`; one StockMovement per line; one activity `sale_created` with `targetName = invoiceNo`.
- All-or-nothing: validate every line (active fertilizer, stock ≥ qty) before any write, then conditional `$inc` inside `runInTransaction`; if a conditional update returns null, throw 400 `Insufficient available stock` with `errors:[{field:'items.N.quantity'}]`. In the no-transaction fallback, revert already-applied decrements before throwing.
- `GET /dealer/invoices?page&limit` → `data: { invoices: [...], pagination }`, grouped by `invoiceNo` (aggregate on own `dealer`, `invoiceNo` exists), newest first. Legacy sales without `invoiceNo` are excluded here.
- Unapproved dealer → 403.

- [ ] **Step 1: Write tests:**
  - `two-line invoice` → stock 100/50, sell 10 + 5 at sellingPrice 30/fallback 45 → `invoiceNo === 'SB-0001'`, `total === 525`, stocks 90/45.
  - `all or nothing` → second line qty 999 → 400, first stock unchanged, `Sale.countDocuments() === 0`.
  - `second invoice numbering` → `SB-0002`.
  - `GET /dealer/invoices` returns 2 invoices newest first with 2 and N items.
- [ ] **Step 2:** Run → fail. **Step 3:** Implement. **Step 4:** Run → pass.
- [ ] **Step 5: Commit** `git commit -m "add multi item invoices for dealers"`

### Task B7: Dealer dashboard

**Files:**
- Create: `src/routes/dealer/dashboard.routes.js`
- Modify: `src/services/invoice.service.js` (add `getDealerDashboard`), `src/controllers/invoice.controller.js`, `src/routes/dealer/index.js`
- Test: `tests/dealerDashboard.test.js`

**Interfaces:**
- `GET /dealer/dashboard` → `data: { today: { count, revenue }, month: { count, revenue }, stock: [same row shape as B5 GET], recentInvoices: [invoice] (max 5) }`. `count` = distinct invoices plus legacy sales without `invoiceNo` (each counts as one); revenue = sum `totalPrice`. Day/month boundaries in `Asia/Dhaka`.

- [ ] **Step 1: Write test:** one invoice now (total 525) + one legacy `Sale` 40 days ago → `today.count 1, revenue 525`, `month.count 1`, `recentInvoices.length 1`.
- [ ] **Step 2–4:** fail → implement (reuse B5 stock-row builder) → pass.
- [ ] **Step 5: Commit** `git commit -m "add dealer dashboard endpoint"`

### Task B8: Docs, live check, push

**Files:** Modify `README.md` (new endpoints and fields in the tables).

- [ ] **Step 1:** Update README tables.
- [ ] **Step 2:** `command npm test` → all pass.
- [ ] **Step 3:** Start against the real cluster: `command npm start` (background). Curl: health; `POST /auth/login` as dealer `01810000001` / `Dealer@123`; `GET /dealer/dashboard`; `GET /farmer/fertilizers` (has `dealerCount`). Admin login with `.env` `ADMIN_PHONE`; `GET /admin/reports/dashboard` has `lowStock`. Expected: all 200. Stop the server.
- [ ] **Step 4: Commit and push** `git commit -m "update readme for new endpoints"`; `git push origin main`.

---

## Part A: Android app (`/Volumes/Seagate/uni_stuff/sarbondhu_mobileApp`)

Package root `app/src/main/java/com/sarbondhu/app/` (written `…/` below). Tests in `app/src/test/java/com/sarbondhu/app/`. Build check after every task: `./gradlew assembleDebug testDebugUnitTest` → BUILD SUCCESSFUL.

### Task A1: Networking base

**Files:**
- Modify: `app/build.gradle` (`buildFeatures { buildConfig true }`; `buildConfigField "String", "API_BASE_URL"` debug `"http://10.0.2.2:5000/api/v1/"`, release same value with a `// TODO set deployed url` comment; deps `com.squareup.okhttp3:okhttp:4.12.0`, test `com.squareup.okhttp3:mockwebserver:4.12.0`), `app/src/main/AndroidManifest.xml` (`INTERNET`), `…/session/Session.java`, `…/data/repository/DataException.java`
- Create: `app/src/debug/res/xml/network_security_config.xml` + `app/src/debug/AndroidManifest.xml` (cleartext for `10.0.2.2` and `localhost`), `…/data/remote/ApiClient.java`, `…/data/remote/ApiException.java`
- Test: `data/remote/ApiClientTest.java`, update `session/SessionTest.java`

**Interfaces:**
- `ApiClient(String baseUrl, OkHttpClient http)`; `static ApiClient get()` (singleton from `BuildConfig.API_BASE_URL`, timeouts 15 s).
- `JsonElement get(String path) / post(String path, Object body) / put(...) / patch(...) / delete(String path) throws IOException` — returns envelope `data`; adds `Authorization: Bearer <Session.get().getToken()>` when token non-null.
- `ApiException extends IOException`: `int getStatus()`, `String getServerMessage()`, `List<String> getFieldErrors()` (the `field` values), `boolean isUnauthorized()` (401).
- `Session.login(Role role, String userId, String displayName, String token)`; `String getUserId()`; `String getToken()`. `logout()` clears token.
- `DataException.Reason` adds `NETWORK`, `PHONE_TAKEN`, `LICENSE_TAKEN`, `SESSION_EXPIRED`; `DataException.from(ApiException e): DataException` maps 401→`SESSION_EXPIRED`, 409 with field `phone`→`PHONE_TAKEN`, `licenseNumber`→`LICENSE_TAKEN`, 404→`NOT_FOUND`, 400 message containing `Insufficient`→`INSUFFICIENT_STOCK`, `below zero`→`NEGATIVE_STOCK`, field `currentPassword`→`WRONG_PASSWORD`, 403 `deactivated`→`DEALER_INACTIVE`, else `INVALID_AMOUNT`.
- `Errors.messageFor` covers new reasons with new Bangla strings (`error_network` "সার্ভারে সংযোগ করা যাচ্ছে না", `error_phone_taken`, `error_license_taken`, `error_session_expired` "আবার লগইন করুন").

- [ ] **Step 1: Write `ApiClientTest`** (MockWebServer): `get unwraps data`; `sends bearer token when logged in`; `400 throws ApiException with field errors`; `401 isUnauthorized`; `server down throws IOException` (shutdown server then call). And `DataExceptionTest`: mapping table above.
- [ ] **Step 2:** Run `./gradlew testDebugUnitTest` → fail to compile.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run → pass.
- [ ] **Step 5: Commit** `git commit -m "add api client and token session"`

### Task A2: String ids

**Files:** Modify every model with an id (`Fertilizer`, `Shop`, `Stock`, `Sale`, `SaleItem`, `Admin`, `CartLine`), all repositories, ViewModels, adapters, `FertilizerDetailActivity`, `FertilizerFormActivity`, `DealerFormActivity`, `AuthRepository.LoginOutcome`, and tests.

**Interfaces:**
- All ids `String`; "no id" is `null` (replaces `0`/`-1`). Intent extras via `putExtra(String)` / `getStringExtra`.
- `MockDataStore.nextFertilizerId()/nextShopId()/nextSaleId()` return `String`. Gson reads numeric JSON ids into `String` fields as-is, so the mock data still loads.

- [ ] **Step 1:** Change types; fix compile errors; `==` on ids becomes `Objects.equals`.
- [ ] **Step 2:** `./gradlew assembleDebug testDebugUnitTest` → pass (existing tests updated only for types).
- [ ] **Step 3: Commit** `git commit -m "use string ids"`

### Task A3: Farmer screens from API

**Files:**
- Create: `…/data/remote/RemoteMapper.java`
- Modify: `…/data/model/Fertilizer.java` (add `type`, keep `npkRatio` string; `getNpkRatio()` builds `"N-P-K"` from `nutrientComposition` when `npkRatio` blank), `…/data/model/Shop.java` (add `licenseNumber`; remove `username`/`password` in A6), `…/data/repository/FertilizerRepository.java` (`getHomeData`, `getFertilizerItems`, `getFertilizerDetail` via API), `…/ui/fertilizerdetail/FertilizerDetailActivity.java` (hide category/NPK/usage/crops views when empty)
- Test: `data/remote/RemoteMapperTest.java`, `data/repository/FertilizerRepositoryTest.java` (rewrite on MockWebServer)

**Interfaces:**
- `RemoteMapper.fertilizer(JsonObject): Fertilizer` (`_id`→id, `pricePerUnit`→unitPrice, `unit` kg/bag/ton → Bangla `কেজি`/`বস্তা`/`টন`), `shop(JsonObject dealer): Shop` (`user.name`→ownerName, `user.phone` or `contactPhone`→phone, `shopAddress`→address, `user.isActive`→active), `invoice(JsonObject): Sale`, `stockRow(JsonObject): DealerStockRow`. Later tasks reuse these.
- `FertilizerRepository(ApiClient api)`; `getInstance(Context)` builds with `ApiClient.get()`. Home: `GET farmer/fertilizers?limit=100` (`dealerCount`→`FertilizerItem.shopCount`); weather from new `Weather.defaultWeather()` (ঢাকা, 20). Detail: `GET farmer/fertilizers/{id}` + `GET farmer/fertilizers/{id}/dealers?limit=100` → `ShopStock(shop, availableQuantity, sellingPrice)`.

- [ ] **Step 1: Write tests:** mapper on a fixture of a cluster fertilizer **without** Bangla fields → `getCategory()` null/empty, `getRecommendedCrops()` empty list, `getNpkRatio()` from composition (`"46-0-0"`); with fields → values kept; repository detail test returns 1 shop with sellingPrice 30.
- [ ] **Step 2:** Run → fail. **Step 3:** Implement. **Step 4:** Run → pass.
- [ ] **Step 5:** Manual: backend `command npm start` on Mac, app on emulator → home lists 4 Mock fertilizers; detail shows shops with call button.
- [ ] **Step 6: Commit** `git commit -m "load farmer screens from api"`

### Task A4: Login

**Files:** Modify `…/data/repository/AuthRepository.java`, `…/ui/login/LoginActivity.java`, `…/ui/login/LoginViewModel.java`, `app/src/main/res/layout/activity_login.xml` (username field → phone, `inputType="phone"`, hint "মোবাইল নম্বর"), `strings.xml`. Test: `AuthRepositoryTest` (rewrite on MockWebServer).

**Interfaces:**
- `LoginOutcome login(Role role, String phone, String password)`: phone normalised with `NumberInput` Bangla→ASCII digits and trimmed; `POST auth/login {phone,password}`; returned `user.role` must match `role` else `WRONG_CREDENTIALS`; 401→`WRONG_CREDENTIALS`; 403→`INACTIVE`; success → `Session.login(role, id, name, token)` where id = `dealer._id` for dealers, `user._id` for admin, name = `dealer.shopName` / `user.name`.

- [ ] **Step 1: Write tests:** success stores token; `০১৮১০০০০০০০১` sent as `01810000001` (assert request body); dealer creds with ADMIN role → WRONG_CREDENTIALS; 403 → INACTIVE.
- [ ] **Step 2–4:** fail → implement → pass.
- [ ] **Step 5: Commit** `git commit -m "login with phone through api"`

### Task A5: Dealer screens

**Files:** Modify `…/data/repository/SaleRepository.java`, `…/data/repository/DealerRepository.java` (`changePassword`), `…/ui/dealer/*ViewModel.java` (password min 8, `Session` String id), `strings.xml` (8-char message). Tests: `SaleRepositoryTest`, `DealerRepositoryTest` (password part) on MockWebServer.

**Interfaces:**
- `Sale createSale(String customerName, String customerPhone, List<CartLine> lines)` → `POST dealer/invoices` (shopId param dropped; server knows the dealer); empty cart → `DataException(EMPTY_CART)` locally without calling the server.
- `List<Sale> getSales()` → `GET dealer/invoices?limit=100`; `Sale.timestamp` from `soldAt`; `SaleRepository.matches` unchanged.
- `DealerDashboard getDealerDashboard()` → `GET dealer/dashboard`.
- `DealerRepository.changePassword(String current, String newPassword)` → `PATCH auth/password`.
- All repository methods convert `ApiException` with `DataException.from(e)`; plain `IOException` → `DataException(NETWORK)`.

- [ ] **Step 1: Write tests:** createSale posts `items:[{fertilizerId,quantity}]` and returns invoiceNo `SB-0001`; 400 Insufficient → `INSUFFICIENT_STOCK`; empty cart throws without a request (`server.getRequestCount()==0`); dashboard maps today/month; changePassword 400 field currentPassword → `WRONG_PASSWORD`.
- [ ] **Step 2–4:** fail → implement → pass.
- [ ] **Step 5:** Manual on emulator: dealer `01810000001` / `Dealer@123` → dashboard, make a 1-item sale (small write to real DB), see it in history.
- [ ] **Step 6: Commit** `git commit -m "connect dealer screens to api"`

### Task A6: Admin screens

**Files:** Modify `FertilizerRepository` (admin methods), `DealerRepository`, `StockRepository`, `DashboardRepository`, `…/ui/admin/*` (fertilizer form type dropdown; dealer form: username field → phone, add licence number, district, upazila, password min 8), layouts `activity_fertilizer_form.xml`, `activity_dealer_form.xml`, `strings.xml`; Create `…/ui/admin/ActivityText.java`. Tests: rewrite `FertilizerAdminTest`, `DealerRepositoryTest`, `StockRepositoryTest`, `DashboardRepositoryTest` on MockWebServer; `ActivityTextTest`.

**Interfaces:**
- Fertilizers: `getAllFertilizers()` → `GET admin/fertilizers?isActive=true&limit=100`; `addFertilizer(Fertilizer)` → POST; `updateFertilizer` → PATCH; `deleteFertilizer(id)` → DELETE. Body fields: `name, type, category, npkRatio, description, usage, recommendedCrops, pricePerUnit, unit` (Bangla unit → `kg|bag|ton`). Type dropdown values `Urea, TSP, MOP, DAP, NPK, Gypsum, Zinc, Other` with Bangla labels.
- Dealers: `getAllDealers()` → `GET admin/dealers?limit=100`; `addDealer(Shop, String password)` → POST `{name, phone, password, shopName, licenseNumber, shopAddress, district, upazila}`; `updateDealer(Shop)` → PATCH; `setActive(id, bool)` → PATCH `{isActive}`; `resetPassword(id, pw)` → PATCH `admin/dealers/{id}/password`.
- Stock: `getDealerStock(shopId)` → `GET admin/dealers/{id}/stock`; `setStock(shopId, fertilizerId, qty, price)` → PUT; `adjustStock(shopId, fertilizerId, delta)` → POST adjust; `getLowStock()` and `getTotalStock()` from `GET admin/reports/dashboard` (`lowStock`, `stock.totalDealerStock`).
- Dashboard: `getDashboard()` → `admin/reports/dashboard` (`counts.activeFertilizers`, `counts.activeDealers`) + `admin/activity?limit=10`.
- `ActivityText.format(Context, String action, String targetName): String` → Bangla sentence per action code from Task B3 (unknown code → targetName).

- [ ] **Step 1: Write tests:** add fertilizer posts `unit:'kg'` for `কেজি` and `type`; add dealer 409 phone → `PHONE_TAKEN`; adjust below zero → `NEGATIVE_STOCK`; dashboard maps counts, lowStock and 3 activity entries; `ActivityText` for `sale_created`/`SB-0001` contains `SB-0001`.
- [ ] **Step 2–4:** fail → implement → pass.
- [ ] **Step 5:** Manual on emulator as admin: dashboard numbers; edit a Mock fertilizer's Bangla fields; set a dealer's stock.
- [ ] **Step 6: Commit** `git commit -m "connect admin screens to api"`

### Task A7: Remove mock layer, docs, final pass

**Files:** Delete `…/data/store/MockDataStore.java`, `…/data/source/*`, `…/data/model/MockData.java`, `…/data/model/Admin.java`, `…/data/model/Stock.java` (if unused), `…/data/repository/ActivityLog.java`, `app/src/main/assets/mock_data.json`, tests `MockDataStoreTest`, `JsonDataSourceTest`, `TestStores`. Modify `PROJECT_GUIDE.md` (data section, demo accounts → backend phones, running backend locally + emulator URL).

- [ ] **Step 1:** Delete; `grep -rn "MockDataStore\|mock_data" app/src` → no hits.
- [ ] **Step 2:** `./gradlew assembleDebug testDebugUnitTest` → pass.
- [ ] **Step 3:** Full manual pass on emulator: farmer → dealer login/sale/history/password → admin all four tabs.
- [ ] **Step 4: Commit and push** `git commit -m "remove mock data, app now uses backend"`; `git push origin main`.
