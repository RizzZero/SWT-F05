\# Stage 2 — White-box Testing



\## 1. Control Flow Graph Analysis



\### 1.1 Target Method



\- Class: CourseEnrollment

\- Method: validateParticipant(Participant p)

\- Source lines: 77–89

\- Target marker: TARGET: CFG

\- Handwritten diagram: reports/stage2/CFG.jpg



The CFG explicitly represents Java short-circuit evaluation. Each operand of the compound OR expressions for age and scholarship validation is modeled as a separate decision node.



The analysis is intraprocedural and considers normal execution using ordinary Participant and ScholarshipParticipant objects. Exceptional control flow and the internal implementations of called methods are excluded.



\### 1.2 Node-to-Source Mapping



| Node | Source line | Description |

|---|---:|---|

| 1 | 77 | Method entry |

| 2 | 79 | ID is blank |

| 3 | 80 | Age below 16 |

| 4 | 80 | Age above 100 |

| 5 | 81 | Participant is blacklisted |

| 6 | 82 | Completed courses below zero |

| 7 | 83 | Prerequisite is not satisfied |

| 8 | 84 | Participant is a ScholarshipParticipant |

| 9 | 85 | Scholarship percentage below zero |

| 10 | 85 | Scholarship percentage above 100 |

| 11 | 79 | Return EMPTY\_ID |

| 12 | 80 | Return AGE\_OUT\_OF\_RANGE |

| 13 | 81 | Return BLACKLISTED |

| 14 | 82 | Return INVALID\_HISTORY |

| 15 | 83 | Return PREREQUISITE |

| 16 | 86 | Return INVALID\_SCHOLARSHIP |

| 17 | 88 | Return null |

| 18 | 89 | Common method exit |



\### 1.3 Edge Set



| Source node | Successor nodes |

|---|---|

| 1 | 2 |

| 2 | 11 (T), 3 (F) |

| 3 | 12 (T), 4 (F) |

| 4 | 12 (T), 5 (F) |

| 5 | 13 (T), 6 (F) |

| 6 | 14 (T), 7 (F) |

| 7 | 15 (T), 8 (F) |

| 8 | 9 (T), 17 (F) |

| 9 | 16 (T), 10 (F) |

| 10 | 16 (T), 17 (F) |

| 11 | 18 |

| 12 | 18 |

| 13 | 18 |

| 14 | 18 |

| 15 | 18 |

| 16 | 18 |

| 17 | 18 |

| 18 | None |



\### 1.4 Graph Properties



\- Number of nodes: 18

\- Number of edges: 26

\- Number of decision nodes: 9

\- Number of connected components: 1

\- Cyclomatic complexity: 10



V(G) = E − N + 2 = 26 − 18 + 2 = 10



The graph is acyclic because the target method contains no loops.



\## 2. Edge-Pair Coverage Requirements



\### 2.1 Definition



An edge-pair requirement is a reachable path of length two, consisting of three consecutive nodes.



Each requirement has the form (a, b, c), where both (a, b) and (b, c) are CFG edges.



The graph contains no isolated nodes or edges that cannot be included in a length-two path. Consequently, covering all listed edge pairs also covers every node and edge.



\### 2.2 Complete Edge-Pair Requirement Set



| TR ID | Edge-pair | Feasibility |

|---|---|---|

| TR01 | (1, 2, 11) | Feasible |

| TR02 | (1, 2, 3) | Feasible |

| TR03 | (2, 3, 12) | Feasible |

| TR04 | (2, 3, 4) | Feasible |

| TR05 | (3, 4, 12) | Feasible |

| TR06 | (3, 4, 5) | Feasible |

| TR07 | (4, 5, 13) | Feasible |

| TR08 | (4, 5, 6) | Feasible |

| TR09 | (5, 6, 14) | Feasible |

| TR10 | (5, 6, 7) | Feasible |

| TR11 | (6, 7, 15) | Feasible |

| TR12 | (6, 7, 8) | Feasible |

| TR13 | (7, 8, 9) | Feasible |

| TR14 | (7, 8, 17) | Feasible |

| TR15 | (8, 9, 16) | Feasible |

| TR16 | (8, 9, 10) | Feasible |

| TR17 | (9, 10, 16) | Feasible |

| TR18 | (9, 10, 17) | Feasible |

| TR19 | (2, 11, 18) | Feasible |

| TR20 | (3, 12, 18) | Feasible |

| TR21 | (4, 12, 18) | Feasible |

| TR22 | (5, 13, 18) | Feasible |

| TR23 | (6, 14, 18) | Feasible |

| TR24 | (7, 15, 18) | Feasible |

| TR25 | (9, 16, 18) | Feasible |

| TR26 | (10, 16, 18) | Feasible |

| TR27 | (8, 17, 18) | Feasible |

| TR28 | (10, 17, 18) | Feasible |



\### 2.3 Feasibility Analysis



All 28 syntactically valid edge-pair requirements are feasible under the defined execution model.



The compound age condition does not introduce an infeasible edge pair because its second operand is evaluated only when age is at least 16. Both outcomes of the second operand remain possible.



Similarly, the upper scholarship bound is evaluated only when the scholarship percentage is nonnegative. Both outcomes remain possible because ScholarshipParticipant permits construction with percentages above 100.



The scholarship-specific validation is reachable only for ScholarshipParticipant objects. The regular-participant branch bypasses both scholarship percentage decisions.



Sequences such as (3, 12, 4), (8, 17, 9), and (9, 16, 10) are impossible because return statements terminate the method. These are not infeasible edge-pair requirements: they are not valid CFG paths in the first place.



No syntactically valid edge-pair requirement needs to be excluded.



\### 2.4 Requirement Summary



| Metric | Count |

|---|---:|

| Total edge-pair requirements | 28 |

| Feasible requirements | 28 |

| Infeasible requirements | 0 |

| Target edge-pair coverage | 100% |



Actual coverage will be established through complete execution paths, concrete input witnesses, and independent white-box tests in the subsequent sections.



\## 3. Minimum Complete Test Paths



\### 3.1 Complete Execution Paths



Each complete path starts at node 1 (Entry) and terminates at node 18 (Exit).



| Path ID | Complete node sequence | Outcome |

|---|---|---|

| P01 | 1-2-11-18 | EMPTY\_ID |

| P02 | 1-2-3-12-18 | AGE\_OUT\_OF\_RANGE |

| P03 | 1-2-3-4-12-18 | AGE\_OUT\_OF\_RANGE |

| P04 | 1-2-3-4-5-13-18 | BLACKLISTED |

| P05 | 1-2-3-4-5-6-14-18 | INVALID\_HISTORY |

| P06 | 1-2-3-4-5-6-7-15-18 | PREREQUISITE |

| P07 | 1-2-3-4-5-6-7-8-17-18 | Valid regular participant |

| P08 | 1-2-3-4-5-6-7-8-9-16-18 | INVALID\_SCHOLARSHIP |

| P09 | 1-2-3-4-5-6-7-8-9-10-16-18 | INVALID\_SCHOLARSHIP |

| P10 | 1-2-3-4-5-6-7-8-9-10-17-18 | Valid scholarship participant |



\### 3.2 Concrete Input Witnesses



The default configuration is:



\- Course capacity: 2

\- Base price: 1000

\- Advanced course: true

\- Participant ID: A

\- Age: 25

\- Completed courses: 0

\- Blacklisted: false

\- Placement test passed: true

\- Scholarship percentage: 40, when applicable

\- Prerequisite waiver: false

\- Registration time: 100



Each test uses a newly initialized CourseEnrollment instance to avoid interference from previous registrations.



Only the deviations from the default configuration are listed below.



| Path | Participant type | Input deviation | Expected registration result | Validation reason |

|---|---|---|---|---|

| P01 | Regular | ID = "" | REJECTED | EMPTY\_ID |

| P02 | Regular | Age = 15 | REJECTED | AGE\_OUT\_OF\_RANGE |

| P03 | Regular | Age = 101 | REJECTED | AGE\_OUT\_OF\_RANGE |

| P04 | Regular | Blacklisted = true | REJECTED | BLACKLISTED |

| P05 | Regular | Completed courses = -1 | REJECTED | INVALID\_HISTORY |

| P06 | Regular | Placement passed = false | REJECTED | PREREQUISITE |

| P07 | Regular | None | PAYMENT\_REQUIRED | None |

| P08 | Scholarship | Scholarship = -1 | REJECTED | INVALID\_SCHOLARSHIP |

| P09 | Scholarship | Scholarship = 101 | REJECTED | INVALID\_SCHOLARSHIP |

| P10 | Scholarship | Scholarship = 40 | PAYMENT\_REQUIRED | None |



All ten paths are feasible through the public register() method.



The private validateParticipant() method is exercised indirectly without reflection or modification of production code.



\### 3.3 Path-to-Requirement Traceability



| Path | Covered edge-pair requirements |

|---|---|

| P01 | TR01, TR19 |

| P02 | TR02, TR03, TR20 |

| P03 | TR02, TR04, TR05, TR21 |

| P04 | TR02, TR04, TR06, TR07, TR22 |

| P05 | TR02, TR04, TR06, TR08, TR09, TR23 |

| P06 | TR02, TR04, TR06, TR08, TR10, TR11, TR24 |

| P07 | TR02, TR04, TR06, TR08, TR10, TR12, TR14, TR27 |

| P08 | TR02, TR04, TR06, TR08, TR10, TR12, TR13, TR15, TR25 |

| P09 | TR02, TR04, TR06, TR08, TR10, TR12, TR13, TR16, TR17, TR26 |

| P10 | TR02, TR04, TR06, TR08, TR10, TR12, TR13, TR16, TR18, TR28 |



The union of these requirement sets contains every requirement from TR01 through TR28.



\### 3.4 Proof of Minimality



The following ten requirements each identify a distinct terminating execution path:



| Required edge-pair | Necessary path |

|---|---|

| TR19 | P01 |

| TR20 | P02 |

| TR21 | P03 |

| TR22 | P04 |

| TR23 | P05 |

| TR24 | P06 |

| TR27 | P07 |

| TR25 | P08 |

| TR26 | P09 |

| TR28 | P10 |



Each of these requirements ends at the common exit node 18.



A single invocation of validateParticipant() can execute only one terminating edge-pair because the method terminates immediately after returning a value.



Therefore, at least ten complete method execution paths are necessary to cover these ten distinct terminating requirements.



The proposed set contains exactly ten complete paths and collectively covers all 28 feasible requirements.



Consequently, the set is both sufficient and minimal.



The minimum number of complete target-method executions is 10. This does not necessarily mean ten separate Java test methods are required, since parameterized tests or multiple invocations within one test method could exercise multiple paths.



\### 3.5 Theoretical Coverage



| Metric | Value |

|---|---:|

| Total edge-pair requirements | 28 |

| Feasible edge-pair requirements | 28 |

| Requirements covered by proposed paths | 28 |

| Minimum complete execution paths | 10 |

| Theoretical Edge-Pair Coverage | 100% |



This is a theoretical structural coverage result. Actual execution and assertion results will be documented after implementing and running the independent CFG tests.



\## 4. Evaluation of the AI Baseline



\### 4.1 Baseline Path Traceability



The original AI-generated CourseEnrollmentTest class was examined to determine whether its registration tests satisfy the independently derived CFG requirements.



| Path | Baseline test method | Concrete witness | Covered |

|---|---|---|---|

| P01 | rejectsEmptyAndWhitespaceOnlyIds | Empty ID | Yes |

| P02 | enforcesInclusiveAgeLimits | Age 15 | Yes |

| P03 | enforcesInclusiveAgeLimits | Age 101 | Yes |

| P04 | rejectsBlacklistedParticipantsEvenWhenCourseIsFull | Blacklisted participant | Yes |

| P05 | validatesHistoryAndStoresPriceForValidHistory | History -1 | Yes |

| P06 | enforcesAdvancedPrerequisiteWithPlacementOrScholarshipWaiver | Regular participant without placement | Yes |

| P07 | enforcesInclusiveAgeLimits | Age 16, valid regular participant | Yes |

| P08 | enforcesInclusiveScholarshipLimits | Scholarship -1 | Yes |

| P09 | enforcesInclusiveScholarshipLimits | Scholarship 101 | Yes |

| P10 | enforcesInclusiveScholarshipLimits | Scholarship 100 | Yes |



All referenced methods belong to edu.university.enrollment.baseline\_ai.CourseEnrollmentTest.



\### 4.2 Baseline Structural Coverage



| Metric | Baseline result |

|---|---:|

| Complete CFG paths covered | 10/10 |

| Feasible edge-pair requirements covered | 28/28 |

| Edge-Pair Coverage | 100% |

| Missing feasible edge-pair requirements | 0 |



The coverage result is established through manual inspection of the baseline test inputs and their corresponding execution paths.



It is not a direct measurement produced by JaCoCo, since JaCoCo does not independently report Edge-Pair Coverage.



\### 4.3 Identified Limitations



Although the baseline achieves complete Edge-Pair Coverage for the selected method, the original AI-generated analysis does not explicitly provide:



\- A numbered, short-circuit-aware control flow graph.

\- A complete enumeration of edge-pair requirements.

\- A formal feasibility analysis.

\- A proof of the minimum number of complete execution paths.

\- Explicit traceability between test methods and structural requirements.



These are analytical and traceability limitations rather than missing executable CFG paths.



No genuine uncovered feasible edge pair was identified in the original baseline for validateParticipant().



\### 4.4 Independent White-box Testing Strategy



Despite the complete baseline Edge-Pair Coverage, an independent structural test suite will be implemented to satisfy the assignment requirements.



The independent suite will:



\- Exercise exactly the ten minimal complete paths.

\- Identify each test using its corresponding path ID.

\- Use isolated enrollment fixtures.

\- Assert the exact registration result.

\- Assert the resulting enrollment status.

\- Assert the exact validation reason through the audit log.

\- Verify the stored payable amount.

\- Verify that no unexpected waitlist entry is created.



The independent suite is intended to provide explicit, reproducible evidence of structural coverage and independently derived assertions.



It is not expected to increase Edge-Pair Coverage beyond the baseline's existing 100%.



\### 4.5 Conclusion



The original AI baseline demonstrates strong structural coverage of the selected validation method.



However, high structural coverage alone does not establish that the complete system is free of defects or that every relevant behavioral requirement has been tested.



The independent analysis provides a formal justification of coverage completeness, feasibility, and minimality that was absent from the initial AI-generated analysis.



The original baseline tests remain unchanged.



\## 5. Independent CFG Test Implementation



\### 5.1 Test File



\- Class: CFGWhiteBoxTest

\- Package: edu.university.enrollment.whitebox

\- Location: src/test/java/edu/university/enrollment/whitebox/CFGWhiteBoxTest.java

\- Framework: JUnit 5

\- Java version: 17



Each test method corresponds to one independently derived complete execution path.



\### 5.2 Test-to-Path Traceability



| Path | Independent test method | Result |

|---|---|---|

| P01 | P01\_blankId | PASS |

| P02 | P02\_ageBelowMinimum | PASS |

| P03 | P03\_ageAboveMaximum | PASS |

| P04 | P04\_blacklistedParticipant | PASS |

| P05 | P05\_negativeCompletedCourses | PASS |

| P06 | P06\_failedPrerequisite | PASS |

| P07 | P07\_validRegularParticipant | PASS |

| P08 | P08\_negativeScholarship | PASS |

| P09 | P09\_scholarshipAboveMaximum | PASS |

| P10 | P10\_validScholarshipParticipant | PASS |



\### 5.3 Test Oracle Design



Each independent CFG test verifies:



\- The exact registration result.

\- The resulting participant status.

\- The stored payable amount.

\- The exact audit log entry, including the validation reason for rejected participants.

\- The absence of unexpected waitlist entries.

\- The initial failed-payment counter.

\- The initial lock deadline.



These assertions verify observable consequences of the selected structural paths instead of relying exclusively on branch execution.



\### 5.4 Execution Results



Execution command:



`mvn "-Dtest=CFGWhiteBoxTest" test`



| Metric | Actual result |

|---|---:|

| Tests executed | 10 |

| Failures | 0 |

| Errors | 0 |

| Skipped | 0 |

| Test execution time | 0.112 seconds |

| Total Maven build time | 4.979 seconds |

| Build status | SUCCESS |



All ten independently designed structural tests passed.



\### 5.5 Final Edge-Pair Coverage



| Metric | AI baseline | Independent CFG suite |

|---|---:|---:|

| Complete paths covered | 10/10 | 10/10 |

| Feasible edge pairs covered | 28/28 | 28/28 |

| Edge-Pair Coverage | 100% | 100% |

| Uncovered feasible requirements | 0 | 0 |

| Explicit structural traceability | No | Yes |

| Formal minimality proof | No | Yes |



The independent suite satisfies all feasible Edge-Pair requirements using the minimum number of complete target-method executions.



Coverage is established by manual analysis of the concrete test inputs, deterministic control flow, and successful execution results. JaCoCo does not directly measure Edge-Pair Coverage.



\## 6. CFG Analysis Conclusion



The selected validation method contains 18 nodes, 26 edges, nine decision nodes, and a cyclomatic complexity of ten.



All 28 syntactically valid edge-pair requirements are feasible under the defined execution model.



Ten complete execution paths are necessary and sufficient to satisfy all requirements. The independent CFG test suite implements these ten paths and passes every test.



The original AI baseline already satisfies the selected structural coverage criterion. Therefore, the independent suite does not increase numerical Edge-Pair Coverage.



Its primary contributions are formal structural modeling, complete requirement enumeration, feasibility analysis, minimality proof, and explicit test-to-path traceability.



The original production code and AI baseline tests remain unchanged.

