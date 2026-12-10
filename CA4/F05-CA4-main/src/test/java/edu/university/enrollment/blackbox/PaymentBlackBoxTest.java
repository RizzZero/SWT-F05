
package edu.university.enrollment.blackbox;

import edu.university.enrollment.CourseEnrollment;
import edu.university.enrollment.Participant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static edu.university.enrollment.CourseEnrollment.PaymentResult.*;
import static edu.university.enrollment.CourseEnrollment.Status.PENDING_PAYMENT;
import static edu.university.enrollment.CourseEnrollment.Status.ENROLLED;

class PaymentBlackBoxTest {

    private CourseEnrollment pendingCourse() {
        CourseEnrollment c =
                new CourseEnrollment(2, 1000, false);

        c.register(new Participant(
                "A", 25, 0, false, false), 90);

        return c;
    }

    private CourseEnrollment lockedCourse() {
        CourseEnrollment c = pendingCourse();

        c.pay("A", false, 98);
        c.pay("A", false, 99);
        c.pay("A", false, 100);

        return c;
    }

    // PE01, PP01
    @Test
    void acceptedPaymentEnrollsParticipant() {
        CourseEnrollment c = pendingCourse();

        assertEquals(PAID, c.pay("A", true, 100));
        assertEquals(ENROLLED, c.getStatus("A"));
        assertEquals(0, c.getFailedAttempts("A"));

        assertEquals(List.of(
                "PAYMENT_REQUIRED:A:950:90",
                "PAYMENT_ACCEPTED:A"
        ), c.getAuditLog());
    }

    // PP01: successful payment resets previous failures
    @ParameterizedTest
    @ValueSource(ints = {1, 2})
    void successfulPaymentResetsFailureCounter(int failures) {
        CourseEnrollment c = pendingCourse();

        for (int i = 0; i < failures; i++) {
            assertEquals(FAILED,
                    c.pay("A", false, 100 + i));
        }

        assertEquals(failures, c.getFailedAttempts("A"));

        assertEquals(PAID, c.pay("A", true, 110));
        assertEquals(ENROLLED, c.getStatus("A"));
        assertEquals(0, c.getFailedAttempts("A"));
    }

    // PP02-PP03, BV18
    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4})
    void failedPaymentThreshold(int attempts) {
        CourseEnrollment c = pendingCourse();

        for (int i = 1; i <= attempts; i++) {
            long now = i == 4 ? 115 : 97 + i;

            CourseEnrollment.PaymentResult result =
                    c.pay("A", false, now);

            assertEquals(i < 3 ? FAILED : LOCKED, result);
            assertEquals(i, c.getFailedAttempts("A"));
        }

        if (attempts < 3) {
            assertEquals(PENDING_PAYMENT, c.getStatus("A"));
            assertEquals(0L, c.getLockedUntil("A"));
        } else {
            assertEquals(
                    CourseEnrollment.Status.LOCKED,
                    c.getStatus("A"));

            assertEquals(attempts == 3 ? 115L : 130L,
                    c.getLockedUntil("A"));
        }
    }

    // PE02-PE03, BV19
    @ParameterizedTest
    @CsvSource({
        "114,false",
        "115,true",
        "116,true"
    })
    void acceptedPaymentAtLockBoundary(
            long now, boolean permitted) {

        CourseEnrollment c = lockedCourse();
        int auditSize = c.getAuditLog().size();

        if (permitted) {
            assertEquals(PAID, c.pay("A", true, now));
            assertEquals(ENROLLED, c.getStatus("A"));
            assertEquals(0, c.getFailedAttempts("A"));

            assertEquals("UNLOCKED:A",
                    c.getAuditLog().get(auditSize));

            assertEquals("PAYMENT_ACCEPTED:A",
                    c.getAuditLog().get(auditSize + 1));
        } else {
            assertEquals(LOCKED, c.pay("A", true, now));

            assertEquals(
                    CourseEnrollment.Status.LOCKED,
                    c.getStatus("A"));

            assertEquals(3, c.getFailedAttempts("A"));
            assertEquals(115L, c.getLockedUntil("A"));
            assertEquals(auditSize, c.getAuditLog().size());
        }
    }

    // PE02-PE03, BV20
    @ParameterizedTest
    @CsvSource({
        "114,3,115",
        "115,4,130",
        "116,4,131"
    })
    void declinedPaymentAtLockBoundary(
            long now,
            int expectedFailures,
            long expectedDeadline) {

        CourseEnrollment c = lockedCourse();
        int auditSize = c.getAuditLog().size();

        assertEquals(LOCKED, c.pay("A", false, now));

        assertEquals(
                CourseEnrollment.Status.LOCKED,
                c.getStatus("A"));

        assertEquals(expectedFailures,
                c.getFailedAttempts("A"));

        assertEquals(expectedDeadline,
                c.getLockedUntil("A"));

        if (now < 115) {
            assertEquals(auditSize, c.getAuditLog().size());
        } else {
            assertEquals(List.of(
                    "UNLOCKED:A",
                    "PAYMENT_FAILED:A:4",
                    "LOCKED:A:" + expectedDeadline
            ), c.getAuditLog().subList(
                    auditSize, c.getAuditLog().size()));
        }
    }

    // Repeated blocked attempts do not extend the lock
    @Test
    void repeatedEarlyAttemptsPreserveLockedState() {
        CourseEnrollment c = lockedCourse();
        int auditSize = c.getAuditLog().size();

        assertEquals(LOCKED, c.pay("A", false, 101));
        assertEquals(LOCKED, c.pay("A", true, 110));
        assertEquals(LOCKED, c.pay("A", false, 114));

        assertEquals(3, c.getFailedAttempts("A"));
        assertEquals(115L, c.getLockedUntil("A"));
        assertEquals(auditSize, c.getAuditLog().size());
    }

    // PE04-PE08
    @ParameterizedTest
    @ValueSource(strings = {
        "WAITLISTED",
        "ENROLLED",
        "CANCELLED",
        "REJECTED",
        "UNKNOWN",
        "NULL"
    })
    void ineligiblePaymentPartitions(String state) {
        CourseEnrollment c =
                new CourseEnrollment(1, 1000, false);

        String id = "A";

        switch (state) {
            case "WAITLISTED" -> {
                c.register(new Participant(
                        "B", 25, 0, false, false), 90);

                c.register(new Participant(
                        "A", 25, 0, false, false), 91);
            }

            case "ENROLLED" -> {
                c.register(new Participant(
                        "A", 25, 0, false, false), 90);

                c.pay("A", true, 91);
            }

            case "CANCELLED" -> {
                c.register(new Participant(
                        "A", 25, 0, false, false), 90);

                c.cancel("A");
            }

            case "REJECTED" ->
                c.register(new Participant(
                        "A", 15, 0, false, false), 90);

            case "UNKNOWN" -> id = "missing";

            case "NULL" -> id = null;

            default -> throw new IllegalArgumentException(state);
        }

        CourseEnrollment.Status originalStatus =
                c.getStatus(id);

        int originalFailures = c.getFailedAttempts(id);
        long originalDeadline = c.getLockedUntil(id);

        List<String> originalAudit =
                List.copyOf(c.getAuditLog());

        List<String> originalQueue =
                c.getWaitlistSnapshot();

        assertEquals(NOT_PAYABLE, c.pay(id, true, 100));
        assertEquals(NOT_PAYABLE, c.pay(id, false, 101));

        assertEquals(originalStatus, c.getStatus(id));
        assertEquals(originalFailures, c.getFailedAttempts(id));
        assertEquals(originalDeadline, c.getLockedUntil(id));
        assertEquals(originalAudit, c.getAuditLog());
        assertEquals(originalQueue, c.getWaitlistSnapshot());
    }

    // BV23
    @ParameterizedTest
    @CsvSource({
        "9223372036854775791,9223372036854775806",
        "9223372036854775792,9223372036854775807",
        "9223372036854775793,-9223372036854775808"
    })
    void lockDeadlineOverflowBoundary(
            long thirdFailureTime,
            long expectedDeadline) {

        CourseEnrollment c = pendingCourse();

        assertEquals(FAILED, c.pay("A", false, 98));
        assertEquals(FAILED, c.pay("A", false, 99));

        assertEquals(LOCKED,
                c.pay("A", false, thirdFailureTime));

        assertEquals(expectedDeadline,
                c.getLockedUntil("A"));

        assertEquals(3, c.getFailedAttempts("A"));
    }

    @Test
    void overflowedDeadlinePermitsImmediateRetry() {
        CourseEnrollment c = pendingCourse();

        c.pay("A", false, 98);
        c.pay("A", false, 99);

        assertEquals(LOCKED,
                c.pay("A", false, Long.MAX_VALUE));

        assertEquals(Long.MIN_VALUE + 14,
                c.getLockedUntil("A"));

        assertEquals(PAID,
                c.pay("A", true, Long.MAX_VALUE));

        assertEquals(ENROLLED, c.getStatus("A"));
        assertEquals(0, c.getFailedAttempts("A"));
    }
}
