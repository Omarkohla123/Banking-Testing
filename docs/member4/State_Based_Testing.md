> Historical team snapshot before the final repairs. For the revised state policy, ledger, diagrams and results see [sections 5 and 7](../report/main.pdf).

# Member 4 — Section D: State-Based Testing

## 1. Account Lifecycle State Diagram (Guidelines §3)

![Account Lifecycle State Diagram](diagrams/account_state_diagram.svg)

[Editable DOT](diagrams/account_state_diagram.dot) · [High-res PNG](diagrams/account_state_diagram.png)

## 2. State Transition Matrix & Test Traceability

![State Transition Matrix](diagrams/state_transition_matrix.svg)

[High-res PNG](diagrams/state_transition_matrix.png)

Rows represent the current account state; columns represent trigger events. Every unmarked/illegal cell returns `false` from `Account.canTransition(trigger)` and leaves the state unchanged.

| Current State | Register | AdminVerify (`Verify` alias) | AdminReject | Violation | AdminClose (`AdminAction` alias) | Appeal |
| --- | --- | --- | --- | --- | --- | --- |
| **[Initial]** | → **Unverified** (valid onboarding data) | Illegal | Illegal | Illegal | Illegal | Illegal |
| **Unverified** | Illegal | → **Verified** (KYC verified) | → **Closed** (invalid docs / timeout) | Illegal, no change | Illegal (`AdminClose`); → **Closed** (`AdminAction` legacy) | Illegal, no change |
| **Verified** | Illegal | Illegal, no change | Illegal, no change | → **Suspended** (fraud / violation) | → **Closed** (request / compliance) | Illegal, no change |
| **Suspended** | Illegal | Illegal, no change | Illegal, no change | Illegal, no change | → **Closed** (unresolved / ban) | → **Verified** (appeal & fee paid) |
| **Closed** *(terminal)* | Illegal | Illegal, no change | Illegal, no change | Illegal, no change | Illegal, no change | Illegal, no change |

### State-Dependent Feature Permissions

| State | `deposit()` | `withdraw()` | `transfer()` (source) | `transfer()` (target) |
| --- | --- | --- | --- | --- |
| **Unverified** | Blocked (`false`) | Blocked (`false`) | Blocked (`false`) | Blocked (`false`) |
| **Verified** | Allowed | Allowed | Allowed | Allowed |
| **Suspended** | Allowed *(Guidelines §2)* | Blocked (`false`) | Blocked (`false`) | Allowed |
| **Closed** | Blocked (`false`) | Blocked (`false`) | Blocked (`false`) | Blocked (`false`) |

---

## 2. State-Based Test Case Table (`StateBasedTest.java`)

All 36 JUnit 5 test executions passed on branch `member4` (`Tests run: 36, Failures: 0, Errors: 0`).

| ID | Input | Precondition | Expected Result | Actual Result |
| --- | --- | --- | --- | --- |
| ST01 | `Account.register("ACC-3001", 500.0)` | Initial (no account) | Status `Unverified`, balance `500.0` | Pass |
| ST02 | `updateStatus("AdminVerify")` | `Unverified` | `canTransition=true`, status `Verified` | Pass |
| ST03 | `updateStatus("AdminReject")` | `Unverified` | `canTransition=true`, status `Closed` | Pass |
| ST04 | `updateStatus("Violation")` | `Verified` | `canTransition=true`, status `Suspended` | Pass |
| ST05 | `updateStatus("AdminClose")` | `Verified` | `canTransition=true`, status `Closed` | Pass |
| ST06 | `updateStatus("Appeal")` | `Suspended` | `canTransition=true`, status `Verified` | Pass |
| ST07 | `updateStatus("AdminClose")` | `Suspended` | `canTransition=true`, status `Closed` | Pass |
| ST08 | `updateStatus("Violation")` | `Unverified` | `canTransition=false`, stays `Unverified` | Pass |
| ST09 | `updateStatus("AdminClose")` | `Unverified` | `canTransition=false`, stays `Unverified` | Pass |
| ST10 | `updateStatus("Appeal")` | `Unverified` | `canTransition=false`, stays `Unverified` | Pass |
| ST11 | `updateStatus("AdminVerify")` | `Verified` | `canTransition=false`, stays `Verified` | Pass |
| ST12 | `updateStatus("AdminReject")` | `Verified` | `canTransition=false`, stays `Verified` | Pass |
| ST13 | `updateStatus("Appeal")` | `Verified` | `canTransition=false`, stays `Verified` | Pass |
| ST14 | `updateStatus("AdminVerify")` | `Suspended` | `canTransition=false`, stays `Suspended` | Pass |
| ST15 | `updateStatus("AdminReject")` | `Suspended` | `canTransition=false`, stays `Suspended` | Pass |
| ST16 | `updateStatus("Violation")` | `Suspended` | `canTransition=false`, stays `Suspended` | Pass |
| ST17 | `updateStatus("AdminVerify")` | `Closed` | `canTransition=false`, stays `Closed` | Pass |
| ST18 | `updateStatus("AdminReject")` | `Closed` | `canTransition=false`, stays `Closed` | Pass |
| ST19 | `updateStatus("Violation")` | `Closed` | `canTransition=false`, stays `Closed` | Pass |
| ST20 | `updateStatus("AdminClose")` | `Closed` | `canTransition=false`, stays `Closed` | Pass |
| ST21 | `updateStatus("Appeal")` | `Closed` | `canTransition=false`, stays `Closed` | Pass |
| ST22 | `updateStatus("Verify")` | `Unverified` | Legacy alias → `Verified` | Pass |
| ST23 | `updateStatus("AdminAction")` | `Unverified` | Legacy alias → `Closed` | Pass |
| ST24 | `updateStatus("AdminAction")` | `Verified` | Legacy alias → `Closed` | Pass |
| ST25 | `updateStatus("AdminAction")` | `Suspended` | Legacy alias → `Closed` | Pass |
| ST26 | `Verify`, `AdminAction`, `Violation`, `Appeal`, `Unknown`, `null` | `Closed` | All blocked; stays `Closed` | Pass |
| ST27 | `null` status / `null` trigger / `UnknownTrigger` | Various | No NPE; all operations/transitions return `false` | Pass |
| ST28 | `deposit`, `withdraw`, `transfer` (source & target) | `Unverified` (1000) | All `false`; balances unchanged | Pass |
| ST29 | `deposit(100)`, `withdraw(50)`, `transfer(250)` | `Verified` (1000 → 200) | All `true`; balances `800` / `450` | Pass |
| ST30 | `withdraw(50)`, `transfer(50)`, `deposit(100)` | `Suspended` (1000) | Withdraw/transfer `false`; deposit `true` (balance `1100`) | Pass |
| ST31 | `deposit`, `withdraw`, `transfer` (source & target) | `Closed` (1000) | All `false`; balances unchanged | Pass |
| ST32 | Self-transfer, `NaN`, `Infinity`, `null` target status | `Verified` (1000) | All `false`; balances unchanged | Pass |
| ST33 | Register → Verify → Deposit → Withdraw → Violation → Appeal → Transfer → AdminClose | `ACC-4001` (0) | Each step matches lifecycle rules; final ops blocked | Pass |
| ST34 | Register → `AdminReject` → `AdminVerify` → `deposit(100)` | `ACC-4003` (0) | Stays `Closed`; deposit blocked | Pass |
| ST35 | `Verified` → `Violation` → `AdminClose` → `Appeal` → `withdraw(10)` | `ACC-4004` (300) | Stays `Closed`; withdraw blocked | Pass |
| ST36 | `AdminAction` on `"Frozen"` status; transfer to target whose `deposit()` returns `false` | Unknown state / failing target | `canTransition=false`, stays `"Frozen"`; source balance stays `500` | Pass |
