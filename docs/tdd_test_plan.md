# Client Credit Score Check
## 1. Purpose

Add a new feature, **Client Credit Score Check**, using Test-Driven Development (TDD).

TDD means:

1. **RED** — write tests first and watch them fail.
2. **Stub** — add a small method that compiles but returns a dummy value.
3. **GREEN** — write the real code until all tests pass.
4. **REFACTOR** — clean up the code and run the tests again.

The goal is to prove the feature is tested before it is built, and to show the RED → GREEN → REFACTOR steps in Git history and in the TDD Summary.

---

## 2. Scope

### In scope

- New class: `CreditScoreService`
- New method: `check(int creditScore, double amount, String accountStatus)` returning `boolean`
- New test class: `CreditScoreServiceTest` with test cases `TDD01` to `TDD11`
- Exact exception message for an invalid credit score
- Exact denial message for a high-value request with a low credit score

### Out of scope

- No change to `Account`, `AccountService`, `ClientController`, or `TransactionProcessor`
- No database or file storage
- No GUI / HTML page for this feature
- No real credit-score lookup — the score is passed in as an input

---

## 3. Inputs

| Input | Type | Meaning |
| --- | --- | --- |
| `creditScore` | `int` | The client's credit score. Valid range is 300 to 850. |
| `amount` | `double` | The transaction amount in dollars. |
| `accountStatus` | `String` | The account state: `Verified`, `Suspended`, or `Closed`. |

---

## 4. Rules and Expected Behaviour

The three checks run in this order. The order matters: an early check can stop the method before a later check runs.

### Check 1 — Account state (first)

- If the account is `Closed`, return `false`.
- If the account is `Suspended`, return `false`, even with the best valid score.
- Only a `Verified` account continues to the next checks.

### Check 2 — Score range (second)

- If `creditScore` is less than 300 or greater than 850, throw:
  `IllegalArgumentException` with the exact message:
  `Invalid credit score. Score must be between 300 and 850.`
- Scores 300 and 850 are valid (boundary values).

### Check 3 — Threshold (third, `Verified` accounts only)

- If `amount <= 500.00`, the request is not high-value: return `true`.
- If `amount > 500.00`, the request is high-value: the score must be `>= 600`.
  - Score `>= 600` → return `true`.
  - Score `< 600` (but still in the valid range 300–850) → return `false` with the denial message (see Section 5).

---

## 5. Denial Message Decision

**Problem:** The proposed method `check(...)` returns only a `boolean`. A boolean alone cannot carry the required denial text:

`Transaction denied: Credit score below 600 threshold for high-value requests.`

**Decision:** Keep `check(...)` as a boolean-only method so the API stays simple, and add a small helper in `CreditScoreService` that returns the denial text when needed:

```java
public String denialMessage(int creditScore, double amount, String accountStatus)
```

- The helper returns the exact denial message above when `check(...)` returns `false` for a `Verified` high-value request (`amount > 500.00` with `creditScore < 600`).
- The helper returns an empty string (`""`) in all other cases.
- Tests can therefore check both facts: the boolean result **and** the exact message text.

This decision will be recorded again in `docs/tdd_summary.md` so the final report explains it.

---

## 6. Test Cases

Table format (same as the team format): **ID, Input, Precondition, Expected result, Actual result**.  
The `Actual result` column is left blank until the tests are run in Step 2 (RED).

| ID | Input | Precondition | Expected result | Actual result |
| --- | --- | --- | --- | --- |
| TDD01 | `creditScore=750, amount=100.00` | `accountStatus=Closed` | `false` — state check first | |
| TDD02 | `creditScore=850, amount=100.00` | `accountStatus=Suspended` | `false`, even with the best valid score | |
| TDD03 | `creditScore=299, amount=100.00` | `accountStatus=Verified` | `IllegalArgumentException` with message `Invalid credit score. Score must be between 300 and 850.` | |
| TDD04 | `creditScore=851, amount=100.00` | `accountStatus=Verified` | `IllegalArgumentException` with message `Invalid credit score. Score must be between 300 and 850.` | |
| TDD05 | `creditScore=300, amount=100.00` | `accountStatus=Verified` | `true` — lower boundary is valid | |
| TDD06 | `creditScore=850, amount=100.00` | `accountStatus=Verified` | `true` — upper boundary is valid | |
| TDD07 | `creditScore=300, amount=500.00` | `accountStatus=Verified` | `true` — 500 is not high-value | |
| TDD08 | `creditScore=599, amount=500.01` | `accountStatus=Verified` | `false`, with denial message `Transaction denied: Credit score below 600 threshold for high-value requests.` | |
| TDD09 | `creditScore=600, amount=500.01` | `accountStatus=Verified` | `true` — score >= 600 | |
| TDD10 | `creditScore=599, amount=500.00` | `accountStatus=Verified` | `true` — boundary: 500 is not high-value | |
| TDD11 | `creditScore=900, amount=100.00` | `accountStatus=Closed` | `false` without exception — state check precedes range check; confirm with the TA | |

