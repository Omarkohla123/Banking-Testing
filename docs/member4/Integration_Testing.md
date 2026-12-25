> Historical team snapshot before the final repairs. For the revised state policy, ledger, diagrams and results see [sections 5 and 7](../report/main.pdf).

# Member 4 — Integration Testing

## 1. Architecture & Testing Strategy

### Real Wiring vs. Mockito Isolation

![Integration Testing Strategy](diagrams/integration_test_layers.svg)

[Editable DOT](diagrams/integration_test_layers.dot) · [High-res PNG](diagrams/integration_test_layers.png)

### Transfer Integration Sequence Diagram

![Transfer Integration Sequence Diagram](diagrams/transfer_sequence_diagram.svg)

[High-res PNG](diagrams/transfer_sequence_diagram.png)

### Shared Web Architecture & Cross-Tab Sync

![Shared Web Architecture](diagrams/shared_web_architecture.svg)

[Editable DOT](diagrams/shared_web_architecture.dot) · [High-res PNG](diagrams/shared_web_architecture.png)

- **Real integration (`IT01`–`IT11`):** Wires real `ClientController`, `AccountService`, and `Account` instances with a deterministic `MutableClock` to verify multi-layer behavior, exact response messages, state propagation, and next-day limit resets.
- **Mockito isolation (`IT12`–`IT14`):** Mocks `AccountService` to verify exact delegation calls and null-argument constructor guards without side effects.

---

## 2. Integration Test Case Table (`ClientControllerIntegrationTest.java`)

All 14 JUnit 5 test methods passed on branch `member4` (`Tests run: 14, Failures: 0, Errors: 0`).

Exact Guidelines §4 transfer error message asserted:  
`Transfer failed: Check status, balance, or transfer limit ($1,000.00)`

| ID | Input | Precondition | Expected Result | Actual Result |
| --- | --- | --- | --- | --- |
| IT01 | `handleDeposit("ACC-1001", 250.0)` | `Verified` (2500) | `"Deposit successful"`, balance `2750.0` | Pass |
| IT02 | `handleDeposit` on `Closed`, `Unverified`, `0`, `-50`, `ACC-9999` | Mixed accounts | Starts with `"Deposit failed"`; balances unchanged | Pass |
| IT03 | `handleWithdrawal("ACC-1001", 500.0)` | `Verified` (2500) | `"Withdrawal successful"`, balance `2000.0` | Pass |
| IT04 | `handleWithdrawal` on `Suspended`, `Closed`, `Unverified`, `5000`, `0`, `-10`, `ACC-9999` | Mixed accounts | Starts with `"Withdrawal failed"`; balances unchanged | Pass |
| IT05 | `handleTransfer("ACC-1001", "ACC-2001", 1000.0)` | `Verified` (2500 → 200) | `"Transfer successful"`, balances `1500`/`1200`, remaining limit `0.0` | Pass |
| IT06 | `handleTransfer("ACC-1001", "ACC-2001", 1000.01)` | `Verified` (2500 → 200) | Exact §4 message; balances & daily total unchanged | Pass |
| IT07 | `handleTransfer` missing src/dst, `Suspended`/`Closed`/`Unverified` src, `Closed`/`Unverified` dst, self, `0`, `-20`, overdraft | Mixed accounts | `"Account not found"` or exact §4 message; balances unchanged | Pass |
| IT08 | `600` + `400` + `0.01` same day, then `250` next day (`MutableClock.advanceDays(1)`) | `Verified` (2500 → 200) | First two succeed, `0.01` fails with exact §4 message; next-day `250` succeeds | Pass |
| IT09 | `333.33` + `333.33` + `333.34` + `0.01` same day | `Verified` (2500 → 200) | First three succeed (`BigDecimal` exact `0.0` remaining); `0.01` fails | Pass |
| IT10 | `AdminVerify` → deposit; `Violation` → withdraw/transfer; `Appeal` → withdraw | `ACC-1004` / `ACC-1001` | Operations reflect updated state immediately through controller | Pass |
| IT11 | `addAccount(null)`, `findAccount(null)`, `getDailyTransferred(null)`, `getRemainingDailyTransferLimit(null)`, mutate `getAccounts()` | Default service (5 accounts) | `IllegalArgumentException`, `null`, `0.0`, `1000.0`, `UnsupportedOperationException` | Pass |
| IT12 | Mocked `AccountService.processDeposit` (`true`/`false`) | Mockito mock | Exact messages; `verify` & `verifyNoMoreInteractions` pass | Pass |
| IT13 | Mocked `AccountService.processWithdrawal` (`true`/`false`) | Mockito mock | Exact messages; `verify` & `verifyNoMoreInteractions` pass | Pass |
| IT14 | Mocked `AccountService.findAccount` + null constructor args | Mockito mock | Transfer checks both accounts; missing target skips transfer; null ctor throws `NullPointerException` | Pass |

---

## 3. JaCoCo Coverage Summary (Measured on Branch `member4`)

Source: `target/site/jacoco/jacoco.csv` (JaCoCo `0.8.14`, JDK 25, target 17).

| Class | Instructions | Branches | Lines | Methods |
| --- | --- | --- | --- | --- |
| `banking.Account` | 288 / 292 (98.63%) | **87 / 87 (100.00%)** | 67 / 69 (97.10%) | 12 / 13 (92.31%) |
| `banking.AccountService` | **74 / 74 (100.00%)** | **12 / 12 (100.00%)** | **20 / 20 (100.00%)** | **6 / 6 (100.00%)** |
| `banking.ClientController` | **161 / 161 (100.00%)** | **16 / 16 (100.00%)** | **40 / 40 (100.00%)** | **9 / 9 (100.00%)** |
| `banking.TransactionProcessor` | 33 / 36 (91.67%) | **12 / 12 (100.00%)** | 9 / 10 (90.00%) | 1 / 2 (50.00%) |
| **Total** | **556 / 563 (98.76%)** | **127 / 127 (100.00%)** | **136 / 139 (97.84%)** | **28 / 30 (93.33%)** |
