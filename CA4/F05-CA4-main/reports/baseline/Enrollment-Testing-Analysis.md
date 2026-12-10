# Course enrollment testing analysis

The model and expected results describe the three supplied Java classes. The JUnit 5 files use Java 17 and the package `edu.university.enrollment.baseline_ai`. Place them under `src/test/java/edu/university/enrollment/baseline_ai/` in the Maven project and run `mvn test` with JUnit Jupiter, including its parameterized-test module, on the test classpath.

## Equivalence partitioning (EP)

Vary one field at a time unless testing a compound rule or precedence. The default valid fixture uses a unique nonblank ID, age 25, zero completed courses, no blacklist flag, a standard course with an available seat, and a base price of 1,000. Placement defaults to failed. A scholarship fixture has no waiver unless specified.

### Construction and registration

| Input or condition | Equivalence partitions and representatives | Expected behavior |
| --- | --- | --- |
| Capacity | Below 1 (0), at least 1 (2) | Constructor throws `IllegalArgumentException` or accepts the configuration. |
| Base price | Negative (−1), zero (0), positive (1,000) | Constructor throws `IllegalArgumentException` for a negative price. Zero and positive prices are accepted. |
| Participant reference | `null`, non-null | `register` and `calculatePayableAmount` throw `NullPointerException` for `null`. Non-null inputs proceed. |
| Participant ID at construction and registration | `null`, empty or whitespace-only (`""`, tab/space, U+2003), nonblank (`" p "`) | A null ID throws at construction. `trim()` normalizes supported surrounding characters. Registration applies `isBlank()` and stores a rejected record with `EMPTY_ID` for a blank ID. A nonblank ID proceeds. |
| ID identity | Existing normalized ID (`" p "` after `"p"`), new ID (`"P"` after `"p"`) | An existing key returns `ALREADY_PROCESSED` before validation with no audit entry. Keys are case-sensitive. |
| Age | Below 16 (15), 16–100 (25), above 100 (101) | Outside the inclusive range returns `REJECTED` with `AGE_OUT_OF_RANGE`. |
| Blacklist | True, false | True returns `BLACKLISTED` for an otherwise valid age and ID. False proceeds. |
| Completed courses | Negative (−1), zero (0), positive (2) | A negative value returns `INVALID_HISTORY`. Zero and positive histories proceed and have different base discounts. |
| Regular prerequisite | Standard course, advanced with placement passed, advanced without placement passed | The first two pass. The last returns `PREREQUISITE`. |
| Scholarship prerequisite | Standard course, advanced with placement passed, advanced with waiver, advanced with neither | The first three pass. The last returns `PREREQUISITE`. The waiver satisfies the prerequisite while the loyalty rule independently checks placement. |
| Scholarship percent at registration | Below 0 (−1), 0–100 (40), above 100 (101) | The out-of-range values return `INVALID_SCHOLARSHIP`. Valid values proceed. |
| Seats for a valid new participant | Active count below capacity (1 of 2), active count at capacity (2 of 2) | Below capacity returns `PAYMENT_REQUIRED` and reserves a seat. At capacity returns `WAITLISTED` and appends the ID. Active records are pending, enrolled, or locked. |

Registration tests conditions in order. It checks duplicate ID, blank ID, age, blacklist, history, prerequisite, and finally scholarship percent before evaluating capacity. Rejected records retain the ID, store a payable amount of zero, and record the first validation reason.

### Pricing and enrollment events

| Input or condition | Equivalence partitions and representatives | Expected behavior |
| --- | --- | --- |
| Regular maximum discount | Completed courses ≤ 0 (0), > 0 (1) | Base discount is 5% or 15%, respectively. |
| Scholarship maximum discount | Percentage below, equal to, or above the regular discount (14%, 15%, 16% with one completed course) | Uses the greater of the regular discount and scholarship percent. The participant accessor returns the raw maximum. |
| Loyalty discount | All conditions met (history > 0, placement passed, and age ≤ 30 or scholarship type), or any required condition fails | Adds 10 percentage points when eligible and caps the result at 100%. Age 31 disqualifies a regular participant who otherwise qualifies. A scholarship participant at the same age can qualify. |
| Direct pricing | Valid participant, invalid registration fields, scholarship above 100% | The calculator uses pricing fields directly and caps the discount at 100%. It creates no enrollment record and writes no audit entry. |
| Discount arithmetic | Zero price, positive price with fractional discount, positive price with exact discount | The calculation subtracts `(basePrice × discountPercent) / 100` with Java integer division. For example, 5% off 19, 20, and 21 yields payable amounts 19, 19, and 20. |
| Payment eligibility | Pending, locked before deadline, locked at or after deadline, any other status or absent ID | Pending processes the payment. An early locked payment returns `LOCKED` without changes. At or after expiry, the same call unlocks and processes the attempt. Ineligible states return `NOT_PAYABLE`. |
| Accepted versus declined payment | Accepted, declined below the attempt threshold, declined at or above the threshold | Accepted enrolls and resets the failure count to zero. A decline increments the count and returns `FAILED` for resulting counts of 1 or 2. At 3 or higher it returns `LOCKED` and sets a new deadline. |
| Cancellation | Pending, waitlisted, enrolled, other status or absent ID | Pending and waitlisted return `CANCELLED`. Enrolled returns `REFUNDED` and promotes one FIFO waiter if present. Other states return `NOT_CANCELLABLE`. |
| Waitlist at refund | Empty, one entry, multiple entries | An empty queue yields only the refund. Otherwise the oldest waiter becomes pending and any remaining entries stay queued. |
| Key lookup | Known exact key, unknown key, null | Known keys return stored values. Unknown and null keys produce null status, zero failures, zero deadline, and an `IllegalArgumentException` for the payable amount. Lookup, payment, and cancellation use the key as supplied. |

## Boundary value analysis (BVA)

| Boundary | Values or sequence | Expected outcomes in order |
| --- | --- | --- |
| Minimum capacity | 0, 1, 2 | Exception, capacity accepted, capacity accepted. |
| Minimum base price | −1, 0, 1 | Exception, price accepted, price accepted. |
| ID length after trimming | 0 (`""`), 1 (`"p"`) | Rejected as `EMPTY_ID`, then eligible. U+2003 separately exercises the blank check when trimming leaves a character. |
| Minimum registration age | 15, 16, 17 | Reject, accept, accept. |
| Maximum registration age | 99, 100, 101 | Accept, accept, reject. |
| History threshold | −1, 0, 1 | Reject with `INVALID_HISTORY`, accept with 5% base discount, accept with 15% base discount. |
| Regular loyalty age cutoff | 29, 30, 31 with positive history and passed placement | Payable amounts 750, 750, 850 at base price 1,000. |
| Minimum scholarship | −1%, 0%, 1% | Reject, accept at 950, accept at 950 for zero history. |
| Maximum scholarship | 99%, 100%, 101% | Accept at 10, accept at 0, reject. |
| Scholarship versus regular discount | 4%, 5%, 6% with zero history. 14%, 15%, 16% with positive history | Maximum discounts 5%, 5%, 6% and 15%, 15%, 16%, respectively, before loyalty. |
| Loyalty discount reaches cap | 89%, 90%, 91% scholarship with positive history and passed placement | Effective discounts 99%, 100%, 100%. Payable amounts 10, 0, 0. |
| First whole discount unit at 5% | Base prices 19, 20, 21 | Payable amounts 19, 19, 20. |
| Occupancy relative to capacity | Capacity 2. Register at active counts 0, 1, then 2 | Pending, pending, waitlisted. Normal sequential calls keep active count at or below capacity. |
| Failure threshold | 2nd, 3rd, and 4th declined payments. Submit the fourth at expiry. | Pending with 2 failures, locked with 3, then relocked with 4 and a new deadline. |
| Lock deadline `D = third failure minute + 15` | `D − 1`, `D`, `D + 1`, using independent runs for successful attempts | At `D − 1`, payment is blocked regardless of acceptance. At `D` and `D + 1`, accepted payment enrolls. A decline at `D` immediately relocks. |
| Waitlist size on refund | 0, 1, 2 | Zero, one, one promotion. The last case leaves one waiter queued. |
| Large numeric inputs | `Long.MAX_VALUE` as base price at 100% discount, and as the third failure minute | The current implementation stores `Long.MIN_VALUE` as the payable amount. At the maximum epoch minute, the deadline wraps to `Long.MIN_VALUE + 14`, allowing an immediate retry at that minute. These tests characterize Java overflow in the supplied implementation. |

## Finite state machine (FSM)

Each participant ID has one state within a course. `NEW` models an absent record. The enum declares it, but a status query for an absent ID returns `null`. `CANCELLED` and `REJECTED` are terminal for that ID. A previously registered ID remains present even after cancellation or rejection. The state machine uses the failed-attempt count, lock deadline, active seat count, and FIFO queue as transition data.

```mermaid
stateDiagram-v2
    direction TB
    [*] --> NEW
    NEW --> REJECTED : Invalid registration
    NEW --> PENDING_PAYMENT : Valid with seat
    NEW --> WAITLISTED : Valid at capacity
    WAITLISTED --> PENDING_PAYMENT : Promoted after refund
    WAITLISTED --> CANCELLED : Cancel
    PENDING_PAYMENT --> PENDING_PAYMENT : Decline below threshold
    PENDING_PAYMENT --> LOCKED : Decline reaches threshold
    PENDING_PAYMENT --> ENROLLED : Accepted payment
    PENDING_PAYMENT --> CANCELLED : Cancel
    LOCKED --> LOCKED : Early retry or decline after expiry
    LOCKED --> ENROLLED : Accepted payment at or after expiry
    ENROLLED --> CANCELLED : Cancel and refund
```

| Current state | Event and guard | Next state | Result and effects |
| --- | --- | --- | --- |
| `NEW` | Register with invalid fields | `REJECTED` | `REJECTED`. Store amount 0 and log `REJECTED` with the first reason. |
| `NEW` | Register valid participant with active count below capacity | `PENDING_PAYMENT` | `PAYMENT_REQUIRED`. Store computed amount, occupy a seat, and log `PAYMENT_REQUIRED` with amount and time. |
| `NEW` | Register valid participant at capacity | `WAITLISTED` | `WAITLISTED`. Store computed amount, append ID to the FIFO queue, and log `WAITLISTED`. |
| Any stored state | Register with the same normalized ID | Same | `ALREADY_PROCESSED`, with no audit entry or state change. |
| `PENDING_PAYMENT` | Accepted payment | `ENROLLED` | `PAID`. Reset failures and log `PAYMENT_ACCEPTED`. |
| `PENDING_PAYMENT` | Declined payment with resulting failure count below 3 | `PENDING_PAYMENT` | `FAILED`. Increment failures and log `PAYMENT_FAILED` with the count. |
| `PENDING_PAYMENT` | Declined payment with resulting failure count at least 3 | `LOCKED` | `LOCKED`. Increment failures, set deadline to the attempt time plus 15 minutes, and log `PAYMENT_FAILED` followed by `LOCKED`. |
| `LOCKED` | Payment attempt with time before deadline | `LOCKED` | `LOCKED`. No changes to the count, deadline, or audit log. |
| `LOCKED` | Accepted payment at or after deadline | `ENROLLED` | `PAID`. Internally transition through pending, log `UNLOCKED` then `PAYMENT_ACCEPTED`, and reset failures. The old deadline remains readable. |
| `LOCKED` | Declined payment at or after deadline with resulting failure count at least 3 | `LOCKED` | `LOCKED`. Internally transition through pending, retain and increment failures, refresh the deadline, and log `UNLOCKED`, `PAYMENT_FAILED`, and `LOCKED`. |
| `LOCKED` | Declined payment at or after deadline with failure count wrapping from `Integer.MAX_VALUE` to `Integer.MIN_VALUE` | `PENDING_PAYMENT` | `FAILED`. Log `UNLOCKED` and `PAYMENT_FAILED`. The previous deadline remains readable. |
| `NEW`, `WAITLISTED`, `ENROLLED`, `CANCELLED`, `REJECTED` | Payment attempt | Same | `NOT_PAYABLE`, with no audit entry. |
| `PENDING_PAYMENT` | Cancel | `CANCELLED` | `CANCELLED`. Release the seat and log `CANCELLED`. Waiters stay queued. |
| `WAITLISTED` | Cancel | `CANCELLED` | `CANCELLED`. Remove the ID from the queue and log `CANCELLED`. |
| `ENROLLED` | Cancel | `CANCELLED` | `REFUNDED`. Log `REFUNDED` and invoke promotion for the first waiting ID, if present. |
| `WAITLISTED` | Selected by promotion after another participant's refund | `PENDING_PAYMENT` | Dequeue that ID, retain its payable amount, occupy the seat, and log `PROMOTED`. |
| `NEW`, `LOCKED`, `CANCELLED`, `REJECTED` | Cancel | Same | `NOT_CANCELLABLE`, with no audit entry. |
| Any state | Time passes, query, or direct price calculation | Same | Lock expiry is evaluated on `pay`. Queries read stored data, and direct pricing computes a value. None writes audit events. |

The seat count changes at registration, cancellation, and promotion. Pending, locked, and enrolled all consume one seat, so payment and retry transitions preserve occupancy. Pending cancellation can therefore leave both a free seat and an existing waitlist. A valid new registration can take that seat while prior waiters stay queued.

The failure-count wraparound transition follows from the source and would require more than two billion declined payments through the public API. The suite exercises the normal failure threshold and the two `long` overflow cases listed in the BVA table.
