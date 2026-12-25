# White-box comparison

Run python docs/member2/replay.py from the root. The script copies the selected source tree into a new temporary directory for each version and runs the same two test groups separately. The original subset comes from 5f76f11. The two production classes match 612ee62. Only files used by this experiment are frozen. The revised run uses the submission tree. The two groups consist of 19 black-box plus 43 characterization tests, followed by two account specification tests plus WB44–46.

| Group | Original | Revised |
|---|---|---|
| Coverage suite | [62 passed](comparison/original/coverage.csv) | [62 passed](comparison/revised/coverage.csv) |
| Specification suite | [5 failed](comparison/original/spec.csv) | [5 passed](comparison/revised/spec.csv) |
| JaCoCo for 62 tests | [Account 37/37 and validator 12/12](comparison/original/jacoco.csv) | [Account 51/83 and validator 5/8](comparison/revised/jacoco.csv) |

BB07, WB04, WB11, WB14 and WB15 retain their inputs and change their expectations to reflect the specification. The five independent specification tests preserve their requirements. The wider [final run](../results/coverage.txt) covers all revised branches. See section 3 of the [report](../report/main.pdf) for original and revised control flow, paths, complexities and witness cases. The diagrams directory describes the original, and post contains the revised Graphviz sources. The rendered files are in ../report/figures. Original coverage exports and working notes relate only to the original revision.
