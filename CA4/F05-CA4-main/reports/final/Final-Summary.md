\# Final Testing and Coverage Summary



\## 1. Final Build Verification



Command: `mvn clean verify`



| Metric | Result |

|---|---:|

| Production source files | 3 |

| Test classes | 10 |

| Test invocations | 234 |

| Failures | 0 |

| Errors | 0 |

| Skipped | 0 |

| Build time | 6.160 seconds |

| Build status | SUCCESS |



\## 2. Test Suite Composition



| Category | Test class | Test invocations |

|---|---|---:|

| Baseline | CourseEnrollmentTest | 61 |

| Baseline | ParticipantTest | 11 |

| Baseline | ScholarshipParticipantTest | 20 |

| Black-box | RegistrationBlackBoxTest | 46 |

| Black-box | PricingBlackBoxTest | 35 |

| Black-box | PaymentBlackBoxTest | 24 |

| Black-box | FSMBlackBoxTest | 20 |

| White-box | CFGWhiteBoxTest | 10 |

| White-box | CACCWhiteBoxTest | 5 |

| Mutation | WaitlistMutationTest | 2 |

| Total | 10 classes | 234 |



The original AI-generated baseline contains 92 test invocations.



The independent additions contain 142 test invocations.



\## 3. Final JaCoCo Coverage



JaCoCo version: 0.8.12



| Metric | Covered | Missed | Total | Coverage |

|---|---:|---:|---:|---:|

| Instructions | 743 | 0 | 743 | 100% |

| Branches | 102 | 0 | 102 | 100% |

| Lines | 133 | 0 | 133 | 100% |

| Complexity | 85 | 0 | 85 | 100% |

| Methods | 34 | 0 | 34 | 100% |

| Classes | 8 | 0 | 8 | 100% |



\## 4. Baseline versus Final Coverage



| Metric | Baseline | Final | Improvement |

|---|---:|---:|---:|

| Instruction coverage | 99.87% | 100% | 0.13 pp |

| Branch coverage | 98.04% | 100% | 1.96 pp |

| Line coverage | 99.25% | 100% | 0.75 pp |

| Method coverage | 100% | 100% | 0 pp |

| Class coverage | 100% | 100% | 0 pp |

| Mutation coverage | 98.26% | 99.42% | 1.16 pp |

| Test strength | 98.26% | 99.42% | 1.16 pp |



pp = percentage points.



\## 5. Final Mutation Testing Results



PIT version: 1.20.4



Official mutation configuration: STRONGER



| Metric | Baseline | Final |

|---|---:|---:|

| Generated mutants | 172 | 172 |

| Killed mutants | 169 | 171 |

| Surviving mutants | 3 | 1 |

| Uncovered mutants | 0 | 0 |

| Mutation coverage | 98.26% | 99.42% |

| Test strength | 98.26% | 99.42% |



The remaining official surviving mutant is M1, whose equivalence is mathematically justified in Mutation-Analysis.md.



A separate supplementary ALL experiment identified a second equivalent mutant, E2. This experiment is not included in the official baseline-to-final comparison.



\## 6. Formal Coverage Achievements



| Criterion | Achievement |

|---|---|

| Equivalence partitioning | 73 identified partitions addressed |

| Boundary value analysis | 23 boundary groups addressed |

| Practical FSM transition coverage | 28/28 |

| Critical FSM transition scenarios | 4 |

| CFG edge-pair coverage | 28/28 |

| Minimum CFG test paths | 10 |

| CACC requirements | 4/4 |

| Minimum CACC test inputs | 5 |

| Equivalent-mutant proofs | 2 across both configurations |



These formal coverage results are based on manual traceability and documented feasibility assumptions.



\## 7. Report Locations



\- Baseline JaCoCo: reports/baseline/jacoco/index.html

\- Baseline PIT: reports/baseline/pit/index.html

\- Final JaCoCo: reports/final/jacoco/index.html

\- Final PIT: reports/final/pit/index.html

\- Supplementary PIT: reports/stage3/pit-supplementary/index.html

\- EP/BVA analysis: reports/stage1/EP-BVA-Analysis.md

\- FSM analysis: reports/stage1/FSM-Analysis.md

\- Hand-drawn FSM: reports/stage1/FSM.jpg

\- CFG analysis: reports/stage2/CFG-Analysis.md

\- Hand-drawn CFG: reports/stage2/CFG.jpg

\- CACC analysis: reports/stage2/CACC-Analysis.md

\- Mutation analysis: reports/stage3/Mutation-Analysis.md



\## 8. Final Conclusion



The final test suite achieves 100% JaCoCo structural coverage and 99.42% official mutation coverage.



All 234 test invocations pass without failures, errors or skipped tests.



The original production implementation and AI-generated baseline tests remain unchanged.



The remaining official mutant is mathematically equivalent under the documented functional semantics.



The assignment's requested four baseline survivors and two official final equivalent survivors were not available in the observed STRONGER mutant population. This limitation is explicitly documented, with supplementary experimental evidence provided separately.



Complete structural coverage does not guarantee complete fault detection. Residual risks and supplementary surviving mutants are documented in the mutation analysis.

