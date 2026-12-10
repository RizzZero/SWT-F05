\# Stage 3 — Mutation Testing and RIPR Analysis



\## 1. Intermediate Mutation Testing Results



The complete baseline, black-box and white-box suites were executed successfully before intermediate mutation testing.



| Metric | Baseline | Intermediate |

|---|---:|---:|

| JUnit test invocations | 92 | 232 |

| Test classes | 3 | 9 |

| Generated mutants | 172 | 172 |

| Killed mutants | 169 | 169 |

| Surviving mutants | 3 | 3 |

| Uncovered mutants | 0 | 0 |

| Mutation coverage | 98.26% | 98.26% |

| Test strength | 98.26% | 98.26% |

| PIT covered lines | 123/124 | 123/124 |

| PIT test executions | 476 | 875 |



The addition of 140 independent test invocations did not increase the mutation score.



The intermediate PIT report was preserved in reports/stage3/pit-intermediate.



The intermediate JaCoCo report was preserved in reports/stage3/jacoco-intermediate.



\## 2. Surviving Mutant Identification



| ID | Method | Line | Index | Block | Baseline status | Intermediate status |

|---|---|---:|---:|---:|---|---|

| M1 | calculatePayableAmount | 99 | 58 | 15 | SURVIVED | SURVIVED |

| M2 | promoteNextWaitlisted | 147 | 26 | 4 | SURVIVED | SURVIVED |

| M3 | promoteNextWaitlisted | 147 | 30 | 5 | SURVIVED | SURVIVED |



The mutant identities were confirmed using the nested indexes and blocks elements of the PIT XML reports.



The assignment requests four baseline surviving mutants. However, the actual baseline generated only three surviving mutants.



All three genuine survivors will be analyzed. No additional survivor will be fabricated, and the original baseline will not be weakened.



\## 3. RIPR Analysis



RIPR consists of four necessary conditions for revealing a fault:



\- Reachability: the mutated instruction is executed.

\- Infection: execution creates a different program state.

\- Propagation: the infected state affects an observable result.

\- Revealability: a test oracle detects the observable difference.



\### 3.1 Mutant M1 — Redundant Scholarship Discount Adjustment



\#### Identification



\- Class: CourseEnrollment

\- Method: calculatePayableAmount

\- Source line: 99

\- Bytecode instruction index: 58

\- Block: 15

\- Mutator: RemoveConditionalMutator\_EQUAL\_ELSE

\- Description: removed conditional - replaced equality check with false

\- Baseline tests run against mutant: 45

\- Intermediate tests run against mutant: 151

\- Status: SURVIVED



\#### Mutation Interpretation



The expected source-level effect is to skip the final scholarship-specific discount adjustment at lines 99–101.



This interpretation is consistent with the observed survival and the source logic. The exact bytecode transformation should be distinguished from the source-level representation.



\#### Object-Oriented Context



ScholarshipParticipant overrides getMaximumDiscountPercent().



The overridden method returns the maximum of the regular base discount and the scholarship percentage.



Dynamic dispatch therefore incorporates the scholarship percentage before the final scholarship-specific adjustment is reached.



ScholarshipParticipant is final, and its scholarship percentage is stored in a final field.



\#### Mathematical Equivalence Proof



Let:



\- R be the regular base discount, either 5 or 15.

\- S be the scholarship percentage.

\- L be the loyalty addition, either 0 or 10.



The initial discount is:



D0 = min(100, max(R, S))



After loyalty adjustment:



D1 = min(100, D0 + L)



The original final scholarship adjustment is:



D2 = min(100, max(D1, S))



Consider two cases.



Case 1: S is at most 100.



Since R is either 5 or 15, D0 is at least S.



Since L is nonnegative, D1 is also at least S and at most 100.



Therefore:



D2 = min(100, D1) = D1



Case 2: S is greater than 100.



The initial cap gives D0 = 100.



The loyalty adjustment preserves D1 = 100.



Therefore:



D2 = min(100, max(100, S)) = 100 = D1



Both cases establish that D2 equals D1 for every integer scholarship percentage, including values outside the valid registration range.



The addition D0 + L cannot overflow because D0 is between 5 and 100 and L is either 0 or 10.



The original and mutated programs therefore use identical discount values in the final payable-amount calculation.



Even if the subsequent long multiplication overflows, both programs perform identical arithmetic on identical operands.



For non-scholarship participants, the original scholarship-specific block is already skipped.



\#### RIPR Evaluation



| Condition | Result | Explanation |

|---|---|---|

| Reachability | Satisfied | Pricing tests execute the target conditional. |

| Infection | No persistent data infection | The control-flow decision changes for scholarship participants, but the discount value after the conditional remains identical. |

| Propagation | Not satisfied | No difference in discount or payable amount reaches the public API. |

| Revealability | Not satisfied | No behavioral assertion can distinguish identical observable results. |



\#### Classification



M1 is an equivalent mutant under the source-level interpretation that the final scholarship-specific adjustment is skipped.



Its survival is caused by redundant discount logic and the overridden scholarship discount method, rather than a weak test oracle.



Additional ordinary behavioral tests cannot kill this equivalent mutation.



The mutant should remain in the reported raw PIT statistics.



\### 3.2 Mutant M2 — Removal of the Waitlist Null Check



\#### Identification



\- Class: CourseEnrollment

\- Method: promoteNextWaitlisted

\- Source line: 147

\- Bytecode instruction index: 26

\- Block: 4

\- Mutator: RemoveConditionalMutator\_EQUAL\_IF

\- Description: removed conditional - replaced equality check with true

\- Baseline tests run against mutant: 1

\- Intermediate tests run against mutant: 5

\- Status: SURVIVED



\#### Mutation Interpretation



The expected source-level effect is the removal of the first clause of the following condition:



`next != null \&\& next.status == Status.WAITLISTED`



The resulting condition is:



`next.status == Status.WAITLISTED`



The original program safely skips a missing enrollment record. The mutated program attempts to access its status and may throw a NullPointerException.



\#### Required Infection Condition



The mutation can produce a behavioral difference when a waitlist ID has no corresponding enrollment record.



This requires:



`records.get(nextId) == null`



\#### State Invariant



Under sequential public API operations with stable participant IDs, the following invariant holds:



For every ID in the waitlist, a corresponding enrollment record exists in the records map.



\#### Invariant Preservation Proof



1\. Initialization:



&#x20;  Both the records map and waitlist are initially empty. Therefore, the invariant holds.



2\. Registration:



&#x20;  A waitlisted participant's enrollment record is inserted into the records map before the participant ID is appended to the waitlist.



&#x20;  With a stable participant ID, the newly inserted waitlist entry always has a corresponding record.



3\. Payment:



&#x20;  Payment processing changes enrollment status, failed-payment counters and lock deadlines. It does not remove enrollment records.



4\. Cancellation:



&#x20;  Cancellation changes the enrollment status and removes the corresponding ID from the waitlist. It does not delete the enrollment record.



5\. Promotion:



&#x20;  Promotion removes an ID from the waitlist. It does not delete enrollment records.



6\. Queries:



&#x20;  Public query methods do not delete records or directly modify the internal waitlist.



Therefore, the invariant is preserved by ordinary sequential operations involving participants with stable IDs.



\#### RIPR Evaluation



| Condition | Result | Explanation |

|---|---|---|

| Reachability | Satisfied | Refund and promotion tests execute the target condition. |

| Infection | Not satisfied under the stable-ID invariant | Every queued ID has a corresponding record. |

| Propagation | Blocked under the invariant | No null dereference occurs. |

| Revealability | Not satisfied under the invariant | Original and mutated executions produce identical observable results. |



\#### Object-Oriented Limitation



Participant is not declared final, and getId() is an overridable public method.



The register() method invokes getId() separately when inserting the enrollment record and when appending the waitlist entry.



A custom Participant subclass could return different IDs during these calls.



Such a subclass could create a waitlist entry without a corresponding enrollment record, violating the invariant without modifying the production source code.



In this exceptional scenario:



\- The original implementation skips the missing record.

\- The mutated implementation may throw a NullPointerException.

\- An assertion checking successful cancellation and refund processing could reveal the difference.



\#### Preliminary Classification



M2 is conditionally equivalent under the stable-ID, sequential execution model used in the black-box and white-box analyses.



It must not be classified as unconditionally equivalent across all possible Java subclasses.



A targeted mutation test using an overridden getId() method will be investigated to determine whether the actual PIT mutant can be killed.



The production source code and original AI baseline tests remain unchanged.



\### 3.3 Mutant M3 — Removal of the Waitlist Status Check



\#### Identification



\- Class: CourseEnrollment

\- Method: promoteNextWaitlisted

\- Source line: 147

\- Bytecode instruction index: 30

\- Block: 5

\- Mutator: RemoveConditionalMutator\_EQUAL\_IF

\- Description: removed conditional - replaced equality check with true

\- Baseline tests run against mutant: 1

\- Intermediate tests run against mutant: 5

\- Status: SURVIVED



\#### Mutation Interpretation



The expected source-level effect is the removal of the second clause of the original condition:



`next != null \&\& next.status == Status.WAITLISTED`



The resulting condition is:



`next != null`



The mutated implementation may promote any existing record regardless of its current enrollment status.



\#### Required Infection Condition



The mutation produces a behavioral difference when both of the following conditions hold:



\- The retrieved enrollment record exists.

\- Its status is not WAITLISTED.



The original program skips such a record, whereas the mutated program changes its status to PENDING\_PAYMENT and generates a promotion audit event.



\#### State Invariant



Under ordinary sequential public API operations with stable participant IDs, every ID contained in the waitlist corresponds to an existing enrollment record whose status is WAITLISTED.



\#### Invariant Preservation Proof



1\. Initialization:



&#x20;  The waitlist is empty, so the invariant holds.



2\. Registration:



&#x20;  A participant is appended to the waitlist only after a corresponding record with status WAITLISTED has been created.



3\. Duplicate registration:



&#x20;  Duplicate registration returns ALREADY\_PROCESSED without changing the existing record or waitlist.



4\. Payment:



&#x20;  WAITLISTED participants cannot make payments. Payment attempts therefore cannot change their status.



5\. Cancellation:



&#x20;  Cancelling a waitlisted participant changes its status to CANCELLED and removes its ID from the waitlist.



&#x20;  The invariant is restored before the sequential public operation returns.



6\. Promotion:



&#x20;  The participant ID is removed from the waitlist before its status changes to PENDING\_PAYMENT.



7\. Queries:



&#x20;  Public query methods do not directly modify enrollment status or the internal waitlist.



Therefore, the invariant is preserved under the ordinary sequential execution model.



\#### Object-Oriented Counterexample



Participant is extensible, and its getId() method is overridable.



The registration method calls getId() multiple times instead of capturing the participant ID once.



A custom subclass can return one ID when its WAITLISTED record is inserted and a different ID when the waitlist entry is appended.



If the second ID identifies an existing REJECTED participant, the queue will contain an ID whose corresponding record is not WAITLISTED.



When an enrolled participant subsequently cancels:



\- The original implementation skips the rejected record.

\- M3 may incorrectly change the rejected record to PENDING\_PAYMENT.

\- M3 may generate an incorrect PROMOTED audit event.



This counterexample requires neither reflection nor modification of production code.



\#### RIPR Evaluation



| Condition | Ordinary stable-ID execution | Exceptional subclass execution |

|---|---|---|

| Reachability | Satisfied | Satisfied |

| Infection | Blocked by invariant | Different promotion decision |

| Propagation | Not satisfied | Incorrect enrollment status and audit event |

| Revealability | Not satisfied | Status and audit assertions can detect the difference |



\#### Preliminary Classification



M3 is conditionally equivalent under the stable-ID, sequential execution model.



However, it is potentially killable through a custom Participant subclass that violates the stable-ID assumption.



A targeted mutation test will be implemented to verify this counterexample against the actual PIT mutant.



\## 4. Preliminary Survivor Classification



| Mutant | Main mechanism | Classification |

|---|---|---|

| M1 | Redundant scholarship adjustment due to method overriding | Equivalent, subject to mutation interpretation |

| M2 | Missing-record defensive check | Conditionally equivalent; potentially killable |

| M3 | Invalid-status defensive check | Conditionally equivalent; potentially killable |



The original AI baseline did not explore custom Participant subclasses with inconsistent overridden identifiers.



This represents a potential object-oriented testing gap that is not captured by the previously selected ordinary input partitions.



The next phase will experimentally investigate M2 and M3 using targeted mutation tests.



No production source code or original baseline tests will be modified.



## 5. Targeted Mutation Test Implementation

Two independent mutation tests were implemented in:

`src/test/java/edu/university/enrollment/mutation/WaitlistMutationTest.java`

The tests use a custom Participant subclass named InconsistentIdParticipant, which overrides getId().

The subclass deliberately returns an alternative identifier during waitlist insertion, creating exceptional internal states through the public API without reflection or production code modification.

### 5.1 M2 Targeted Test

Test method:

`M2_missingRecordMustBeSkipped`

Test scenario:

1. Create a course with capacity one.
2. Register and enroll participant A.
3. Register a custom participant whose record ID is B but whose waitlist ID is MISSING.
4. Register a normal waitlisted participant C.
5. Verify that MISSING has no corresponding enrollment record.
6. Cancel participant A.
7. Assert successful refund, correct promotion of C, an empty waitlist and appropriate audit events.

The original program passes this test because it safely skips the missing record.

PIT confirms that this test kills M2.

The mutation removes the defensive null check, allowing a null record to be dereferenced.

### 5.2 M3 Targeted Test

Test method:

`M3_rejectedRecordMustNotBePromoted`

Test scenario:

1. Create a course with capacity one.
2. Register and enroll participant A.
3. Register an invalid participant R, whose status becomes REJECTED.
4. Register a custom participant whose record ID is B but whose waitlist ID is R.
5. Register a normal waitlisted participant C.
6. Cancel participant A.
7. Assert that R remains REJECTED, C becomes PENDING_PAYMENT and no incorrect promotion audit event is generated.

The original program passes because it skips records whose status is not WAITLISTED.

PIT confirms that this test kills M3.

### 5.3 Test Execution Results

Command:

`mvn "-Dtest=WaitlistMutationTest" test`

| Metric | Result |
|---|---:|
| Tests executed | 2 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Test execution time | 0.117 seconds |
| Maven build time | 4.340 seconds |
| Build status | SUCCESS |

Both tests passed against the original implementation.

## 6. Confirmed Mutation Testing Results

The complete test suite was subsequently analyzed using:

`mvn org.pitest:pitest-maven:mutationCoverage`

### 6.1 Comparison of Testing Stages

| Metric | AI baseline | Intermediate | After targeted tests |
|---|---:|---:|---:|
| Test invocations in suite | 92 | 232 | 234 |
| Test classes | 3 | 9 | 10 |
| Generated mutants | 172 | 172 | 172 |
| Killed mutants | 169 | 169 | 171 |
| Surviving mutants | 3 | 3 | 1 |
| Uncovered mutants | 0 | 0 | 0 |
| Mutation coverage | 98.26% | 98.26% | 99.42% |
| Test strength | 98.26% | 98.26% | 99.42% |
| PIT line coverage | 123/124 | 123/124 | 124/124 |
| PIT test executions | 476 | 875 | 889 |

The mutation coverage increased by approximately 1.16 percentage points.

The number of surviving mutants decreased from three to one, representing a 66.67% reduction.

PIT line coverage also increased to 100%.

PIT displays mutation coverage and test strength as rounded integer percentages. The more precise percentages above were calculated from the reported mutant counts.

### 6.2 Individual Mutant Traceability

| Mutant | Line | Index | Block | Operator suffix | Final status | Killing test |
|---|---:|---:|---:|---|---|---|
| M1 | 99 | 58 | 15 | EQUAL_ELSE | SURVIVED | None |
| M2 | 147 | 26 | 4 | EQUAL_IF | KILLED | M2_missingRecordMustBeSkipped |
| M3 | 147 | 30 | 5 | EQUAL_IF | KILLED | M3_rejectedRecordMustNotBePromoted |

The final XML report confirms:

- M1 survived 153 test executions against the mutant.
- M2 was killed after four test executions against the mutant.
- M3 was killed after three test executions against the mutant.

The killing tests recorded by PIT belong to WaitlistMutationTest.

The exact mutant identity includes the mutated class, method, instruction index and mutation operator.

### 6.3 Revised RIPR Classification

| Mutant | Reachability | Infection | Propagation | Revealability | Classification |
|---|---|---|---|---|---|
| M1 | Yes | No persistent data difference | No | No | Equivalent candidate with mathematical proof |
| M2 | Yes | Yes | Yes | Yes | Non-equivalent, killed |
| M3 | Yes | Yes | Yes | Yes | Non-equivalent, killed |

The experimental results establish that M2 and M3 are not equivalent across the extensible public Java API.

Their earlier survival resulted from the restricted stable-ID input model.

### 6.4 Object-Oriented Testing Findings

The original AI-generated tests did not investigate custom subclasses with inconsistent overridden identifiers.

The additional black-box and white-box tests also retained the ordinary stable-ID assumption.

Targeted mutation analysis exposed this limitation and motivated the use of inheritance and method overriding to construct previously unexplored states.

This demonstrates that high structural coverage and high mutation coverage do not necessarily imply comprehensive exploration of object-oriented behavior.

### 6.5 Analytical Conclusion

Adding 140 independent black-box and white-box test invocations did not increase the mutation score.

However, two targeted mutation tests based on RIPR analysis killed two previously surviving mutants.

This demonstrates the value of targeted test design over increasing the number of tests alone.

The exceptional subclass tests are intentionally implementation-sensitive. They depend on the sequence of getId() calls during registration and should not be interpreted as ordinary business-use scenarios.

### 6.6 Assignment Requirement Limitations

The assignment requests analysis of four baseline surviving mutants and proof of equivalence for at least two final surviving mutants.

The actual experimental results contain:

- Three baseline surviving mutants.
- Two baseline survivors subsequently killed.
- One remaining equivalent candidate.

Consequently, these numerical requirements cannot both be fulfilled using the original configured mutant population and the strengthened test suite.

The discrepancy is reported transparently.

No mutants have been fabricated, no killable mutants have been intentionally preserved, and no original baseline tests or production source files have been modified.

## 7. Supplementary Equivalent-Mutant Experiment

### 7.1 Experimental Configuration

The original STRONGER mutation configuration produced only one final surviving mutant after targeted mutation testing.

A supplementary experiment was conducted using the broader ALL mutation operator group.

Command:

`mvn org.pitest:pitest-maven:mutationCoverage "-Dmutators=ALL" "-DreportsDirectory=reports/stage3/pit-supplementary"`

The original production source code, pom.xml and baseline tests were not modified.

The official final STRONGER report was preserved separately in reports/final/pit.

### 7.2 Supplementary Results

| Metric | Official STRONGER | Supplementary ALL |
|---|---:|---:|
| Generated mutants | 172 | 358 |
| Strictly killed mutants | 171 | 346 |
| Timed-out mutants | 0 | 1 |
| Total detected mutants | 171 | 347 |
| Surviving mutants | 1 | 11 |
| Uncovered mutants | 0 | 0 |
| Mutation coverage | 99.42% | 96.93% |
| Test strength | 99.42% | 96.93% |
| PIT line coverage | 100% | 100% |
| PIT test executions | 889 | 2700 |
| Analysis time | 13 seconds | 30 seconds |

PIT counts the timed-out mutant as detected. It is distinguished from the 346 strictly killed mutants.

The two configurations contain different mutant populations. Therefore, their mutation scores must not be interpreted as a regression in test quality.

### 7.3 Supplementary Survivor Inventory

| Line | Method | Mutation | Preliminary classification |
|---:|---|---|---|
| 93 | calculatePayableAmount | Substitute 100 with 101 | Potentially killable |
| 98 | calculatePayableAmount | Substitute 100 with 101 | Potentially killable |
| 92 | calculatePayableAmount | Remove requireNonNull | Potentially killable |
| 100 | calculatePayableAmount | Remove getScholarshipPercent | Equivalent |
| 99 | calculatePayableAmount | Remove scholarship conditional | Equivalent, M1 |
| 92 | calculatePayableAmount | Replace requireNonNull with argument | Potentially killable |
| 98 | calculatePayableAmount | Replace Math.min with argument | Further analysis required |
| 111 | pay | Remove status assignment | Potentially killable |
| 52 | register | Remove requireNonNull | Potentially killable |
| 52 | register | Replace requireNonNull with argument | Potentially killable |
| 15 | Participant constructor | Replace requireNonNull with argument | Potentially killable |

Survival alone does not establish equivalence.

### 7.4 Equivalent Mutant E2 — Removal of Scholarship Getter

#### Identification

- Class: CourseEnrollment
- Method: calculatePayableAmount
- Source line: 100
- Instruction index: 67
- Block: 16
- Mutator: NonVoidMethodCallMutator
- Description: removed call to edu/university/enrollment/ScholarshipParticipant::getScholarshipPercent
- Number of tests run against mutant: 50
- Status: SURVIVED
- Configuration: Supplementary ALL

#### Original Expression

`discount = Math.min(100, Math.max(discount, scholarship.getScholarshipPercent()));`

#### Source-Level Mutation Representation

`discount = Math.min(100, Math.max(discount, 0));`

The removed integer-returning method call is replaced by the default integer value of zero.

#### Mathematical Equivalence Proof

Let R be the regular base discount, either 5 or 15.

Let S be the scholarship percentage, and let L be the loyalty addition, either 0 or 10.

The discount immediately before the mutated expression is:

D = min(100, min(100, max(R, S)) + L)

Since R is positive and L is nonnegative:

5 <= D <= 100

From the M1 equivalence proof:

min(100, max(D, S)) = D

The mutated expression evaluates to:

min(100, max(D, 0))

Since D is positive:

max(D, 0) = D

Since D is at most 100:

min(100, D) = D

Therefore:

Original discount = Mutated discount = D

Both implementations produce identical payable amounts for every possible integer scholarship percentage and every permitted base price.

The proof also covers arithmetic overflow in the final price calculation because both implementations use identical operands.

For non-scholarship participants, the mutated instruction is not executed.

The removed getter has no side effects. ScholarshipParticipant is final, so the getter cannot be overridden by another subclass.

#### RIPR Evaluation

| Condition | Result | Explanation |
|---|---|---|
| Reachability | Satisfied | Scholarship pricing tests execute the target expression. |
| Infection | Possible temporary operand difference | The scholarship percentage is replaced by zero. |
| Propagation | Not satisfied | Math.max and Math.min eliminate the difference before the discount is stored. |
| Revealability | Not satisfied | The final observable behavior remains identical. |

#### Classification

E2 is an equivalent mutant under ordinary Java functional semantics.

Unlike M1, which removes an entire conditional adjustment, E2 removes a method call within the adjustment.

These are two distinct mutation transformations, although their equivalence arises from the same redundant scholarship discount logic.

### 7.5 Equivalent-Mutant Summary

| ID | Line | Mutation | Configuration | Classification |
|---|---:|---|---|---|
| M1 / E1 | 99 | Remove final scholarship conditional | STRONGER and ALL | Equivalent |
| E2 | 100 | Remove scholarship getter call | ALL only | Equivalent |

Two distinct equivalent mutants have been identified and mathematically analyzed.

However, only E1 belongs to the original STRONGER mutant population.

E2 is supplementary evidence and must not be represented as a second surviving mutant from the official STRONGER configuration.

The official mutation coverage remains 171/172, or 99.42%.

The remaining supplementary survivors have not all been proven equivalent. No claim of complete adequacy is made for the ALL configuration.

## 8. Weak Mutation and Strong Mutation Analysis

### 8.1 Definitions

Weak mutation requires the execution of a mutated instruction and a detectable difference in the program state immediately after the selected mutation location.

Strong mutation additionally requires that the difference propagate to an observable program output and be detected by the test oracle.

Therefore, strong mutation detection requires reachability, infection, propagation and revealability.

Weak mutation detection does not necessarily imply strong mutation detection.

### 8.2 Concrete Example Using E2

Consider the supplementary equivalent mutant E2 at line 100 of CourseEnrollment.java.

Test input:

- Base price: 1000
- Scholarship percentage: 40
- Completed courses: 0
- Loyalty discount: Not applicable
- Initial effective discount: 40

Original computation:

`Math.min(100, Math.max(40, 40))`

Mutated computation:

`Math.min(100, Math.max(40, 0))`

| Observation point | Original | Mutant |
|---|---:|---:|
| Scholarship operand | 40 | 0 |
| Math.max result | 40 | 40 |
| Final discount | 40 | 40 |
| Payable amount | 600 | 600 |

At the replaced operand, the original and mutated computations differ.

A weak mutation observation at this location can detect the difference.

However, Math.max eliminates the difference before the final discount is stored.

Consequently, a strong mutation test cannot distinguish the two implementations through their functional outputs.

If the weak mutation observation is placed after the entire assignment statement instead of at the replaced operand, even weak mutation detection fails.

This demonstrates the importance of the selected observation point.

### 8.3 Strong Mutation Example Using M3

The targeted M3 test constructs a waitlist containing an identifier associated with a REJECTED record.

The original program skips that record and promotes the next valid waitlisted participant.

The mutant removes the WAITLISTED status condition and incorrectly promotes the rejected participant.

| Observation | Original | Mutant |
|---|---|---|
| Status of R | REJECTED | PENDING_PAYMENT |
| Status of C | PENDING_PAYMENT | WAITLISTED |
| Promotion audit event | PROMOTED:C | PROMOTED:R |

The internal difference propagates to externally observable state and audit events.

The test explicitly checks these observations.

PIT confirms that M3 is killed by M3_rejectedRecordMustNotBePromoted.

This is an experimentally confirmed example of strong mutation detection.

## 9. Test Oracle Limitations and Undetected Faults

### 9.1 Weak Oracle Example

The supplementary ALL configuration produced a surviving mutation at line 92 of calculatePayableAmount.

Mutator:

NonVoidMethodCallMutator

Description:

Removed call to java/util/Objects::requireNonNull

Instruction index: 5

The original implementation explicitly rejects a null participant:

`Objects.requireNonNull(participant, "participant");`

Removing this call allows execution to proceed until the subsequent dereference of the null participant.

Both implementations can throw NullPointerException, but the exception messages and failure locations differ.

A test oracle that checks only the exception type cannot distinguish these behaviors.

A stronger diagnostic oracle could additionally verify that the exception message equals "participant".

This is an example of a revealability limitation, provided that the exception message is considered part of the intended diagnostic contract.

The mutant is an actual supplementary survivor, not an original STRONGER baseline survivor.

### 9.2 Hypothetical Undetected Business Logic Fault

Consider a hypothetical modification of line 93:

Original:

`int discount = Math.min(participant.getMaximumDiscountPercent(), 100);`

Faulty version:

`int discount = Math.min(participant.getMaximumDiscountPercent(), 101);`

This exact constant substitution was generated by the supplementary InlineConstantMutator.

The mutant survived 153 test executions against it.

For ordinary Participant objects, the maximum discount is either 5 or 15, so the altered upper limit has no effect.

For ScholarshipParticipant objects, the later scholarship adjustment restores the 100 percent cap.

However, Participant is extensible, and getMaximumDiscountPercent() can be overridden.

Consider a custom Participant subclass returning 101 as its maximum discount.

Additional conditions:

- Base price: 1000
- Completed courses: 0
- Loyalty discount: Not applicable
- Participant type: Custom regular Participant subclass

| Observation | Original | Faulty version |
|---|---:|---:|
| Maximum discount returned | 101 | 101 |
| Effective discount | 100 | 101 |
| Payable amount | 0 | -10 |

The faulty implementation produces a negative payable amount.

The existing test suite does not distinguish this mutation, as confirmed by its supplementary SURVIVED status.

This demonstrates a remaining limitation in testing overridden pricing behavior.

The counterexample is derived analytically from the source code. It was not executed as an additional JUnit test in the recorded final suite.

### 9.3 Interpretation

The official mutation score of 99.42 percent does not guarantee the absence of all possible faults.

Mutation coverage measures effectiveness against a particular generated mutant population.

Faults outside that population may remain undetected.

The supplementary experiment demonstrates this limitation by generating additional transformations that survive the same test suite.

Structural coverage, mutation coverage and strong test oracles provide complementary evidence of test quality.

None independently establishes complete program correctness.

## 10. Final Analytical Conclusion and Stopping Criterion

### 10.1 Effectiveness of Testing Strategies

The AI-generated baseline achieved a surprisingly high mutation score of 98.26%.

Independent black-box and white-box testing improved the systematic justification, traceability and completeness of the testing process.

However, these additional tests did not increase the mutation score because the baseline already covered the targeted structural requirements and detected most generated mutants.

RIPR-guided mutation testing identified previously unexplored object-oriented behavior and enabled two additional mutants to be killed.

| Testing stage | Cumulative test invocations | Killed mutants | Mutation score |
|---|---:|---:|---:|
| AI baseline | 92 | 169 | 98.26% |
| Black-box testing | 217 | Not separately measured | Not separately measured |
| White-box testing | 232 | 169 | 98.26% |
| Targeted mutation testing | 234 | 171 | 99.42% |

The results demonstrate that test quantity alone is not a reliable measure of test effectiveness.

### 10.2 Limitations of AI-Generated Testing

The AI-generated tests provided a strong initial foundation, but their analytical models required independent review.

Identified limitations included:

- Overlapping equivalence partitions.
- Insufficiently detailed dependent boundary analysis.
- Incomplete graphical representation of FSM transitions.
- Absence of formal edge-pair coverage justification.
- Absence of formal CACC independence proofs.
- Insufficient exploration of custom subclass behavior.

Human-guided analysis was necessary to identify these limitations, construct formal coverage models and investigate surviving mutants.

### 10.3 Stopping Criterion

Testing is considered sufficient for the defined project scope when:

1. All tests pass against the original implementation.
2. All identified feasible equivalence partitions and boundary groups are addressed within the defined input model.
3. All 28 practical FSM transitions are covered.
4. All selected critical transition pairs are exercised.
5. All 28 feasible CFG edge-pair requirements are covered.
6. All four CACC requirements are satisfied.
7. All non-equivalent mutants in the official STRONGER population are killed.
8. The remaining official survivor has a mathematical equivalence proof.
9. Remaining limitations and exceptional scenarios are explicitly documented.

The official final mutation score is:

171 / 172 × 100 = 99.42%

After excluding the mathematically equivalent mutant M1, the adjusted mutation score is:

171 / (172 - 1) × 100 = 100%

The adjusted score is an analytical result and must not be confused with the raw PIT mutation score.

### 10.4 Residual Risks

The stopping criterion does not establish complete software correctness.

Remaining risks include:

- Additional behavior introduced by arbitrary Participant subclasses.
- Extremely long execution sequences involving integer counter overflow.
- Diagnostic differences not detected by exception-type-only assertions.
- Potential concurrency issues outside the sequential testing model.
- Faults not represented by the official mutation operators.
- Non-equivalent surviving mutants in the supplementary ALL configuration.

The supplementary experiment demonstrates that expanding the mutation population can expose additional weaknesses even when the original mutation score is close to 100 percent.

### 10.5 Final Conclusion

AI-generated testing is valuable as an initial testing strategy, but high coverage does not eliminate the need for independent analytical verification.

Equivalence partitioning, boundary value analysis, finite state machines, structural coverage criteria and mutation testing provide complementary perspectives on software quality.

The most significant improvement in this project resulted from targeted reasoning about surviving mutants rather than simply increasing the number of test cases.

The final suite achieves strong evidence of adequacy within the defined testing scope while explicitly acknowledging its remaining limitations.