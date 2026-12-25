## Client Credit Score Check

A new feature was added that checks a client's credit score before a transaction was allowed.
The tests were written first, then a stub was written, then the real code was written, then the code was cleaned up.
All tests are passed.

## What Was Built

`CreditScoreService` was created in `src/main/java/banking/CreditScoreService.java`
with one method:

```java
check(int creditScore, double amount, String accountStatus)
```

Three inputs are taken: the credit score, the amount in dollars, and the account status.
`true` is returned when the transaction is allowed and `false` is returned when it is not allowed.

The three checks are run in this order:

1. **Account status first.** `false` is returned for a `Closed` or `Suspended` account.
   The score is not checked for these accounts.
2. **Score range second.** An error is thrown when the score is below 300 or above 850.
   The error message is `Invalid credit score. Score must be between 300 and 850.`
3. **Amount threshold last.** An amount of 500.00 or less is always allowed for a `Verified` account.
   An amount above 500.00 requires a score of 600 or more.

`amount` was made a `double` because money has cents. The boundary is between
500.00 and 500.01. 500.01 cannot be held by an `int`.

## Decisions That Were Made

**Denial message.** Only `true` or `false` is returned by the method. The required message cannot be sent by the method alone:

> Transaction denied: Credit score below 600 threshold for high-value requests.

A second method, `denialMessage(...)`, was therefore added. That exact message is returned by it
only for a `Verified` account with an amount above 500.00 and a score below 600.
An empty text is returned by it in all other cases. The main method is kept simple in this way,
and the exact message can still be checked by the tests.

**Order of checks.** The status check is placed before the score range check.
This matters for a `Closed` account with an invalid score like 900. `false` with no error is the correct
result, because the method is stopped by the state check first.

**What a suspended account can do.** `Suspended` was treated the same as `Closed`
for this feature: `false` is returned immediately for both, even with a good score.


