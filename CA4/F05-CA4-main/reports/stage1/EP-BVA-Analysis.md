\# Stage 1 — Independent Black-box Testing



\## 1. Audit of the AI-Generated EP Model



The initial AI-generated model was evaluated against three criteria:



\- Completeness: all relevant input categories must be represented.

\- Disjointness: each input must belong to exactly one partition within its classification.

\- Correctness: expected outcomes must agree with the supplied implementation.



\### Identified Weaknesses



\*\*F1 — Overlapping scholarship prerequisite partitions\*\*



The original model classified advanced-course participants with passed placement tests and participants with prerequisite waivers into separate partitions. However, a participant may satisfy both conditions simultaneously.



Correction: explicitly distinguish all four combinations of placement and waiver for advanced courses.



\*\*F2 — Overlapping direct pricing partitions\*\*



The original model classified invalid registration fields and scholarship percentages above 100% separately. A scholarship percentage above 100% is itself an invalid registration field.



Correction: classify direct pricing inputs according to pricing behavior independently of registration validation.



\*\*F3 — Insufficient loyalty discount granularity\*\*



The original model grouped all unsuccessful loyalty conditions into one partition. Although this represents the Boolean outcome, it does not distinguish the individual reasons for ineligibility.



Correction: separate the conditions using mutually exclusive combinations of history, placement, age, and participant type.



\## 2. Corrected Equivalence Partitioning



Unless otherwise specified, the default valid fixture uses capacity 2, base price 1000, a unique nonblank ID, age 25, zero completed courses, no blacklist, and a standard course.



Each group is a separate classification. Earlier validation conditions must pass when testing a later registration condition.



\### 2.1 Construction and Registration



| ID | Input | Partition | Representative | Expected outcome |

|---|---|---|---|---|

| EP01 | Capacity | Below 1 | 0 | IllegalArgumentException |

| EP02 | Capacity | At least 1 | 2 | Accepted |

| EP03 | Base price | Negative | -1 | IllegalArgumentException |

| EP04 | Base price | Zero | 0 | Accepted |

| EP05 | Base price | Positive | 1000 | Accepted |

| EP06 | Participant reference | Null | null | NullPointerException |

| EP07 | Participant reference | Non-null | Valid participant | Processing continues |

| EP08 | Constructor ID | Null | null | NullPointerException |

| EP09 | Normalized ID | Empty | "" | EMPTY\_ID |

| EP10 | Normalized ID | Nonempty but blank | U+2003 | EMPTY\_ID |

| EP11 | Normalized ID | Nonblank | "P1" | Validation continues |

| EP12 | ID identity | Existing normalized key | " P1 " after "P1" | ALREADY\_PROCESSED |

| EP13 | ID identity | New normalized key | "P2" | Validation continues |

| EP14 | Age | Below 16 | 15 | AGE\_OUT\_OF\_RANGE |

| EP15 | Age | 16–100 inclusive | 25 | Validation continues |

| EP16 | Age | Above 100 | 101 | AGE\_OUT\_OF\_RANGE |

| EP17 | Blacklisted | True | true | BLACKLISTED |

| EP18 | Blacklisted | False | false | Validation continues |

| EP19 | Completed courses | Negative | -1 | INVALID\_HISTORY |

| EP20 | Completed courses | Zero | 0 | Valid, 5% regular base discount |

| EP21 | Completed courses | Positive | 2 | Valid, 15% regular base discount |

| EP22 | Scholarship percentage | Below 0 | -1 | INVALID\_SCHOLARSHIP |

| EP23 | Scholarship percentage | 0–100 inclusive | 40 | Validation continues |

| EP24 | Scholarship percentage | Above 100 | 101 | INVALID\_SCHOLARSHIP |

| EP25 | Active enrollment count | Below capacity | 1 of 2 | PAYMENT\_REQUIRED |

| EP26 | Active enrollment count | Equal to capacity | 2 of 2 | WAITLISTED |



\### 2.2 Regular Participant Prerequisites



| ID | Advanced course | Placement passed | Expected outcome |

|---|---|---|---|

| RP01 | False | Any | Satisfied |

| RP02 | True | False | PREREQUISITE |

| RP03 | True | True | Satisfied |



\### 2.3 Scholarship Participant Prerequisites



| ID | Advanced course | Placement passed | Waiver | Expected outcome |

|---|---|---|---|---|

| SP01 | False | Any | Any | Satisfied |

| SP02 | True | False | False | PREREQUISITE |

| SP03 | True | True | False | Satisfied |

| SP04 | True | False | True | Satisfied |

| SP05 | True | True | True | Satisfied |



These partitions are mutually exclusive and collectively exhaustive.



\### 2.4 Loyalty Discount



| ID | Completed courses | Placement | Age | Participant type | Extra discount |

|---|---|---|---|---|---|

| LD01 | At most 0 | Any | Any | Any | 0% |

| LD02 | Positive | Failed | Any | Any | 0% |

| LD03 | Positive | Passed | At most 30 | Any | 10% |

| LD04 | Positive | Passed | Above 30 | Regular | 0% |

| LD05 | Positive | Passed | Above 30 | Scholarship | 10% |



The additional discount is applied before the final 100% cap.



\### 2.5 Scholarship Discount Selection



Let R be the regular base discount, which is 5% for nonpositive history and 15% for positive history. Let S be the scholarship percentage.



| ID | Partition | Expected maximum discount |

|---|---|---|

| SD01 | S below R | R |

| SD02 | S equal to R | R |

| SD03 | S above R | S |



For direct pricing, the scholarship percentage is not validated against the registration range.



\### 2.6 Effective Discount Cap



Let D be the initial discount after applying the 100% cap, and L be the loyalty addition of either 0 or 10 percentage points.



| ID | Partition | Expected effective discount |

|---|---|---|

| DC01 | D + L below 100 | D + L |

| DC02 | D + L equal to 100 | 100% |

| DC03 | D + L above 100 | 100% |



\### 2.7 Price Arithmetic



| ID | Partition | Representative | Expected outcome |

|---|---|---|---|

| PA01 | Zero base price | 0 | Payable amount 0 |

| PA02 | Positive price, exact discount division, no overflow | 1000 at 5% | 950 |

| PA03 | Positive price, fractional discount division, no overflow | 19 at 5% | 19 |

| PA04 | Positive price, multiplication overflow | Long.MAX\_VALUE at 100% | Long.MIN\_VALUE |



The implementation uses Java long arithmetic and integer division. Overflow behavior is documented as an observed implementation characteristic, not necessarily desirable business behavior.



\### 2.8 Payment Eligibility



| ID | Current condition | Expected outcome |

|---|---|---|

| PE01 | Pending payment | Process payment |

| PE02 | Locked, before deadline | LOCKED without processing |

| PE03 | Locked, at or after deadline | Unlock and process payment |

| PE04 | Waitlisted | NOT\_PAYABLE |

| PE05 | Enrolled | NOT\_PAYABLE |

| PE06 | Cancelled | NOT\_PAYABLE |

| PE07 | Rejected | NOT\_PAYABLE |

| PE08 | Unknown or null ID | NOT\_PAYABLE |



\### 2.9 Payment Processing



These partitions apply only when payment processing is permitted.



| ID | Condition | Expected outcome |

|---|---|---|

| PP01 | Accepted payment | PAID, ENROLLED, failure count reset |

| PP02 | Declined, resulting failure count below 3 | FAILED, PENDING\_PAYMENT |

| PP03 | Declined, resulting failure count at least 3 | LOCKED, new deadline |



\### 2.10 Cancellation



| ID | Current condition | Expected outcome |

|---|---|---|

| CA01 | Pending payment | CANCELLED |

| CA02 | Waitlisted | CANCELLED and removed from queue |

| CA03 | Enrolled | REFUNDED, promotion attempted |

| CA04 | Locked | NOT\_CANCELLABLE |

| CA05 | Cancelled | NOT\_CANCELLABLE |

| CA06 | Rejected | NOT\_CANCELLABLE |

| CA07 | Unknown or null ID | NOT\_CANCELLABLE |



\### 2.11 Waitlist Promotion



| ID | Queue size before refund | Expected outcome |

|---|---|---|

| WP01 | Zero | No promotion |

| WP02 | One | Promote the only waiter |

| WP03 | More than one | Promote the first waiter only |



\### 2.12 Record Lookup



| ID | Lookup key | Expected outcome |

|---|---|---|

| RL01 | Existing exact key | Stored record values |

| RL02 | Unknown non-null key | Null status, zero counters, exception for payable amount |

| RL03 | Null key | Null status, zero counters, exception for payable amount |



\## 3. Modeling Assumptions



\- Tests use sequential execution through the public API.

\- Active enrollment includes pending, enrolled, and locked records.

\- An active count greater than capacity is unreachable under ordinary sequential operations.

\- Registration validation follows the order implemented in validateParticipant().

\- Direct pricing does not perform registration validation.

\- Invalid registration inputs are tested separately from valid inputs.

\- Original production code and AI baseline tests remain unchanged.

\- Partition-to-test traceability will be added after independent test implementation.

\## 4. Corrected Boundary Value Analysis



For each numeric decision boundary B, the analysis considers B-1, B, and B+1 whenever these values are representable and reachable.



Dependent boundaries are evaluated with the necessary preconditions established.



\### 4.1 Construction and Registration Boundaries



| ID | Boundary | B-1 | B | B+1 | Expected outcomes |

|---|---|---|---|---|---|

| BV01 | Minimum capacity = 1 | 0 | 1 | 2 | Exception, valid, valid |

| BV02 | Minimum base price = 0 | -1 | 0 | 1 | Exception, valid, valid |

| BV03 | Minimum nonblank ID length = 1 | 0 | 1 | 2 | Rejected, valid, valid |

| BV04 | Minimum age = 16 | 15 | 16 | 17 | Rejected, valid, valid |

| BV05 | Maximum age = 100 | 99 | 100 | 101 | Valid, valid, rejected |

| BV06 | Minimum completed courses = 0 | -1 | 0 | 1 | Rejected, valid, valid |

| BV07 | Positive history threshold = 1 | 0 | 1 | 2 | 5%, 15%, 15% base discount |

| BV08 | Minimum scholarship = 0 | -1 | 0 | 1 | Rejected, valid, valid |

| BV09 | Maximum scholarship = 100 | 99 | 100 | 101 | Valid, valid, rejected |



For BV03, nonblank characters are used for lengths 1 and 2. A nonempty whitespace-only ID is tested separately because length alone does not determine validity.



\### 4.2 Dependent Pricing Boundaries



Unless otherwise specified, the base price is 1000.



| ID | Boundary | B-1 | B | B+1 | Expected outcomes |

|---|---|---|---|---|---|

| BV10 | Regular loyalty age = 30 | 29 | 30 | 31 | 750, 750, 850 |

| BV11 | Scholarship loyalty age = 30 | 29 | 30 | 31 | 750, 750, 750 |

| BV12 | Scholarship versus 5% regular discount | 4 | 5 | 6 | 950, 950, 940 |

| BV13 | Scholarship versus 15% regular discount | 14 | 15 | 16 | 850, 850, 840 |

| BV14 | Loyalty discount saturation = 90% scholarship | 89 | 90 | 91 | 10, 0, 0 |

| BV15 | Direct pricing discount cap = 100% | 99 | 100 | 101 | 10, 0, 0 |

| BV16 | First whole discount unit at 5% | 19 | 20 | 21 | 19, 19, 20 |



Preconditions:



\- BV10: Regular participant, positive completed-course history, passed placement test.

\- BV11: Scholarship participant, positive history, passed placement test, scholarship percentage 0.

\- BV12: Zero completed courses and no loyalty discount.

\- BV13: Positive completed-course history and failed placement test.

\- BV14: Scholarship participant with positive history and passed placement test.

\- BV15: Direct calculation without registration and with no loyalty discount.

\- BV16: Regular participant with zero completed courses and a 5% discount.



BV11 is a comparison around the regular-participant age boundary. It demonstrates that scholarship participants are exempt from the loyalty age restriction.



\### 4.3 Capacity-Dependent Boundaries



Let C denote course capacity and N denote the active enrollment count immediately before registration.



| ID | Boundary | B-1 | B | B+1 |

|---|---|---|---|---|

| BV17 | N relative to C | C-1 | C | C+1 |



For capacity C = 2:



| Active count | Expected registration result | Feasibility |

|---|---|---|

| 1 | PAYMENT\_REQUIRED | Feasible |

| 2 | WAITLISTED | Feasible |

| 3 | Not applicable | Infeasible under sequential public API execution |



Active enrollment includes PENDING\_PAYMENT, ENROLLED, and LOCKED records.



The infeasibility of C+1 follows from the registration capacity check, the fact that payment transitions preserve active occupancy, and promotion occurring only after cancellation of an enrolled participant.



\### 4.4 Failed Payment Boundaries



| ID | Boundary | B-1 | B | B+1 |

|---|---|---|---|---|

| BV18 | Failed attempts = 3 | 2 | 3 | 4 |



Expected outcomes:



\- 2 failures: FAILED, PENDING\_PAYMENT.

\- 3 failures: LOCKED, with a new lock deadline.

\- 4 failures: LOCKED again, provided the fourth failure is submitted at or after the previous lock deadline.



A fourth attempt submitted before the deadline does not increment the failure counter.



\### 4.5 Lock Expiration Boundaries



Let T be the time of the third failed payment.



The lock deadline is D = T + 15.



For T = 100, the deadline is D = 115.



| ID | Payment accepted | D-1 = 114 | D = 115 | D+1 = 116 |

|---|---|---|---|---|

| BV19 | True | LOCKED | PAID | PAID |

| BV20 | False | LOCKED, count 3 | LOCKED, count 4 | LOCKED, count 4 |



Each boundary value must be tested using an independently initialized enrollment record.



For BV20, the expected lock deadlines are:



\- At minute 114: original deadline remains 115.

\- At minute 115: new deadline becomes 130.

\- At minute 116: new deadline becomes 131.



\### 4.6 Waitlist Size Boundaries



| ID | Boundary | B-1 | B | B+1 |

|---|---|---|---|---|

| BV21 | Minimum nonempty queue size = 1 | 0 | 1 | 2 |



When an enrolled participant cancels:



\- Queue size 0: no promotion.

\- Queue size 1: the only waiter is promoted.

\- Queue size 2: the first waiter is promoted and the second remains waitlisted.



The FIFO order, participant statuses, and audit entries must be verified.



\### 4.7 Numeric Overflow Boundaries



The original AI model included extreme numeric values but did not explicitly identify the first overflowing values.



\#### BV22 — Price multiplication overflow



For a 100% discount, let:



B = floor(Long.MAX\_VALUE / 100) = 92233720368547758.



| Base price | Expected behavior |

|---|---|

| 92233720368547757 | No multiplication overflow; payable amount 0 |

| 92233720368547758 | No multiplication overflow; payable amount 0 |

| 92233720368547759 | Multiplication overflow; payable amount 184467440737095516 |



The third value exposes the absence of overflow protection in the price calculation.



\#### BV23 — Lock deadline overflow



The deadline is calculated as the current epoch minute plus 15.



Let B = Long.MAX\_VALUE - 15.



| Third failure time | Expected lock deadline |

|---|---|

| 9223372036854775791 | 9223372036854775806 |

| 9223372036854775792 | 9223372036854775807 |

| 9223372036854775793 | -9223372036854775808 |



The final case causes signed long overflow.



These are characterization tests of the existing implementation, not assertions that overflow is desirable.



\### 4.8 Infeasible and Unrepresentable Values



| Boundary condition | Reason for exclusion |

|---|---|

| Negative string length | Not representable |

| Active enrollment count greater than capacity | Unreachable through sequential public API operations |

| Long.MAX\_VALUE + 1 as a long input | Not representable |

| Integer.MAX\_VALUE + 1 as an int input | Not representable |

| Negative waitlist size | Unreachable |



Excluded values are documented rather than artificially created by modifying production code or private fields.



\## 5. BVA Audit Conclusion



The independent model retains the valid boundaries identified by the AI while refining dependent pricing conditions, separating accepted and declined payment behavior at lock expiration, and identifying exact arithmetic overflow thresholds.



The analysis distinguishes feasible boundary values from unreachable or unrepresentable values. All feasible boundary groups will be mapped to independent JUnit tests, with parameterized tests used for repeated input patterns.



\## 6. Independent EP/BVA Test Traceability



\### 6.1 Test Class Abbreviations



| Abbreviation | Test class |

|---|---|

| RBT | RegistrationBlackBoxTest |

| PBT | PricingBlackBoxTest |

| PYBT | PaymentBlackBoxTest |

| FBT | FSMBlackBoxTest |



All four classes belong to edu.university.enrollment.blackbox.



\### 6.2 Equivalence Partition Traceability



| Partition IDs | Class | Test method |

|---|---|---|

| EP01-EP02 | RBT | capacityBoundary |

| EP03-EP05 | RBT | basePriceBoundary |

| EP06 | RBT | nullParticipantIsRejectedByPublicMethods |

| EP07 | RBT | nonblankIdLengthBoundary |

| EP08 | RBT | nullIdIsInvalidAtConstruction |

| EP09-EP10 | RBT | blankIdsAreRejected |

| EP11 | RBT | nonblankIdLengthBoundary |

| EP12-EP13 | RBT | normalizedDuplicateAndCaseSensitiveIds |

| EP14-EP16 | RBT | registrationAgeBoundaries |

| EP17-EP18 | RBT | blacklistPartitions |

| EP19-EP21 | RBT | completedCourseBoundaries |

| EP22-EP24 | RBT | scholarshipRegistrationBoundaries |

| EP25-EP26 | RBT | capacityDependentRegistrationBoundary |

| RP01-RP03 | RBT | regularPrerequisitePartitions |

| SP01-SP05 | RBT | scholarshipPrerequisitePartitions |

| LD01-LD05 | PBT | loyaltyDiscountPartitions |

| SD01-SD03 | PBT | scholarshipVersusFivePercent, scholarshipVersusFifteenPercent |

| DC01-DC03 | PBT | loyaltyDiscountSaturationBoundary |

| PA01-PA03 | PBT | priceRoundingAndZeroBoundary |

| PA04 | PBT | firstPriceMultiplicationOverflowBoundary, maximumLongPriceOverflow |

| PE01 | PYBT | acceptedPaymentEnrollsParticipant |

| PE02-PE03 | PYBT | acceptedPaymentAtLockBoundary, declinedPaymentAtLockBoundary |

| PE04-PE08 | PYBT | ineligiblePaymentPartitions |

| PP01 | PYBT | successfulPaymentResetsFailureCounter |

| PP02-PP03 | PYBT | failedPaymentThreshold |

| CA01 | FBT | pendingCancellationReleasesSeatWithoutPromotion |

| CA02 | FBT | cancelledWaiterIsSkippedDuringFifoPromotion |

| CA03 | FBT | refundQueueSizeBoundary |

| CA04-CA07 | FBT | invalidCancellationPreservesState, lookupUsesExactStoredKey |

| WP01-WP03 | FBT | refundQueueSizeBoundary |

| RL01-RL03 | FBT | lookupUsesExactStoredKey |



\### 6.3 Boundary Value Traceability



| Boundary ID | Class | Test method | Result |

|---|---|---|---|

| BV01 | RBT | capacityBoundary | PASS |

| BV02 | RBT | basePriceBoundary | PASS |

| BV03 | RBT | blankIdsAreRejected, nonblankIdLengthBoundary | PASS |

| BV04 | RBT | registrationAgeBoundaries | PASS |

| BV05 | RBT | registrationAgeBoundaries | PASS |

| BV06 | RBT | completedCourseBoundaries | PASS |

| BV07 | RBT | completedCourseBoundaries | PASS |

| BV08 | RBT | scholarshipRegistrationBoundaries | PASS |

| BV09 | RBT | scholarshipRegistrationBoundaries | PASS |

| BV10 | PBT | regularLoyaltyAgeBoundary | PASS |

| BV11 | PBT | scholarshipLoyaltyAgeBoundary | PASS |

| BV12 | PBT | scholarshipVersusFivePercent | PASS |

| BV13 | PBT | scholarshipVersusFifteenPercent | PASS |

| BV14 | PBT | loyaltyDiscountSaturationBoundary | PASS |

| BV15 | PBT | directPricingDiscountCap | PASS |

| BV16 | PBT | priceRoundingAndZeroBoundary | PASS |

| BV17 | RBT | capacityDependentRegistrationBoundary | PASS for feasible values |

| BV18 | PYBT | failedPaymentThreshold | PASS |

| BV19 | PYBT | acceptedPaymentAtLockBoundary | PASS |

| BV20 | PYBT | declinedPaymentAtLockBoundary | PASS |

| BV21 | FBT | refundQueueSizeBoundary | PASS |

| BV22 | PBT | firstPriceMultiplicationOverflowBoundary | PASS |

| BV23 | PYBT | lockDeadlineOverflowBoundary | PASS |



For BV17, the value C+1 is excluded because active occupancy greater than capacity is unreachable under the defined sequential execution model.



\### 6.4 Execution Results



| Test class | Test invocations | Failures | Errors | Skipped |

|---|---:|---:|---:|---:|

| RegistrationBlackBoxTest | 46 | 0 | 0 | 0 |

| PricingBlackBoxTest | 35 | 0 | 0 | 0 |

| PaymentBlackBoxTest | 24 | 0 | 0 | 0 |

| FSMBlackBoxTest | 20 | 0 | 0 | 0 |

| Total | 125 | 0 | 0 | 0 |



All independent black-box test classes passed their individual Maven executions.



\### 6.5 Coverage Summary



The corrected model contains:



\- 12 equivalence classification groups.

\- 73 equivalence partitions.

\- 23 boundary value groups.

\- 125 independent black-box test invocations.



The traceability tables associate the modeled requirements with independent test methods.



Coverage is evaluated manually against the defined partitions and feasible boundary values. It is not an automatically generated JaCoCo coverage metric.



\### 6.6 Limitations



The model assumes sequential execution with ordinary Participant and ScholarshipParticipant objects.



Arithmetic overflow tests characterize the existing implementation and do not establish that the observed behavior is correct according to business requirements.



Unreachable and unrepresentable boundary values are excluded with explicit justification.



The production implementation and original AI baseline tests remain unchanged.



\## 7. Stage 1 Conclusion



The independent black-box analysis improves the original AI model by correcting overlapping equivalence partitions, refining loyalty-discount classifications, identifying exact arithmetic overflow boundaries, and distinguishing feasible from infeasible test requirements.



The corrected EFSM additionally separates guarded lock transitions, invalid events, internal unlocking, and multi-participant FIFO interactions.



All 125 independent black-box test invocations passed. The practical FSM transition coverage is 28/28, with the exceptional integer-counter overflow path documented separately.



These results establish the foundation for subsequent structural coverage and mutation analysis.


