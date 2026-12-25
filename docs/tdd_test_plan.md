# Credit decision cases

The final column records the implemented service result. See [replay](tdd/replay.txt) for the separate stub outcomes. State precedes score validation. The threshold applies only above 500.

| ID | Input | Precondition | Expected result | Actual result |
| --- | --- | --- | --- | --- |
| TDD01 | `creditScore=750, amount=100.00` | `accountStatus=Closed` | `false` — state check first | false (pass) |
| TDD02 | `creditScore=850, amount=100.00` | `accountStatus=Suspended` | `false`, even with the best valid score | false (pass) |
| TDD03 | `creditScore=299, amount=100.00` | `accountStatus=Verified` | `IllegalArgumentException` with message `Invalid credit score. Score must be between 300 and 850.` | Range error (pass) |
| TDD04 | `creditScore=851, amount=100.00` | `accountStatus=Verified` | `IllegalArgumentException` with message `Invalid credit score. Score must be between 300 and 850.` | Range error (pass) |
| TDD05 | `creditScore=300, amount=100.00` | `accountStatus=Verified` | `true` — lower boundary is valid | true (pass) |
| TDD06 | `creditScore=850, amount=100.00` | `accountStatus=Verified` | `true` — upper boundary is valid | true (pass) |
| TDD07 | `creditScore=300, amount=500.00` | `accountStatus=Verified` | `true` — 500 is not high-value | true (pass) |
| TDD08 | `creditScore=599, amount=500.01` | `accountStatus=Verified` | `false`, with denial message `Transaction denied: Credit score below 600 threshold for high-value requests.` | false + reason (pass) |
| TDD09 | `creditScore=600, amount=500.01` | `accountStatus=Verified` | `true` — score >= 600 | true (pass) |
| TDD10 | `creditScore=599, amount=500.00` | `accountStatus=Verified` | `true` — boundary: 500 is not high-value | true (pass) |
| TDD11 | `creditScore=900, amount=100.00` | `accountStatus=Closed` | `false` without exception — state check precedes range check | false (pass) |
