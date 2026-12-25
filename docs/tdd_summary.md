# Credit decision replay

The first shared implementation and tests appear together at 6a81d8f. The [stub](tdd/Stub/CreditScoreService.java) was reconstructed from the team description. The replay demonstrates how the tests distinguish implementations. It cannot establish the historical order in which the original files were written.

Run python docs/tdd/replay.py. The [11 cases](tdd_test_plan.md) run unchanged against both classes in temporary builds. [Recorded output](tdd/replay.txt).

1. The permissive stub accepted everything. Five approval cases passed. TDD01, 02, 03, 04, 08 and 11 failed.
2. State rejection precedes range validation, so even a Closed account with score 900 returns false. The lower and upper bounds 300 and 850 are inclusive. Above 500 a score of 600 is required. All eleven cases passed with the implemented class.
3. Named thresholds, early returns and a separate denial message allow reuse across the controller and funded-request validator. RevisionTest exercises transfers, withdrawals and loan eligibility at scores 599 and 600.

The boundary pairs distinguish changing the amount from changing the score. State precedence needs a case with two invalid inputs. Happy paths alone would accept the stub.
