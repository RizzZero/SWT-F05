\# Stage 2 — Correlated Active Clause Coverage



\## 1. Target Predicate



\- Class: CourseEnrollment

\- Method: calculatePayableAmount(Participant participant)

\- Source lines: 95–97

\- Target marker: TARGET: CACC



The target predicate determines whether a participant receives an additional loyalty discount of ten percentage points.



The predicate is represented as:



P = A AND B AND (C OR D)



\### 1.1 Clause Definitions



| Clause | Source condition | Source line |

|---|---|---:|

| A | participant.getCompletedCourses() > 0 | 95 |

| B | participant.hasPassedPlacementTest() | 96 |

| C | participant.getAge() <= 30 | 97 |

| D | participant instanceof ScholarshipParticipant | 97 |



The predicate evaluates to true when the participant has positive completed-course history, has passed the placement test, and is either at most 30 years old or a scholarship participant.



When the predicate is true, line 98 adds ten percentage points to the discount, subject to the 100% cap.



\## 2. Complete Truth Table



The predicate contains four Boolean clauses. Therefore, the complete logical truth table contains 2^4 = 16 combinations.



T represents true and F represents false.



| Row | A | B | C | D | P |

|---|---|---|---|---|---|

| R01 | F | F | F | F | F |

| R02 | F | F | F | T | F |

| R03 | F | F | T | F | F |

| R04 | F | F | T | T | F |

| R05 | F | T | F | F | F |

| R06 | F | T | F | T | F |

| R07 | F | T | T | F | F |

| R08 | F | T | T | T | F |

| R09 | T | F | F | F | F |

| R10 | T | F | F | T | F |

| R11 | T | F | T | F | F |

| R12 | T | F | T | T | F |

| R13 | T | T | F | F | F |

| R14 | T | T | F | T | T |

| R15 | T | T | T | F | T |

| R16 | T | T | T | T | T |



\### 2.1 Feasibility



All sixteen logical combinations are feasible using ordinary Participant and ScholarshipParticipant objects.



Concrete representative values are:



| Clause | False representative | True representative |

|---|---|---|

| A | Completed courses = 0 | Completed courses = 1 |

| B | Placement passed = false | Placement passed = true |

| C | Age = 31 | Age = 30 |

| D | Participant | ScholarshipParticipant |



Scholarship participants can be either younger or older than the loyalty age threshold. Therefore, clauses C and D are independently controllable.



The direct calculatePayableAmount() method does not perform registration validation, allowing the predicate to be tested independently of registration prerequisites.



\### 2.2 Short-Circuit Evaluation



Java evaluates the predicate using short-circuit semantics.



\- When A is false, B, C, and D are not evaluated.

\- When A is true and B is false, C and D are not evaluated.

\- When A and B are true and C is true, D is not evaluated.

\- D is evaluated when A and B are true and C is false.



The truth table represents the logical values established by the input objects, even when some clauses are not evaluated at runtime.



\## 3. Coverage Criterion Definitions



\### 3.1 Predicate Coverage



Predicate Coverage requires the complete predicate P to evaluate to both true and false.



It does not require each individual clause to independently affect the predicate outcome.



\### 3.2 Clause Coverage



Clause Coverage requires each individual clause to take both true and false values.



This criterion alone does not demonstrate that changing a clause can change the predicate outcome.



\### 3.3 Correlated Active Clause Coverage



For each clause selected as the major clause:



1\. Select values for the minor clauses such that the major clause determines the predicate.

2\. Execute a test where the major clause is true.

3\. Execute a test where the major clause is false.

4\. Ensure that the predicate outcomes differ between the two tests.



CACC permits minor-clause values to differ between the selected tests, provided the major clause determines the predicate in both cases.



For this analysis, pairs with identical minor-clause values will be preferred whenever possible. Such pairs additionally satisfy the more restrictive RACC criterion.



The major-clause determination conditions and selected test pairs will be derived in the next section.



\## 4. Major-Clause Determination Analysis



For each major clause X, the determination condition is obtained by comparing the predicate with X set to true and false.



A clause determines the predicate when these two predicate outcomes differ.



| Major clause | Predicate with major clause true | Predicate with major clause false | Determination condition |

|---|---|---|---|

| A | B AND (C OR D) | False | B AND (C OR D) |

| B | A AND (C OR D) | False | A AND (C OR D) |

| C | A AND B | A AND B AND D | A AND B AND NOT D |

| D | A AND B | A AND B AND C | A AND B AND NOT C |



These conditions identify the minor-clause assignments under which each major clause independently determines the predicate.



\## 5. Selected CACC Test Requirements



\### 5.1 Selected Truth Table Rows



| Test ID | Truth table row | A | B | C | D | P |

|---|---|---|---|---|---|---|

| C01 | R07 | F | T | T | F | F |

| C02 | R11 | T | F | T | F | F |

| C03 | R13 | T | T | F | F | F |

| C04 | R15 | T | T | T | F | T |

| C05 | R14 | T | T | F | T | T |



\### 5.2 Major-Clause Pair Traceability



| Requirement | Major clause | False test | True test | Fixed minor clauses |

|---|---|---|---|---|

| CACC-A | A | C01 | C04 | B=T, C=T, D=F |

| CACC-B | B | C02 | C04 | A=T, C=T, D=F |

| CACC-C | C | C03 | C04 | A=T, B=T, D=F |

| CACC-D | D | C03 | C05 | A=T, B=T, C=F |



For every selected pair:



\- The major clause determines the predicate in both tests.

\- The major clause changes from false to true.

\- The predicate changes from false to true.

\- All minor-clause values remain unchanged.



Therefore, the selected pairs satisfy both CACC and the more restrictive RACC criterion.



\### 5.3 Concrete Test Inputs



The default configuration uses:



\- Base price: 1000

\- Capacity: 2

\- Standard course

\- Participant ID: A

\- Blacklisted: false

\- Scholarship percentage: 0

\- Prerequisite waiver: false



| Test | Participant type | Completed courses | Placement passed | Age | Loyalty eligible | Expected payable amount |

|---|---|---:|---|---:|---|---:|

| C01 | Regular | 0 | True | 30 | False | 950 |

| C02 | Regular | 1 | False | 30 | False | 850 |

| C03 | Regular | 1 | True | 31 | False | 850 |

| C04 | Regular | 1 | True | 30 | True | 750 |

| C05 | Scholarship | 1 | True | 31 | True | 750 |



A scholarship percentage of zero ensures that the scholarship discount does not obscure the effect of loyalty eligibility.



The base price of 1000 ensures that the additional ten percentage points produce an observable difference of 100 monetary units without rounding or saturation.



For CACC-A, changing completed-course history also changes the regular base discount from 5% to 15%. Consequently, the expected payable amounts account for both the base discount and the loyalty discount. The raw price difference alone must not be interpreted as the loyalty contribution.



\### 5.4 Minimality Proof



At least three distinct false-predicate inputs are necessary:



\- To demonstrate A as a determining false major clause, A must be false and B must be true.

\- To demonstrate B as a determining false major clause, B must be false and A must be true.

\- To demonstrate C or D as a determining false major clause, A and B must both be true while C and D are false.



These three false-predicate input categories are mutually exclusive.



At least two distinct true-predicate inputs are also necessary:



\- Demonstrating C as a determining true major clause requires C=true and D=false.

\- Demonstrating D as a determining true major clause requires C=false and D=true.



These two true-predicate input categories are mutually exclusive.



Therefore, any complete CACC test set for this predicate requires at least five distinct logical input combinations.



The proposed set contains exactly five combinations and satisfies all four major-clause requirements.



Consequently, the proposed CACC test set is minimal.



\### 5.5 Theoretical Coverage Summary



| Metric | Value |

|---|---:|

| Total major clauses | 4 |

| Required major-clause pairs | 4 |

| Selected major-clause pairs | 4 |

| Distinct selected test inputs | 5 |

| Theoretical CACC coverage | 100% |

| Theoretical RACC coverage | 100% |



Actual execution results will be documented after implementing the independent white-box tests.



\## 6. Evaluation of the AI Baseline



\### 6.1 Relevant Baseline Tests



The original AI-generated CourseEnrollmentTest class contains two parameterized test methods directly relevant to the loyalty discount predicate:



\- appliesLoyaltyDiscountToRegularParticipantsOnlyWhenEligible

\- appliesScholarshipLoyaltyAtOlderAgesAndCapsDiscount



The first method exercises the direct pricing API with regular participants.



The second method exercises pricing indirectly through registration with scholarship participants.



\### 6.2 Baseline Input Traceability



| Independent test ID | Baseline method | Baseline input | Expected amount |

|---|---|---|---:|

| C01 | appliesLoyaltyDiscountToRegularParticipantsOnlyWhenEligible | Age 30, history 0, placement true | 950 |

| C02 | appliesLoyaltyDiscountToRegularParticipantsOnlyWhenEligible | Age 30, history 1, placement false | 850 |

| C03 | appliesLoyaltyDiscountToRegularParticipantsOnlyWhenEligible | Age 31, history 1, placement true | 850 |

| C04 | appliesLoyaltyDiscountToRegularParticipantsOnlyWhenEligible | Age 30, history 1, placement true | 750 |

| C05 | appliesScholarshipLoyaltyAtOlderAgesAndCapsDiscount | Age 31, history 1, placement true, scholarship 4% | 750 |



The baseline scholarship witness uses a scholarship percentage of 4%, whereas the independently derived witness uses 0%.



Both percentages are below the regular base discount of 15%. Therefore, both witnesses produce the same effective base discount and the same logical predicate values.



\### 6.3 Baseline Major-Clause Pair Coverage



| Requirement | False witness | True witness | Covered |

|---|---|---|---|

| CACC-A | C01 equivalent | C04 equivalent | Yes |

| CACC-B | C02 equivalent | C04 equivalent | Yes |

| CACC-C | C03 equivalent | C04 equivalent | Yes |

| CACC-D | C03 equivalent | C05 equivalent | Yes |



For all four pairs, the major clause determines the predicate and changes its value together with the predicate outcome.



The minor-clause truth values remain fixed within each pair.



Consequently, the baseline satisfies both CACC and RACC for the target predicate.



\### 6.4 Branch Coverage versus CACC



Ordinary predicate coverage requires only true and false predicate outcomes.



For example, the inputs C01 and C04 achieve both predicate outcomes but establish independent determination only for clause A.



The complete CACC criterion additionally requires independent determination of clauses B, C, and D.



Although the original baseline achieves full CACC, this conclusion cannot be established from its aggregate JaCoCo branch coverage percentage alone.



It requires examination of the concrete inputs and their logical relationships.



\### 6.5 Identified Baseline Limitations



No missing CACC major-clause requirement was identified.



However, the original AI-generated analysis does not explicitly provide:



\- A complete sixteen-row truth table.

\- Major-clause determination conditions.

\- Formal CACC pair selection.

\- A minimality proof.

\- Explicit traceability between major clauses and test inputs.

\- A distinction between logical clause values and Java short-circuit evaluation.



Furthermore, the baseline exercises the scholarship witness through registration rather than consistently testing all selected witnesses through the direct pricing API.



This is not a structural coverage failure, but it introduces additional behavior into the test execution.



\### 6.6 Independent Testing Strategy



The independent CACC suite will use five explicitly identified test inputs.



All five tests will directly invoke calculatePayableAmount().



The tests will use a consistent course configuration and a scholarship percentage of zero where applicable.



Each test will verify the exact payable amount and confirm that direct pricing does not modify enrollment state.



This approach provides consistent isolation of the target predicate and explicit traceability to the four major-clause requirements.



\### 6.7 Baseline Coverage Summary



| Metric | Baseline result |

|---|---:|

| Predicate outcomes covered | 2/2 |

| Major clauses independently exercised | 4/4 |

| CACC requirements satisfied | 4/4 |

| CACC coverage | 100% |

| RACC coverage | 100% |

| Missing CACC requirements | 0 |



These results are established through manual inspection of the original baseline test inputs and assertions.



The baseline tests remain unchanged.



\## 7. Independent CACC Test Implementation



\### 7.1 Test File



\- Class: CACCWhiteBoxTest

\- Package: edu.university.enrollment.whitebox

\- Location: src/test/java/edu/university/enrollment/whitebox/CACCWhiteBoxTest.java

\- Framework: JUnit 5

\- Java version: 17



\### 7.2 Test-to-Requirement Traceability



| Test ID | Test method | Major-clause contribution | Result |

|---|---|---|---|

| C01 | C01\_A\_false\_noCompletedCourses | A=false | PASS |

| C02 | C02\_B\_false\_placementNotPassed | B=false | PASS |

| C03 | C03\_CD\_false\_olderRegularParticipant | C=false, D=false | PASS |

| C04 | C04\_ABC\_true\_eligibleRegularParticipant | A=true, B=true, C=true | PASS |

| C05 | C05\_D\_true\_olderScholarshipParticipant | D=true | PASS |



\### 7.3 Test Oracle Design



Each test independently verifies:



\- The expected base discount.

\- The exact payable amount.

\- The additional loyalty discount inferred from the payable amount.

\- The absence of an enrollment record.

\- The absence of audit log entries.

\- The absence of waitlist entries.

\- The unchanged failed-payment counter and lock deadline.



A base price of 1000 and a scholarship percentage of zero prevent rounding and discount saturation from masking the loyalty discount.



The private predicate variable is not accessed directly. Its observable effect is verified through the public pricing method.



\### 7.4 Execution Results



Execution command:



`mvn "-Dtest=CACCWhiteBoxTest" test`



| Metric | Actual result |

|---|---:|

| Tests executed | 5 |

| Failures | 0 |

| Errors | 0 |

| Skipped | 0 |

| Test execution time | 0.090 seconds |

| Total Maven build time | 4.050 seconds |

| Build status | SUCCESS |



All five independently designed CACC tests passed.



\### 7.5 Final Major-Clause Coverage



| Requirement | Selected pair | Result |

|---|---|---|

| CACC-A | C01 and C04 | Satisfied |

| CACC-B | C02 and C04 | Satisfied |

| CACC-C | C03 and C04 | Satisfied |

| CACC-D | C03 and C05 | Satisfied |



All four major-clause requirements are satisfied.



The selected pairs also satisfy RACC because their minor-clause truth values remain fixed.



\## 8. Coverage Subsumption Analysis



\### 8.1 Logical Coverage Criteria



A coverage criterion X subsumes criterion Y when every test set satisfying X also satisfies Y.



For the logical coverage criteria considered in this assignment:



\- RACC subsumes CACC.

\- CACC subsumes GACC.

\- CACC subsumes Predicate Coverage.

\- GACC subsumes Clause Coverage.

\- CACC therefore also subsumes Clause Coverage.



RACC imposes the additional requirement that minor-clause values remain identical within each selected pair.



CACC requires the major clause to determine the predicate in both tests and requires different predicate outcomes.



Predicate Coverage alone does not establish independent clause determination.



\### 8.2 Concrete Counterexample



Consider only tests C01 and C04.



| Test | A | B | C | D | P |

|---|---|---|---|---|---|

| C01 | F | T | T | F | F |

| C04 | T | T | T | F | T |



These two tests satisfy Predicate Coverage because P evaluates to both false and true.



However, they establish independent determination only for clause A.



Clauses B, C, and D remain unchanged.



Therefore, Predicate Coverage does not subsume CACC.



\### 8.3 Structural Coverage Criteria



For the selected CFG:



\- Edge-Pair Coverage subsumes Edge Coverage.

\- Edge Coverage subsumes Node Coverage.



The independent CFG suite satisfies all 28 feasible edge-pair requirements and consequently covers all edges and nodes of the selected graph.



\### 8.4 Relationship Between Structural and Logical Coverage



Edge-Pair Coverage and CACC address different testing objectives.



Edge-Pair Coverage examines consecutive control-flow edges.



CACC examines the independent influence of individual Boolean clauses on a predicate.



No general subsumption relationship between Edge-Pair Coverage and CACC is claimed.



Moreover, the selected CFG and CACC targets belong to different methods in this project. Complete coverage of one target cannot establish complete coverage of the other.



\### 8.5 Comparison with the AI Baseline



| Criterion | AI baseline | Independent white-box suite |

|---|---:|---:|

| Target CFG Edge-Pair Coverage | 100% | 100% |

| Target Predicate Coverage | 100% | 100% |

| Target CACC | 100% | 100% |

| Target RACC | 100% | 100% |

| Formal CFG requirement enumeration | Absent | Present |

| Formal CACC determination analysis | Absent | Present |

| Minimality proofs | Absent | Present |

| Explicit structural and logical traceability | Absent | Present |



The independent white-box suite does not increase the numerical coverage of the two selected targets because the baseline already satisfies the required criteria.



Its contribution is the formal derivation, isolation, verification, and documentation of these requirements.



\## 9. CACC Analysis Conclusion



The target loyalty predicate contains four independently controllable clauses and sixteen feasible logical combinations.



Five distinct test inputs are necessary and sufficient to satisfy all four CACC requirements.



The independently selected inputs also satisfy RACC.



All five independent CACC tests passed without failures, errors, or skipped tests.



The original AI baseline already satisfies CACC and RACC for this predicate. No genuine missing major-clause requirement was identified.



Coverage conclusions are based on manual logical analysis, test-input traceability, and successful execution rather than direct CACC instrumentation.



The production code and original baseline tests remain unchanged.

