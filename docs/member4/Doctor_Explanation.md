> Historical team snapshot before the final repairs. For the revised state policy, ledger, diagrams and results see [sections 5 and 7](../report/main.pdf).

# Member 4 Implementation Walkthrough (For Dr. Islam El-Maddah)

**Course:** Software Testing, Verification and Validation (CSE341, CSE338, CSE225) — Fall 2026  
**Branch:** `member4` (created from `5f76f11`, awaiting approval before merging into `master`)  
**Scope:** Member 4 technical deliverables — Section D (State-Based Testing), Integration Testing, Shared Web Assets (`style.css` & `bank.js`), and bug fixes found during codebase review. *(Final team report and presentation are intentionally excluded.)*

---

## 1. Executive Summary

I implemented all technical responsibilities assigned to Member 4 and fixed the bugs found in the existing Java classes, web UI, tests, and Maven configuration:

1. **Section D — State-Based Testing (`StateBasedTest.java`):** 36 test executions covering every legal and illegal cell of the Guidelines §3 State Transition Matrix, legacy trigger compatibility, null/unknown safety, full multi-step account lifecycles, state-dependent transaction permissions, and atomic transfer rollback.
2. **Integration Testing (`ClientControllerIntegrationTest.java`):** 14 test methods covering both real end-to-end flows (`ClientController → AccountService → Account`) and Mockito-isolated controller delegation checks, including cumulative daily `$1,000.00` transfer limit enforcement with an injectable `Clock`.
3. **Shared Web Infrastructure (`web/style.css`, `web/bank.js`):** A unified stylesheet and `localStorage`-backed store (`window.BankStore`) used by `login.html` and `dashboard.html` and ready for Member 5's `admin.html`, keeping exact backward compatibility with Member 3's storage keys (`banking_accounts`, `active_account`).
4. **Bug Fixes Across Java, Web UI, Tests, and Build:** Fixed all reproducible bugs I owned or found while **deliberately leaving `TransactionProcessor.java` and `mutants/M1`–`M7/` untouched** to respect teammate scope and characterization tests.

### Final Verification Results

| Metric | Result |
| --- | --- |
| Java test suites (`AccountTest`, `AccountSpecDefectTest`, `AccountWhiteBoxTest`, `TransactionProcessorTest`, `StateBasedTest`, `ClientControllerIntegrationTest`) | **114 / 114 passed** (0 failures, 0 errors) |
| Selenium UI suites (`LoginPageTest`, `DashboardPageTest` in headless Chrome) | **28 / 28 passed** (13 + 15, run before the `resolveTargetStatus` refactor; web files unchanged) |
| **Total executed tests** | **142 / 142 passed** |
| Branch coverage (`Account`) | **87 / 87 (100.00%)** |
| Branch coverage (`AccountService`) | **12 / 12 (100.00%)** |
| Branch coverage (`ClientController`) | **16 / 16 (100.00%)** |
| Branch coverage (`TransactionProcessor`) | **12 / 12 (100.00%)** |
| **Project total branch coverage** | **127 / 127 (100.00%)** |

---

## 2. What I Implemented for Section D (State-Based Testing)

In `src/main/java/banking/Account.java`, I modeled the exact account lifecycle defined in Guidelines §3:

- **States:** `Unverified`, `Verified`, `Suspended`, `Closed` (exposed as constants `STATUS_UNVERIFIED`, `STATUS_VERIFIED`, `STATUS_SUSPENDED`, `STATUS_CLOSED`).
- **Initial transition:** Added `Account.register(accountNumber, initialBalance)` to construct new accounts in `Unverified`.
- **Single source of truth (`resolveTargetStatus`):** Replaced the old `switch` statement with a single private resolver used by both `canTransition(String trigger)` and `updateStatus(String trigger)`. This eliminated duplicated transition logic and dead `default:` branches.
- **Trigger support:** Supports every Guidelines §3 trigger (`AdminVerify`, `AdminReject`, `Violation`, `AdminClose`, `Appeal`) **and** preserves legacy aliases from the original starter code (`Verify`, `AdminAction`) so Member 2's `AccountWhiteBoxTest` continues passing without modification.
- **Terminal state enforcement:** `Closed` rejects **every** trigger (spec, legacy, unknown, and `null`) — including re-closing a `Closed` account.
- **Matrix difference between `AdminClose` and `AdminAction`:**
  - `AdminClose` follows Guidelines §3 strictly: allowed only from `Verified` or `Suspended` → `Closed` (illegal from `Unverified`, where `AdminReject` must be used).
  - `AdminAction` preserves the original starter code's behavior: allowed from `Unverified`, `Verified`, or `Suspended` → `Closed`, but **blocked** from `Closed`.

### Test Coverage (`src/test/java/banking/StateBasedTest.java`)

- `ST01`: `Account.register` enters `Unverified`.
- `ST02`–`ST07`: All 6 legal spec transitions (parameterized).
- `ST08`–`ST21`: All 14 illegal matrix transitions (parameterized), verifying both `canTransition == false` and unchanged status.
- `ST22`–`ST25`: Legacy alias transitions (`Verify`, `AdminAction`).
- `ST26`: `Closed` blocks legacy, invalid, and `null` triggers.
- `ST27`: `null` status, `null` trigger, and unknown trigger never throw `NullPointerException`.
- `ST28`–`ST31`: State-dependent operations (`deposit`, `withdraw`, `transfer` as source and target) across all 4 states.
- `ST32`: Self-transfer, `NaN`, `Infinity`, and `null` target status rejected.
- `ST33`–`ST35`: Three end-to-end lifecycle journeys (happy path + suspension + appeal + close; onboarding rejection; violation leading to permanent ban).
- `ST36`: Unknown status (`"Frozen"`) blocks `AdminAction`, and `transfer()` leaves the source balance intact if `target.deposit()` fails.

Full matrix and test case table are in [State_Based_Testing.md](State_Based_Testing.md).  
Diagrams: [Account State Diagram](diagrams/account_state_diagram.svg) ([PNG](diagrams/account_state_diagram.png)) · [Visual State Transition Matrix](diagrams/state_transition_matrix.svg) ([PNG](diagrams/state_transition_matrix.png)).

---

## 3. What I Implemented for Integration Testing

I tested the full layered flow: **`ClientController → AccountService → Account`**, combining **real object integration** with **Mockito-isolated delegation tests**.

### Key Engineering Improvements

1. **Cumulative Daily Transfer Limit (`ClientController.java`):**
   - Previously, `dailyTransferLimit = 1000.0` was checked only per transaction — a client could transfer `$600` twice in the same day.
   - I added an injectable `java.time.Clock` (defaulting to `Clock.systemDefaultZone()` in the existing 1-arg constructor for backward compatibility) and tracked daily outgoing totals per `(LocalDate, accountNumber)` using **`BigDecimal`** instead of `double` so `$333.33 + $333.33 + $333.34` sums to exactly `$1,000.00` without IEEE-754 drift.
   - Failed transfers never consume daily limit. Advancing the clock by 1 day resets the limit automatically.
2. **Exact Guidelines §4 Error Message:**
   - Fixed `"Transfer failed: Check status, balance, or transfer limit ($1000.0)"` → `"Transfer failed: Check status, balance, or transfer limit ($1,000.00)"` using `String.format(Locale.US, "$%,.2f", DAILY_TRANSFER_LIMIT)`.
3. **Null Safety & Encapsulation (`AccountService.java`):**
   - `addAccount(null)` now throws `IllegalArgumentException` instead of inserting a null entry that later crashes `findAccount`.
   - `findAccount(null)` safely returns `null`, and compares using `accountNumber.equals(acc.getAccountNumber())`.
   - Added `getAccounts()` returning `Collections.unmodifiableList(accounts)`.
4. **Real + Mockito Test Strategy (`ClientControllerIntegrationTest.java`):**
   - `IT01`–`IT11` run against real `AccountService` and `Account` instances, including a controllable `MutableClock` for deterministic day-rollover testing.
   - `IT12`–`IT14` mock `AccountService` with Mockito to prove `ClientController` delegates correctly (`verify`, `verifyNoMoreInteractions`, constructor null guards).

Full architecture diagram and test case table are in [Integration_Testing.md](Integration_Testing.md).  
Diagrams: [Integration Test Layers](diagrams/integration_test_layers.svg) ([PNG](diagrams/integration_test_layers.png)) · [Transfer Sequence Diagram](diagrams/transfer_sequence_diagram.svg) ([PNG](diagrams/transfer_sequence_diagram.png)) · [Shared Web Architecture](diagrams/shared_web_architecture.svg) ([PNG](diagrams/shared_web_architecture.png)).

---

## 4. Shared Web Architecture (`web/style.css` & `web/bank.js`)

The team plan assigned Member 4 to provide shared `style.css` and `bank.js` so `login.html`, `dashboard.html`, and Member 5's `admin.html` operate on a single synchronized account store.

- **Backward compatibility:** Preserved Member 3's exact `localStorage` keys (`banking_accounts`, `active_account`), default accounts (`ACC-1001`–`ACC-1003`, `ACC-2001`, plus added `ACC-1004` in `Unverified` state), DOM element IDs, and computed badge colors (`green`, `orange`, `red`).
- **Additional shared keys:**
  - `banking_audit_log` — automatically records every allowed and blocked state transition for Member 5's `admin.html` audit pane.
  - `banking_daily_transfers` — tracks cumulative outgoing transfers per `(YYYY-MM-DD, accountNumber)`.
  - `banking_transactions` — records deposits, withdrawals, and transfers for the `View Statement` table in `dashboard.html`.
- **Integer-cent arithmetic:** `bank.js` performs all balance and daily-limit calculations in integer cents (`toCents` / `fromCents`) to eliminate floating-point bugs in the browser.
- **Real-time cross-tab lock:** `BankStore.onStoreChange(callback)` wraps the browser `storage` event so suspending an account in `admin.html` immediately locks `dashboard.html` in another tab.

---

## 5. Summary of Every Bug Fixed

### Java & Build Fixes

| File | Bug Found | Fix Applied | Verified By |
| --- | --- | --- | --- |
| `Account.java` | `Unverified` accounts could deposit, withdraw, and transfer (both as source and target). | Blocked `Unverified` across `deposit`, `withdraw`, and `transfer`. | `AccountSpecDefectTest` (now 2/2 pass!), `ST28`, `IT02`, `IT04`, `IT07` |
| `Account.java` | Self-transfers (`source == target`) were permitted. | Added `targetAccount == this` guard in `transfer()`. | `ST32`, `IT07` |
| `Account.java` | `transfer()` debited `this.balance` without checking `targetAccount.deposit(amount)` return value. | Invokes `targetAccount.deposit(amount)` first and debits `this.balance` only if it returns `true`. | `ST36` |
| `Account.java` | Non-finite amounts (`NaN`, `Infinity`) and `null` status/trigger caused invalid states or `NullPointerException`. | Added `Double.isFinite` check and null-safe `STATUS_*.equals(...)` comparisons. | `ST27`, `ST32` |
| `Account.java` | Missing `AdminVerify`, `AdminReject`, `AdminClose` triggers; `Closed` was not explicitly guarded as terminal. | Implemented `resolveTargetStatus` supporting all Guidelines §3 triggers + legacy aliases, with `Closed` strictly terminal. | `ST02`–`ST26` |
| `AccountService.java` | No null checks in `addAccount` / `findAccount`. | Fail-fast `IllegalArgumentException` on null account; null-safe `findAccount`; unmodifiable `getAccounts()`. | `IT11` |
| `ClientController.java` | Daily `$1,000.00` limit enforced per call only, not cumulatively per day. | Added `Clock`-injected daily transfer tracking with `BigDecimal`. | `IT08`, `IT09` |
| `ClientController.java` | Error message printed `($1000.0)` instead of Guidelines §4 `($1,000.00)`. | Formatted with `String.format(Locale.US, "$%,.2f", DAILY_TRANSFER_LIMIT)`. | `IT06`, `IT07`, `IT08`, `IT10` |
| `pom.xml` | `mockito-core 5.11.0` and `jacoco-maven-plugin 0.8.12` failed to instrument classes on **JDK 25** (class file major version 69). | Upgraded to `mockito-core 5.25.0` and `jacoco-maven-plugin 0.8.14` (both remain compatible with Java 17/21 teammates). | Full Maven build & JaCoCo report green |

### Web UI & UI Test Fixes

| File | Bug Found | Fix Applied | Verified By |
| --- | --- | --- | --- |
| `web/login.html` | Whitespace-only Client ID (`"   "`) triggered the format error instead of blank error. | Trimmed `clientId` before validation. | `LoginPageTest.showsExpectedError` |
| `web/login.html` | Logging in as a client never passed the chosen account to `dashboard.html`. | Calls `BankStore.setActiveAccount(id)` before redirecting to plain `dashboard.html` (preserving `endsWith("dashboard.html")`). | `LoginPageTest.clientRoutesToDashboardAndSelectsLoggedInAccount` |
| `web/dashboard.html` | `?account=ACC-9999` poisoned `localStorage.active_account`, displaying `ACC-1001` while failing every button click as `"unknown"`. | `getActiveAccountNumber()` validates query param and stored key against existing accounts before saving/returning. | `DashboardPageTest.invalidQueryAccountDoesNotPoisonActiveAccount` |
| `web/dashboard.html` | `0.001` rounded silently to `$0.00` change while reporting `"Deposit successful"`. | `BankStore.parseAmount()` rejects amounts with more than 2 decimal places. | `DashboardPageTest.moreThanTwoDecimalPlacesIsRejected` |
| `web/dashboard.html` | Errors rendered twice (in both `#errorMsg` and `#notification`). | `showError()` writes only to `#errorMsg` and clears `#notification`. | `DashboardPageTest.negativeAmountShowsErrorAndBlocksDeposit` |
| `web/dashboard.html` | `Unverified` fell into the `else` branch and rendered as Red (`status-closed`). | Added distinct `.status-unverified` slate-gray badge with all transaction buttons disabled. | `DashboardPageTest.unverifiedStatusIsDistinctAndAllButtonsDisabled` |
| `web/dashboard.html` | Transfer limit was per-transaction only; custom error text didn't match Guidelines §4; no target `ACC-XXXX` validation; no `View Statement` panel. | `BankStore.transfer()` enforces cumulative daily `$1,000.00` limit, target regex, self-transfer block, and exact Guidelines §4 error text; added `View Statement` button/table and remaining-limit display. | `DashboardPageTest` (transfer limit & statement tests) |
| `LoginPageTest.java` | `passwordOfFourCharactersIsAccepted()` duplicated `clientRoutesToDashboard()` with identical inputs and assertions. | Updated `clientRoutesToDashboardAndSelectsLoggedInAccount()` to use distinct inputs (`ACC-1002`, `Pass99`) and assert the dashboard loads `ACC-1002`. | `LoginPageTest` (13/13) |
| `LoginPageTest.java` & `DashboardPageTest.java` | Opened visible Chrome windows on every test. | Configured `--headless=new --disable-gpu` for clean, fast, reproducible runs. | Both UI suites (28/28) |

---

## 6. What I Intentionally Did NOT Change (And Why)

1. **`src/main/java/banking/TransactionProcessor.java`:** Left completely unchanged on purpose. Member 2's `TransactionProcessorTest` (`WB04`, `WB11`, `WB14`, `WB15`) explicitly characterizes the starter code's behavior (allowing `Suspended` at `<= 100` and scores outside `300..850`). Changing it now would break Member 2's test suite and overlap with Member 5's Section E TDD feature (`CreditScoreService`). These findings remain tracked as `TP-01` and `TP-02` in `docs/member2/Defect_Report.md` pending TA confirmation.
2. **`mutants/M1`–`M7/Account.java`:** Left untouched. Those mutants were generated from baseline commit `612ee62` so Member 3 can run `AccountTest` against `Original (612ee62)` vs `M1`–`M7` fairly. Because `AccountTest` does not touch `Unverified`, `AccountTest` still passes 19/19 on our fixed `Account.java` as well, but Member 3 should keep using commit `612ee62` as the mutation baseline for apples-to-apples comparison.
3. **`Suspended` deposit policy:** Kept `deposit()` enabled on `Suspended` accounts in both Java and `bank.js` to stay consistent with Guidelines §2 (which disables only Withdraw and Transfer) and Member 1's `AccountTest.depositToSuspendedIsAllowedByCode()`. **Open question for the TA:** Guidelines §3 and the assignment PDF p. 8 describe `Suspended` as "view-only" — clarify whether deposits should also be blocked.
4. **`web/admin.html` & Section E TDD:** Owned by Member 5. Our `web/style.css` and `web/bank.js` (`canTransition`, `transitionStatus`, `getAuditLog`, `onStoreChange`) are already built so Member 5 can plug `admin.html` straight in.
5. **Final report & presentation:** Excluded as requested.

---

## 7. How to Reproduce Everything

From the repository root on branch `member4`:

```powershell
# All Java tests + JaCoCo coverage report (excludes opt-in TransactionProcessorSpecCheck)
mvn -B -ntp "-Dtest=AccountTest,AccountSpecDefectTest,AccountWhiteBoxTest,TransactionProcessorTest,StateBasedTest,ClientControllerIntegrationTest" clean test

# Headless Selenium UI tests (requires Chrome)
mvn -B -ntp "-Dtest=LoginPageTest,DashboardPageTest" test

# Open HTML coverage report
Start-Process .\target\site\jacoco\index.html
```

*(Note: `TransactionProcessorSpecCheck` is intentionally excluded because it asserts Section E rules against the unchanged starter `TransactionProcessor`.)*
