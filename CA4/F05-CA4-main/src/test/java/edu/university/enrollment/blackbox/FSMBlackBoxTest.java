
package edu.university.enrollment.blackbox;

import edu.university.enrollment.CourseEnrollment;
import edu.university.enrollment.Participant;
import edu.university.enrollment.ScholarshipParticipant;

import edu.university.enrollment.CourseEnrollment.Status;
import edu.university.enrollment.CourseEnrollment.RegistrationResult;
import edu.university.enrollment.CourseEnrollment.PaymentResult;
import edu.university.enrollment.CourseEnrollment.CancelResult;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FSMBlackBoxTest {

    private CourseEnrollment course() {
        return new CourseEnrollment(1, 1000, false);
    }

    private Participant participant(String id) {
        return new Participant(id, 25, 0, false, false);
    }

    private void registerPending(CourseEnrollment c, String id) {
        assertEquals(RegistrationResult.PAYMENT_REQUIRED,
                c.register(participant(id), 100));

        assertEquals(Status.PENDING_PAYMENT, c.getStatus(id));
    }

    private void lock(CourseEnrollment c, String id) {
        assertEquals(PaymentResult.FAILED,
                c.pay(id, false, 100));

        assertEquals(PaymentResult.FAILED,
                c.pay(id, false, 101));

        assertEquals(PaymentResult.LOCKED,
                c.pay(id, false, 102));

        assertEquals(Status.LOCKED, c.getStatus(id));
        assertEquals(3, c.getFailedAttempts(id));
        assertEquals(117L, c.getLockedUntil(id));
    }

    private CourseEnrollment setupState(Status state) {
        CourseEnrollment c = course();

        switch (state) {
            case NEW -> {
                assertNull(c.getStatus("A"));
            }

            case PENDING_PAYMENT -> registerPending(c, "A");

            case WAITLISTED -> {
                registerPending(c, "B");

                assertEquals(RegistrationResult.WAITLISTED,
                        c.register(participant("A"), 101));
            }

            case LOCKED -> {
                registerPending(c, "A");
                lock(c, "A");
            }

            case ENROLLED -> {
                registerPending(c, "A");

                assertEquals(PaymentResult.PAID,
                        c.pay("A", true, 101));
            }

            case CANCELLED -> {
                registerPending(c, "A");

                assertEquals(CancelResult.CANCELLED,
                        c.cancel("A"));
            }

            case REJECTED -> {
                assertEquals(RegistrationResult.REJECTED,
                        c.register(new Participant(
                                "A", 15, 0, false, false), 100));
            }
        }

        assertEquals(state == Status.NEW ? null : state,
                c.getStatus("A"));

        return c;
    }

    // T14-T19
    @ParameterizedTest
    @EnumSource(value = Status.class,
            names = {"NEW"},
            mode = EnumSource.Mode.EXCLUDE)
    void duplicateRegistrationPreservesEveryStoredState(
            Status state) {

        CourseEnrollment c = setupState(state);

        long price = c.getPayableAmount("A");
        int failures = c.getFailedAttempts("A");
        long deadline = c.getLockedUntil("A");

        List<String> audit = List.copyOf(c.getAuditLog());
        List<String> queue = c.getWaitlistSnapshot();

        Participant duplicate =
                new Participant(" A ", 15, -1, true, false);

        assertEquals(RegistrationResult.ALREADY_PROCESSED,
                c.register(duplicate, 200));

        assertEquals(state, c.getStatus("A"));
        assertEquals(price, c.getPayableAmount("A"));
        assertEquals(failures, c.getFailedAttempts("A"));
        assertEquals(deadline, c.getLockedUntil("A"));
        assertEquals(audit, c.getAuditLog());
        assertEquals(queue, c.getWaitlistSnapshot());
    }

    // T25-T28
    @ParameterizedTest
    @EnumSource(value = Status.class,
            names = {"NEW", "LOCKED", "CANCELLED", "REJECTED"})
    void invalidCancellationPreservesState(Status state) {

        CourseEnrollment c = setupState(state);

        List<String> audit = List.copyOf(c.getAuditLog());
        List<String> queue = c.getWaitlistSnapshot();

        int failures = c.getFailedAttempts("A");
        long deadline = c.getLockedUntil("A");

        assertEquals(CancelResult.NOT_CANCELLABLE,
                c.cancel("A"));

        assertEquals(state == Status.NEW ? null : state,
                c.getStatus("A"));

        assertEquals(failures, c.getFailedAttempts("A"));
        assertEquals(deadline, c.getLockedUntil("A"));
        assertEquals(audit, c.getAuditLog());
        assertEquals(queue, c.getWaitlistSnapshot());
    }

    // T09: pending cancellation does not promote
    @Test
    void pendingCancellationReleasesSeatWithoutPromotion() {

        CourseEnrollment c = course();

        registerPending(c, "A");

        assertEquals(PaymentResult.FAILED,
                c.pay("A", false, 101));

        assertEquals(RegistrationResult.WAITLISTED,
                c.register(participant("B"), 102));

        assertEquals(CancelResult.CANCELLED, c.cancel("A"));

        assertEquals(Status.CANCELLED, c.getStatus("A"));
        assertEquals(Status.WAITLISTED, c.getStatus("B"));
        assertEquals(1, c.getFailedAttempts("A"));
        assertEquals(950L, c.getPayableAmount("A"));
        assertEquals(List.of("B"), c.getWaitlistSnapshot());

        registerPending(c, "C");

        assertEquals(Status.WAITLISTED, c.getStatus("B"));

        assertEquals(List.of(
                "PAYMENT_REQUIRED:A:950:100",
                "PAYMENT_FAILED:A:1",
                "WAITLISTED:B",
                "CANCELLED:A",
                "PAYMENT_REQUIRED:C:950:100"
        ), c.getAuditLog());
    }

    // T11-T13, WP01-WP03, BV21
    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2})
    void refundQueueSizeBoundary(int queueSize) {

        CourseEnrollment c = course();

        registerPending(c, "A");

        assertEquals(PaymentResult.PAID,
                c.pay("A", true, 101));

        for (int i = 1; i <= queueSize; i++) {
            assertEquals(RegistrationResult.WAITLISTED,
                    c.register(participant("W" + i), 102));
        }

        assertEquals(queueSize, c.getWaitlistSnapshot().size());

        int auditSize = c.getAuditLog().size();

        assertEquals(CancelResult.REFUNDED, c.cancel("A"));
        assertEquals(Status.CANCELLED, c.getStatus("A"));

        assertEquals("REFUNDED:A",
                c.getAuditLog().get(auditSize));

        if (queueSize == 0) {
            assertTrue(c.getWaitlistSnapshot().isEmpty());
            assertEquals(auditSize + 1, c.getAuditLog().size());

            registerPending(c, "B");
        } else {
            assertEquals(Status.PENDING_PAYMENT,
                    c.getStatus("W1"));

            assertEquals(950L, c.getPayableAmount("W1"));

            assertEquals("PROMOTED:W1",
                    c.getAuditLog().get(auditSize + 1));

            assertEquals(auditSize + 2, c.getAuditLog().size());

            assertEquals(queueSize - 1,
                    c.getWaitlistSnapshot().size());

            if (queueSize == 2) {
                assertEquals(Status.WAITLISTED,
                        c.getStatus("W2"));

                assertEquals(List.of("W2"),
                        c.getWaitlistSnapshot());
            }
        }
    }

    // TP01: T06 -> T08 -> T04
    @Test
    void transitionPairLockThenSuccessfulRecovery() {

        CourseEnrollment c = course();

        registerPending(c, "A");
        lock(c, "A");

        assertEquals(RegistrationResult.WAITLISTED,
                c.register(participant("B"), 103));

        assertEquals(PaymentResult.LOCKED,
                c.pay("A", true, 116));

        int auditSize = c.getAuditLog().size();

        assertEquals(PaymentResult.PAID,
                c.pay("A", true, 117));

        assertEquals(Status.ENROLLED, c.getStatus("A"));
        assertEquals(0, c.getFailedAttempts("A"));
        assertEquals(117L, c.getLockedUntil("A"));

        assertEquals(Status.WAITLISTED, c.getStatus("B"));
        assertEquals(List.of("B"), c.getWaitlistSnapshot());

        assertEquals(List.of(
                "UNLOCKED:A",
                "PAYMENT_ACCEPTED:A"
        ), c.getAuditLog().subList(
                auditSize, c.getAuditLog().size()));
    }

    // TP02: T06 -> T08 -> T06
    @Test
    void transitionPairLockThenFailedRecovery() {

        CourseEnrollment c = course();

        registerPending(c, "A");
        lock(c, "A");

        int auditSize = c.getAuditLog().size();

        assertEquals(PaymentResult.LOCKED,
                c.pay("A", false, 117));

        assertEquals(Status.LOCKED, c.getStatus("A"));
        assertEquals(4, c.getFailedAttempts("A"));
        assertEquals(132L, c.getLockedUntil("A"));

        assertEquals(List.of(
                "UNLOCKED:A",
                "PAYMENT_FAILED:A:4",
                "LOCKED:A:132"
        ), c.getAuditLog().subList(
                auditSize, c.getAuditLog().size()));

        assertEquals(PaymentResult.LOCKED,
                c.pay("A", true, 131));

        assertEquals(PaymentResult.PAID,
                c.pay("A", true, 132));

        assertEquals(Status.ENROLLED, c.getStatus("A"));
        assertEquals(0, c.getFailedAttempts("A"));
    }

    // TP03: T13 -> T04
    @Test
    void transitionPairPromotionThenPayment() {

        CourseEnrollment c = course();

        registerPending(c, "A");

        assertEquals(PaymentResult.PAID,
                c.pay("A", true, 101));

        Participant scholarship =
                new ScholarshipParticipant(
                        "B", 35, 1, false, true, 60, false);

        assertEquals(RegistrationResult.WAITLISTED,
                c.register(scholarship, 102));

        assertEquals(300L, c.getPayableAmount("B"));

        assertEquals(CancelResult.REFUNDED, c.cancel("A"));

        assertEquals(Status.PENDING_PAYMENT, c.getStatus("B"));
        assertEquals(300L, c.getPayableAmount("B"));
        assertEquals(0, c.getFailedAttempts("B"));
        assertTrue(c.getWaitlistSnapshot().isEmpty());

        assertEquals(PaymentResult.PAID,
                c.pay("B", true, 103));

        assertEquals(Status.ENROLLED, c.getStatus("B"));

        assertEquals(List.of(
                "PAYMENT_REQUIRED:A:950:100",
                "PAYMENT_ACCEPTED:A",
                "WAITLISTED:B",
                "REFUNDED:A",
                "PROMOTED:B",
                "PAYMENT_ACCEPTED:B"
        ), c.getAuditLog());
    }

    // TP04: T10 -> T12 -> T13
    @Test
    void cancelledWaiterIsSkippedDuringFifoPromotion() {

        CourseEnrollment c = course();

        registerPending(c, "A");

        assertEquals(PaymentResult.PAID,
                c.pay("A", true, 101));

        for (String id : List.of("B", "C", "D")) {
            assertEquals(RegistrationResult.WAITLISTED,
                    c.register(participant(id), 102));
        }

        assertEquals(List.of("B", "C", "D"),
                c.getWaitlistSnapshot());

        assertEquals(CancelResult.CANCELLED, c.cancel("B"));

        assertEquals(Status.CANCELLED, c.getStatus("B"));
        assertEquals(List.of("C", "D"),
                c.getWaitlistSnapshot());

        assertEquals(CancelResult.REFUNDED, c.cancel("A"));

        assertEquals(Status.CANCELLED, c.getStatus("A"));
        assertEquals(Status.CANCELLED, c.getStatus("B"));
        assertEquals(Status.PENDING_PAYMENT, c.getStatus("C"));
        assertEquals(Status.WAITLISTED, c.getStatus("D"));

        assertEquals(List.of("D"), c.getWaitlistSnapshot());

        assertEquals(PaymentResult.PAID,
                c.pay("C", true, 103));

        assertEquals(CancelResult.REFUNDED, c.cancel("C"));

        assertEquals(Status.PENDING_PAYMENT, c.getStatus("D"));
        assertTrue(c.getWaitlistSnapshot().isEmpty());
        assertFalse(c.getAuditLog().contains("PROMOTED:B"));
    }

    // RL01-RL03
    @Test
    void lookupUsesExactStoredKey() {

        CourseEnrollment c = course();

        registerPending(c, "A");

        assertEquals(Status.PENDING_PAYMENT, c.getStatus("A"));
        assertEquals(950L, c.getPayableAmount("A"));

        List<String> audit = List.copyOf(c.getAuditLog());

        for (String id : new String[]{"missing", " A ", null}) {
            assertNull(c.getStatus(id));
            assertEquals(0, c.getFailedAttempts(id));
            assertEquals(0L, c.getLockedUntil(id));

            assertThrows(IllegalArgumentException.class,
                    () -> c.getPayableAmount(id));

            assertEquals(PaymentResult.NOT_PAYABLE,
                    c.pay(id, true, 200));

            assertEquals(CancelResult.NOT_CANCELLABLE,
                    c.cancel(id));
        }

        assertEquals(audit, c.getAuditLog());
    }

    @Test
    void queriesAndPricingDoNotUnlockParticipant() {

        CourseEnrollment c = course();

        registerPending(c, "A");
        lock(c, "A");

        List<String> audit = List.copyOf(c.getAuditLog());

        assertEquals(950L,
                c.calculatePayableAmount(participant("B")));

        assertEquals(Status.LOCKED, c.getStatus("A"));
        assertEquals(3, c.getFailedAttempts("A"));
        assertEquals(117L, c.getLockedUntil("A"));
        assertEquals(audit, c.getAuditLog());
        assertNull(c.getStatus("B"));
    }
}
