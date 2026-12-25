# Member 2 | Defect report

## Evidence and scope

Team plan page 3 asks for two validator findings. Guidelines §§4 and 7 assign the range check and immediate Suspended rejection to the new Client Credit Score Check. The current [TransactionProcessor](../../src/main/java/banking/TransactionProcessor.java) has four inputs, including an unused balance. Section E describes a three-input feature. The observed differences are reproducible. Whether the current method must implement Section E needs TA confirmation. The team plan alone does not settle the scope.

The [specification run](evidence/junit.csv) produced five assertion failures, no errors or skips. The [characterization tests](../../src/test/java/banking/TransactionProcessorTest.java) show what the validator actually returned. The [comparison tests](../../src/test/java/banking/TransactionProcessorSpecCheck.java) assert the Section E expectations on the same inputs. No production code was changed.

From the repository root, use either selection in PowerShell. A failing Maven result is expected for these comparisons on 612ee62.

```powershell
mvn.cmd "-Djacoco.skip=true" "-Dtest=TransactionProcessorSpecCheck" test
mvn.cmd "-Djacoco.skip=true" "-Dtest=AccountSpecDefectTest" test
```

## TP-01 · Suspended transactions at or below 100

**Potential specification discrepancy.** Guidelines §7 rule 1 requires immediate rejection of Suspended or Closed accounts. Team plan page 3 step 7 calls out the differing guard.

1. Use status Suspended, balance 1000 and score 850. Call `TransactionProcessor.validateTransactionMetrics(100, 1000, "Suspended", 850)`.
2. Compare the return with false. Repeat with 100.01 as a boundary control.

Section E expects false in both cases. WB04 returned true at 100 and WB44 failed on that value. WB05 returned false at 100.01. WB15 also returned true at 100 with score 599. Line 15 requires both Suspended and amount above 100. A positive amount up to 100 also cannot exceed 500. A caller relying on this validator alone could approve a small request that Section E would reject. Account withdrawal and transfer have their own Suspended guards.

**Suggested resolution.** Confirm the intended contract. If applicable, reject Suspended together with Closed before checking the score. Otherwise keep the rule in the new feature and distinguish the two APIs in documentation.

## TP-02 · Out-of-range scores do not throw

**Potential specification discrepancy.** Guidelines §4 Credit Score Logic and §7 rule 2 require an inclusive range of 300–850 after the status check.

1. Use status Verified, balance 1000 and amount 100 so the amount threshold cannot reject the request.
2. Call `TransactionProcessor.validateTransactionMetrics(100, 1000, "Verified", score)` separately for 299 and 851. Compare these with 300 and 850.
3. For 299 and 851 expect `IllegalArgumentException` with the exact message `Invalid credit score. Score must be between 300 and 850.`

WB11 and WB14 returned true. WB45 and WB46 failed because no exception was thrown, so their message assertions could not run. WB12 and WB13 returned true at the valid endpoints. Lines 18–21 compare only against 600 and 500. Invalid data can therefore appear to be a valid approval.

**Suggested resolution.** If these rules apply, validate the inclusive range after the state check and before the high-value decision. Preserve the specified exception type and text. Confirm where the separate §7 rule 3 denial message belongs since this method returns only a Boolean.

## Confirmed Account defects reproduced with Member 1's tests

Guidelines §3 expressly prohibits both operations on Unverified accounts. Each reproduction uses a fresh `new Account("ACC-1004", 1000, "Unverified")`. These are Member 1's existing cases. Their assertions measure the return value only.

ID | Affected method | Steps and input | Expected | Measured | Existing test in AccountSpecDefectTest | Suggested correction
---|---|---|---|---|---|---
AC-01 | Account.deposit, line 18 | Construct as above, call deposit(100), compare to false | false, unchanged funds | true | depositToUnverifiedShouldFail | Reject Unverified before crediting
AC-02 | Account.withdraw, line 26 | Construct as above, call withdraw(100), compare to false | false, unchanged funds | true | withdrawFromUnverifiedShouldFail | Reject Unverified before debiting

The account can move money before verification because neither guard checks Unverified. Member 4 can reference these results in the combined report without counting them twice.

## Other source observations for coordination

- The §3 description “view-only” for Suspended accounts is ambiguous about deposits. §2 explicitly disables withdrawal and transfer. Account allows deposits while Suspended, as Member 1's passing `depositToSuspendedIsAllowedByCode` demonstrates. Clarify the deposit policy before classifying it.
- Guidelines §3 uses AdminVerify, AdminReject and AdminClose. The current switch uses Verify and AdminAction for verification and closure and has no explicit AdminReject. Member 4 owns state conformance.
- Guidelines §4 describes per-day and per-transfer limits. Account checks a supplied limit per call. ClientController supplies 1000 and tracks no daily total. Its failure string interpolates 1000.0 instead of 1,000.00. These are observations from code inspection for Member 4's integration work, without a separate execution claim.
