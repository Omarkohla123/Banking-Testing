> Original implementation only. See the [revised comparison](README.md) and [team report](../report/main.pdf) for the submitted behavior.

# White-box test cases

Each row is one executed JUnit method. WB01–WB43 characterize the current source. WB44–WB46 compare the same validator with Section E rules and run separately. A passing characterization describes what happened, even when the comparison fails.

Balances are in dollars. The transaction processor receives balance 1000 throughout. Account tests use a fresh source (ACC-1001) and, where present, a separate target (ACC-2001). All transfer limits are 1000. Balance assertions allow a difference of 0.000001. Results come from passed assertions or failure messages in [Surefire extracts](evidence/junit.csv). For WB45–46 the return value also comes from WB11 and WB14, which have identical inputs. The required exception is `IllegalArgumentException` with message `Invalid credit score. Score must be between 300 and 850.`

## Existing validator

ID | Input | Precondition | Expected Result | Actual Result
---|---|---|---|---
WB01 | Amount 100, score 750 | Closed, balance 1000 | false | false
WB02 | Amount 0, score 700 | Verified, balance 1000 | false | false
WB03 | Amount -1, score 700 | Verified, balance 1000 | false | false
WB04 | Amount 100, score 850 | Suspended, balance 1000 | true | true
WB05 | Amount 100.01, score 850 | Suspended, balance 1000 | false | false
WB06 | Amount 500, score 599 | Verified, balance 1000 | true | true
WB07 | Amount 500.01, score 599 | Verified, balance 1000 | false | false
WB08 | Amount 500, score 600 | Verified, balance 1000 | true | true
WB09 | Amount 500.01, score 600 | Verified, balance 1000 | true | true
WB10 | Amount 75, score 720 | Verified, balance 1000 | true | true
WB11 | Amount 100, score 299 | Verified, balance 1000 | true | true
WB12 | Amount 100, score 300 | Verified, balance 1000 | true | true
WB13 | Amount 100, score 850 | Verified, balance 1000 | true | true
WB14 | Amount 100, score 851 | Verified, balance 1000 | true | true
WB15 | Amount 100, score 599 | Suspended, balance 1000 | true | true

## Deposit

ID | Input | Precondition | Expected Result | Actual Result
---|---|---|---|---
WB16 | 25.25 | Verified, balance 1000 | true, balance 1025.25 | true, balance 1025.25
WB17 | 0 | Verified, balance 1000 | false, balance 1000 | false, balance 1000
WB18 | -0.01 | Verified, balance 1000 | false, balance 1000 | false, balance 1000
WB19 | 50 | Closed, balance 1000 | false, balance 1000 | false, balance 1000

## Withdrawal

ID | Input | Precondition | Expected Result | Actual Result
---|---|---|---|---
WB20 | 25.25 | Verified, balance 1000 | true, balance 974.75 | true, balance 974.75
WB21 | 0 | Verified, balance 1000 | false, balance 1000 | false, balance 1000
WB22 | -0.01 | Verified, balance 1000 | false, balance 1000 | false, balance 1000
WB23 | 1000 | Verified, balance 1000 | true, balance 0 | true, balance 0
WB24 | 1000.01 | Verified, balance 1000 | false, balance 1000 | false, balance 1000
WB25 | 50 | Suspended, balance 1000 | false, balance 1000 | false, balance 1000
WB26 | 50 | Closed, balance 1000 | false, balance 1000 | false, balance 1000

## Transfer

ID | Input | Precondition | Expected Result | Actual Result
---|---|---|---|---
WB27 | 1000 | Verified 1500 → Verified 50 | true, source 500, target 1050 | true, source 500, target 1050
WB28 | 0 | Verified 500 → Verified 50 | false, source 500, target 50 | false, source 500, target 50
WB29 | -1 | Verified 500 → Verified 50 | false, source 500, target 50 | false, source 500, target 50
WB30 | 1000.01 | Verified 1500 → Verified 50 | false, source 1500, target 50 | false, source 1500, target 50
WB31 | 500.01 | Verified 500 → Verified 50 | false, source 500, target 50 | false, source 500, target 50
WB32 | 100 | Closed 500 → Verified 50 | false, source 500, target 50 | false, source 500, target 50
WB33 | 100 | Suspended 500 → Verified 50 | false, source 500, target 50 | false, source 500, target 50
WB34 | 100 | Verified 500 → null | false, source 500 | false, source 500
WB35 | 100 | Verified 500 → Closed 50 | false, source 500, target 50 | false, source 500, target 50

## Additional Account switch branches

ID | Input | Precondition | Expected Result | Actual Result
---|---|---|---|---
WB36 | Verify | Unverified, balance 1000 | Verified | Verified
WB37 | Verify | Closed, balance 1000 | Closed | Closed
WB38 | Violation | Verified, balance 1000 | Suspended | Suspended
WB39 | Violation | Closed, balance 1000 | Closed | Closed
WB40 | AdminAction | Verified, balance 1000 | Closed | Closed
WB41 | Appeal | Suspended, balance 1000 | Verified | Verified
WB42 | Appeal | Closed, balance 1000 | Closed | Closed
WB43 | Unknown | Verified, balance 1000 | Verified | Verified

## Separate Section E comparisons

ID | Input | Precondition | Expected Result | Actual Result
---|---|---|---|---
WB44 | Amount 100, score 850 | Suspended, balance 1000 | false | true
WB45 | Amount 100, score 299 | Verified, balance 1000 | Required exception and message | true, no exception
WB46 | Amount 100, score 851 | Verified, balance 1000 | Required exception and message | true, no exception

## Traceability

The [graphs and paths](WhiteBox_Testing.md) define each sequence. T and F record evaluated conditions in order. S1–S8 refer to the extra switch checks. The reported path follows from the source and input. JaCoCo measures aggregate branches.

Test ID | JUnit method | Production method | CFG path | Branches covered | Pass/Fail
---|---|---|---|---|---
WB01 | `TransactionProcessorTest.closedStopsValidation` | TransactionProcessor.validateTransactionMetrics | P1 | T | Pass
WB02 | `TransactionProcessorTest.zeroIsRejected` | TransactionProcessor.validateTransactionMetrics | P2 | FT | Pass
WB03 | `TransactionProcessorTest.negativeIsRejected` | TransactionProcessor.validateTransactionMetrics | P2 | FT | Pass
WB04 | `TransactionProcessorTest.suspendedAt100PassesCurrentGuard` | TransactionProcessor.validateTransactionMetrics | P4 | FFTFF | Pass
WB05 | `TransactionProcessorTest.suspendedAbove100IsRejected` | TransactionProcessor.validateTransactionMetrics | P3 | FFTT | Pass
WB06 | `TransactionProcessorTest.score599At500IsAccepted` | TransactionProcessor.validateTransactionMetrics | P7 | FFFTF | Pass
WB07 | `TransactionProcessorTest.score599Above500IsRejected` | TransactionProcessor.validateTransactionMetrics | P6 | FFFTT | Pass
WB08 | `TransactionProcessorTest.score600At500IsAccepted` | TransactionProcessor.validateTransactionMetrics | P8 | FFFF | Pass
WB09 | `TransactionProcessorTest.score600Above500IsAccepted` | TransactionProcessor.validateTransactionMetrics | P8 | FFFF | Pass
WB10 | `TransactionProcessorTest.ordinaryTransactionIsAccepted` | TransactionProcessor.validateTransactionMetrics | P8 | FFFF | Pass
WB11 | `TransactionProcessorTest.score299CurrentlyPassesAt100` | TransactionProcessor.validateTransactionMetrics | P7 | FFFTF | Pass
WB12 | `TransactionProcessorTest.lowerEndpointIsAccepted` | TransactionProcessor.validateTransactionMetrics | P7 | FFFTF | Pass
WB13 | `TransactionProcessorTest.upperEndpointIsAccepted` | TransactionProcessor.validateTransactionMetrics | P8 | FFFF | Pass
WB14 | `TransactionProcessorTest.score851CurrentlyPassesAt100` | TransactionProcessor.validateTransactionMetrics | P8 | FFFF | Pass
WB15 | `TransactionProcessorTest.suspendedAt100AlsoReachesLowScoreCheck` | TransactionProcessor.validateTransactionMetrics | P5 | FFTFTF | Pass
WB16 | `AccountWhiteBoxTest.positiveDepositCreditsAccount` | Account.deposit | D3 | FF | Pass
WB17 | `AccountWhiteBoxTest.zeroDepositIsRejected` | Account.deposit | D2 | FT | Pass
WB18 | `AccountWhiteBoxTest.negativeDepositIsRejected` | Account.deposit | D2 | FT | Pass
WB19 | `AccountWhiteBoxTest.closedBlocksDeposit` | Account.deposit | D1 | T | Pass
WB20 | `AccountWhiteBoxTest.withdrawalDebitsAccount` | Account.withdraw | W5 | FFFF | Pass
WB21 | `AccountWhiteBoxTest.zeroWithdrawalIsRejected` | Account.withdraw | W3 | FFT | Pass
WB22 | `AccountWhiteBoxTest.negativeWithdrawalIsRejected` | Account.withdraw | W3 | FFT | Pass
WB23 | `AccountWhiteBoxTest.fullBalanceCanBeWithdrawn` | Account.withdraw | W5 | FFFF | Pass
WB24 | `AccountWhiteBoxTest.oneCentOverBalanceIsRejected` | Account.withdraw | W4 | FFFT | Pass
WB25 | `AccountWhiteBoxTest.suspendedBlocksWithdrawal` | Account.withdraw | W2 | FT | Pass
WB26 | `AccountWhiteBoxTest.closedBlocksWithdrawal` | Account.withdraw | W1 | T | Pass
WB27 | `AccountWhiteBoxTest.transferAtLimitMovesMoney` | Account.transfer | T8 | FFFFFFF | Pass
WB28 | `AccountWhiteBoxTest.zeroTransferIsRejected` | Account.transfer | T3 | FFT | Pass
WB29 | `AccountWhiteBoxTest.negativeTransferIsRejected` | Account.transfer | T3 | FFT | Pass
WB30 | `AccountWhiteBoxTest.transferAboveLimitIsRejectedEvenWithFunds` | Account.transfer | T4 | FFFT | Pass
WB31 | `AccountWhiteBoxTest.transferWithinLimitStillNeedsFunds` | Account.transfer | T5 | FFFFT | Pass
WB32 | `AccountWhiteBoxTest.closedSourceBlocksTransfer` | Account.transfer | T1 | T | Pass
WB33 | `AccountWhiteBoxTest.suspendedSourceBlocksTransfer` | Account.transfer | T2 | FT | Pass
WB34 | `AccountWhiteBoxTest.missingTargetShortCircuitsStatusLookup` | Account.transfer | T6 | FFFFFT | Pass
WB35 | `AccountWhiteBoxTest.closedTargetBlocksTransfer` | Account.transfer | T7 | FFFFFFT | Pass
WB36 | `AccountWhiteBoxTest.verifyGuardAcceptsUnverified` | Account.updateStatus | S1 | Verify T | Pass
WB37 | `AccountWhiteBoxTest.verifyGuardIgnoresClosed` | Account.updateStatus | S2 | Verify F | Pass
WB38 | `AccountWhiteBoxTest.violationGuardAcceptsVerified` | Account.updateStatus | S3 | Violation T | Pass
WB39 | `AccountWhiteBoxTest.violationGuardIgnoresClosed` | Account.updateStatus | S4 | Violation F | Pass
WB40 | `AccountWhiteBoxTest.adminActionClosesAccount` | Account.updateStatus | S5 | AdminAction | Pass
WB41 | `AccountWhiteBoxTest.appealGuardAcceptsSuspended` | Account.updateStatus | S6 | Appeal T | Pass
WB42 | `AccountWhiteBoxTest.appealGuardIgnoresClosed` | Account.updateStatus | S7 | Appeal F | Pass
WB43 | `AccountWhiteBoxTest.unknownTriggerTakesDefault` | Account.updateStatus | S8 | default | Pass
WB44 | `TransactionProcessorSpecCheck.sectionERejectsSuspendedEvenAt100` | TransactionProcessor.validateTransactionMetrics | P4 | FFTFF | Fail
WB45 | `TransactionProcessorSpecCheck.sectionERequiresExceptionBelow300` | TransactionProcessor.validateTransactionMetrics | P7 | FFFTF | Fail
WB46 | `TransactionProcessorSpecCheck.sectionERequiresExceptionAbove850` | TransactionProcessor.validateTransactionMetrics | P8 | FFFF | Fail
