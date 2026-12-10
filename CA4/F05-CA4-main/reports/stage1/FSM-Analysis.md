\# Stage 1 — Independent FSM Analysis



\## 1. Audit of the AI-Generated FSM



The baseline FSM correctly identifies the seven conceptual lifecycle states. However, the graphical model is less complete than its accompanying transition table.



\### F4 — Missing invalid transitions



The original diagram omits self-loops representing duplicate registration, invalid payment attempts, and invalid cancellation attempts. These transitions must be included in the corrected model to support explicit invalid-transition coverage.



\### F5 — Combined transitions with different actions



The original diagram combines early locked payment attempts and declined payments after lock expiration into a single LOCKED-to-LOCKED transition.



An early attempt preserves the failure counter, deadline, and audit log. A declined attempt after expiration increments the failure counter, updates the deadline, and generates audit events.



These transitions require separate guards and actions.



\### F6 — Hidden intermediate transition



When a locked participant attempts payment at or after the deadline, the implementation internally changes the status to PENDING\_PAYMENT before processing the payment.



This intermediate transition should be explicitly represented in the extended FSM. It is not a separately callable public operation.



\### F7 — Exceptional counter overflow



The original transition table identifies integer failure-counter overflow, but the diagram omits it.



Reaching this transition requires more than two billion failed payment operations through the public API. It is theoretically reachable but practically infeasible within the assignment's testing resources.



This limitation must be disclosed rather than claiming unrestricted 100% transition coverage.



\## 2. State Space Rationale



The system is modeled as an Extended Finite State Machine (EFSM).



The explicit lifecycle states are:



\- NEW: conceptual state representing an absent record.

\- PENDING\_PAYMENT: a seat is reserved and payment is required.

\- WAITLISTED: the participant is queued without an active seat.

\- LOCKED: payment attempts are restricted until the deadline.

\- ENROLLED: payment has been accepted.

\- CANCELLED: registration has been cancelled.

\- REJECTED: registration validation has failed.



NEW is not stored as an actual record status. A status query for an unknown ID returns null.



The extended state includes:



| Variable | Role |

|---|---|

| status | Explicit lifecycle state |

| failedAttempts | Failed-payment counter |

| lockedUntilEpochMinute | Lock expiration deadline |

| records | Stored participant identities and enrollment records |

| waitlist | Ordered FIFO queue |

| activeCount | Derived active seat occupancy |

| payableAmount | Stored payment obligation |

| auditLog | Observable history of actions |



Course capacity is a fixed configuration parameter.



Active occupancy includes PENDING\_PAYMENT, LOCKED, and ENROLLED records.



The status enum alone cannot determine all future behavior. For example, a failed payment from PENDING\_PAYMENT with zero previous failures leaves the participant pending, whereas the same event with two previous failures locks the participant.



\## 3. Modeling Scope



The model assumes sequential execution through the public API using ordinary Participant and ScholarshipParticipant instances.



The main transition coverage target includes all practically executable lifecycle transitions and invalid-event transitions.



Exceptional integer-counter overflow is documented separately as a theoretically reachable but practically infeasible transition.



Production code and AI baseline tests remain unchanged.

\## 4. Corrected EFSM Transition Table



\### 4.1 Notation



\- f: current failedAttempts counter.

\- f': failure counter after increment.

\- t: current payment attempt time.

\- D: lockedUntilEpochMinute.

\- N: active enrollment count.

\- C: course capacity.

\- Q: FIFO waitlist.

\- V: participant passes registration validation.



\### 4.2 Valid Lifecycle Transitions



| ID | Source state | Event | Guard | Destination | Action |

|---|---|---|---|---|---|

| T01 | NEW | Register | Not V | REJECTED | Store rejected record, amount 0, log reason |

| T02 | NEW | Register | V and N < C | PENDING\_PAYMENT | Store price, reserve seat, log registration |

| T03 | NEW | Register | V and N >= C | WAITLISTED | Store price, append ID to Q |

| T04 | PENDING\_PAYMENT | Pay accepted | None | ENROLLED | Reset f to 0, log acceptance |

| T05 | PENDING\_PAYMENT | Pay declined | f' < 3 | PENDING\_PAYMENT | Increment f, log failure |

| T06 | PENDING\_PAYMENT | Pay declined | f' >= 3 | LOCKED | Increment f, set D = t + 15, log failure and lock |

| T07 | LOCKED | Pay attempt | t < D | LOCKED | Return LOCKED without modifying state |

| T08 | LOCKED | Pay attempt | t >= D | PENDING\_PAYMENT | Log UNLOCKED, preserve f, continue processing same payment |

| T09 | PENDING\_PAYMENT | Cancel | None | CANCELLED | Release seat without promotion |

| T10 | WAITLISTED | Cancel | None | CANCELLED | Remove ID from Q |

| T11 | ENROLLED | Cancel | Q empty | CANCELLED | Refund, release seat |

| T12 | ENROLLED | Cancel | Q nonempty | CANCELLED | Refund, release seat, trigger promotion |

| T13 | WAITLISTED | Promotion | First eligible entry in Q | PENDING\_PAYMENT | Remove ID from Q, reserve seat, log promotion |



T08 is an internal transition within the pay operation. It is immediately followed by T04, T05, or T06, depending on the payment outcome and failure counter.



Under ordinary non-overflow conditions, T08 is followed by T04 for accepted payment or T06 for declined payment.



T12 and T13 describe coupled transitions affecting two different participant records during the same cancellation operation.



\### 4.3 Invalid-Event Transitions



All invalid-event transitions preserve the current state and produce no new audit entry.



| ID | Source state | Event | Destination | Result |

|---|---|---|---|---|

| T14 | PENDING\_PAYMENT | Duplicate registration | Same | ALREADY\_PROCESSED |

| T15 | WAITLISTED | Duplicate registration | Same | ALREADY\_PROCESSED |

| T16 | LOCKED | Duplicate registration | Same | ALREADY\_PROCESSED |

| T17 | ENROLLED | Duplicate registration | Same | ALREADY\_PROCESSED |

| T18 | CANCELLED | Duplicate registration | Same | ALREADY\_PROCESSED |

| T19 | REJECTED | Duplicate registration | Same | ALREADY\_PROCESSED |

| T20 | NEW | Pay | Same | NOT\_PAYABLE |

| T21 | WAITLISTED | Pay | Same | NOT\_PAYABLE |

| T22 | ENROLLED | Pay | Same | NOT\_PAYABLE |

| T23 | CANCELLED | Pay | Same | NOT\_PAYABLE |

| T24 | REJECTED | Pay | Same | NOT\_PAYABLE |

| T25 | NEW | Cancel | Same | NOT\_CANCELLABLE |

| T26 | LOCKED | Cancel | Same | NOT\_CANCELLABLE |

| T27 | CANCELLED | Cancel | Same | NOT\_CANCELLABLE |

| T28 | REJECTED | Cancel | Same | NOT\_CANCELLABLE |



T07 is a guarded, blocked payment operation. It is listed separately from invalid-state payments because the LOCKED state can process payments after expiration.



\### 4.4 Exceptional Transition Path



| ID | Source | Event and guard | Destination | Action |

|---|---|---|---|---|

| X01 | LOCKED | Declined payment at or after D, with f = Integer.MAX\_VALUE | PENDING\_PAYMENT | Unlock, increment f with signed integer overflow, return FAILED |



X01 corresponds to the exceptional execution of T08 followed by T05.



This path is theoretically reachable but requires more than two billion failed payment operations through the public API. It is excluded from practical execution coverage and documented explicitly.



\### 4.5 Non-Transition Operations



The following operations do not change the enrollment lifecycle:



\- Status and record queries.

\- Direct payable amount calculation.

\- Reading the waitlist or audit log.

\- Passage of time without a payment attempt.



Lock expiration alone does not automatically unlock a participant.



\### 4.6 Coverage Criterion



The practical transition coverage target consists of T01 through T28.



Transition coverage is calculated as:



Transition Coverage = (Executed transition IDs / 28) x 100



A transition is considered covered when a test verifies its source state, triggering event, applicable guard, destination state, and relevant observable effects.



The exceptional path X01 is reported separately. Achieving 28/28 practical transition coverage does not imply execution of the integer-counter overflow path.



\## 5. Critical Transition Pairs



\### TP01 — Lock followed by successful recovery



Sequence: T06 -> T08 -> T04



Risk: failure to unlock at the deadline, incorrect failure-counter reset, or incorrect final enrollment status.



\### TP02 — Lock followed by unsuccessful recovery



Sequence: T06 -> T08 -> T06



Risk: incorrectly resetting the failure counter during unlocking or failing to refresh the lock deadline.



\### TP03 — Promotion followed by successful payment



Sequence: T13 -> T04



Risk: incorrect promotion state, lost payable amount, or inability of a promoted participant to complete enrollment.



\### TP04 — Waitlist cancellation followed by refund and promotion



Sequence: T10 -> T12 -> T13



Risk: promoting a cancelled participant instead of the next eligible FIFO entry.



TP04 is a multi-participant interaction sequence rather than a strict single-record transition pair.



The corresponding JUnit test method names and execution results will be added after implementation.

\## 6. FSM Transition Coverage Results



All independent black-box test classes executed successfully.



| Transition IDs | Test class | Test method |

|---|---|---|

| T01 | RegistrationBlackBoxTest | Registration rejection and validation tests |

| T02-T03 | RegistrationBlackBoxTest | Capacity-dependent registration tests |

| T04 | PaymentBlackBoxTest | acceptedPaymentEnrollsParticipant |

| T05-T06 | PaymentBlackBoxTest | failedPaymentThreshold |

| T07 | PaymentBlackBoxTest | repeatedEarlyAttemptsPreserveLockedState |

| T08 | PaymentBlackBoxTest | acceptedPaymentAtLockBoundary, declinedPaymentAtLockBoundary |

| T09 | FSMBlackBoxTest | pendingCancellationReleasesSeatWithoutPromotion |

| T10 | FSMBlackBoxTest | cancelledWaiterIsSkippedDuringFifoPromotion |

| T11-T13 | FSMBlackBoxTest | refundQueueSizeBoundary |

| T14-T19 | FSMBlackBoxTest | duplicateRegistrationPreservesEveryStoredState |

| T20-T24 | PaymentBlackBoxTest | ineligiblePaymentPartitions |

| T25-T28 | FSMBlackBoxTest | invalidCancellationPreservesState |



\### 6.1 Coverage Calculation



\- Practical lifecycle transitions covered: 13/13.

\- Invalid-event transitions covered: 15/15.

\- Total practical transitions covered: 28/28.

\- Practical FSM transition coverage: 100%.



This result is obtained through manual requirements-to-test traceability, not through an automated FSM coverage tool.



The exceptional integer-counter overflow path X01 remains unexecuted due to its impractical execution cost. Therefore, the 100% result applies only to the explicitly defined practical transition model.



\### 6.2 Critical Transition-Pair Results



| Pair | Transition sequence | Test method | Result |

|---|---|---|---|

| TP01 | T06 -> T08 -> T04 | transitionPairLockThenSuccessfulRecovery | PASS |

| TP02 | T06 -> T08 -> T06 | transitionPairLockThenFailedRecovery | PASS |

| TP03 | T13 -> T04 | transitionPairPromotionThenPayment | PASS |

| TP04 | T10 -> T12 -> T13 | cancelledWaiterIsSkippedDuringFifoPromotion | PASS |



TP01 and TP02 exercise adjacent internal transitions during lock recovery. TP03 exercises promotion followed by successful payment. TP04 additionally verifies multi-participant FIFO interaction.



\### 6.3 Independent Black-Box Execution Results



| Test class | Executed | Failures | Errors | Skipped |

|---|---:|---:|---:|---:|

| RegistrationBlackBoxTest | 46 | 0 | 0 | 0 |

| PricingBlackBoxTest | 35 | 0 | 0 | 0 |

| PaymentBlackBoxTest | 24 | 0 | 0 | 0 |

| FSMBlackBoxTest | 20 | 0 | 0 | 0 |

| Total | 125 | 0 | 0 | 0 |



All 125 independent black-box test invocations passed in their respective class executions.



The original 92 AI baseline test invocations also passed in the baseline execution.



\### 6.4 Hand-Drawn Diagram



The manually drawn FSM photograph is stored at:



reports/stage1/FSM.jpg



The photograph will be included in the final report.

