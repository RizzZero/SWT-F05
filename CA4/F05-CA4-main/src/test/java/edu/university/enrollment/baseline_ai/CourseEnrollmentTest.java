package edu.university.enrollment.baseline_ai;

import edu.university.enrollment.CourseEnrollment;
import edu.university.enrollment.CourseEnrollment.CancelResult;
import edu.university.enrollment.CourseEnrollment.PaymentResult;
import edu.university.enrollment.CourseEnrollment.RegistrationResult;
import edu.university.enrollment.CourseEnrollment.Status;
import edu.university.enrollment.Participant;
import edu.university.enrollment.ScholarshipParticipant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CourseEnrollmentTest {
    private static final long START = 100L;
    private CourseEnrollment course;

    @BeforeEach
    void setUp() {
        course = new CourseEnrollment(1, 1_000L, false);
    }

    @ParameterizedTest
    @CsvSource({"-1, 1000", "0, 1000", "1, -1"})
    void rejectsInvalidCourseConfiguration(int capacity, long basePrice) {
        assertThrows(IllegalArgumentException.class,
                () -> new CourseEnrollment(capacity, basePrice, false));
    }

    @ParameterizedTest
    @CsvSource({"1, 0", "2, 1", "2147483647, 9223372036854775807"})
    void acceptsValidCourseConfiguration(int capacity, long basePrice) {
        CourseEnrollment configured = new CourseEnrollment(capacity, basePrice, true);

        assertAll(
                () -> assertEquals(capacity, configured.getCapacity()),
                () -> assertTrue(configured.getWaitlistSnapshot().isEmpty()),
                () -> assertTrue(configured.getAuditLog().isEmpty()));
    }

    @Test
    void rejectsNullParticipantWithoutChangingState() {
        assertThrows(NullPointerException.class, () -> course.register(null, START));
        assertThrows(NullPointerException.class, () -> course.calculatePayableAmount(null));
        assertTrue(course.getAuditLog().isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"15, false", "16, true", "17, true", "99, true", "100, true", "101, false"})
    void enforcesInclusiveAgeLimits(int age, boolean eligible) {
        Participant participant = new Participant("p", age, 0, false, false);
        if (eligible) {
            assertPaymentRequired(course, participant, 950L, START);
        } else {
            assertRejected(course, participant, "AGE_OUT_OF_RANGE");
        }
    }

    @ParameterizedTest
    @MethodSource("blankIds")
    void rejectsEmptyAndWhitespaceOnlyIds(String id) {
        assertRejected(course, new Participant(id, 25, 0, false, false), "EMPTY_ID");
    }

    private static Stream<String> blankIds() {
        return Stream.of("", " \t\n", "\u2003");
    }

    @Test
    void rejectsBlacklistedParticipantsEvenWhenCourseIsFull() {
        assertPaymentRequired(course, regular("active"), 950L, START);
        assertRejected(course, new Participant("blocked", 25, 0, true, true), "BLACKLISTED");
        assertTrue(course.getWaitlistSnapshot().isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"-1, -1", "0, 950", "1, 850"})
    void validatesHistoryAndStoresPriceForValidHistory(int completedCourses, long amount) {
        Participant participant = new Participant("p", 25, completedCourses, false, false);
        if (completedCourses < 0) {
            assertRejected(course, participant, "INVALID_HISTORY");
        } else {
            assertPaymentRequired(course, participant, amount, START);
        }
    }

    @Test
    void reportsTheFirstValidationFailureAndKeepsRejectedIdProcessed() {
        CourseEnrollment advanced = new CourseEnrollment(1, 1_000L, true);
        assertRejected(advanced, new Participant(" ", 15, -1, true, false), "EMPTY_ID");
        assertRejected(advanced, new Participant("p", 15, -1, true, false), "AGE_OUT_OF_RANGE");
        assertRejected(advanced, new Participant("b", 25, -1, true, false), "BLACKLISTED");
        assertRejected(advanced, new Participant("h", 25, -1, false, false), "INVALID_HISTORY");
        assertRejected(advanced, new ScholarshipParticipant("s", 25, 0, false, false, -1, false),
                "PREREQUISITE");

        List<String> auditBefore = List.copyOf(advanced.getAuditLog());
        Participant corrected = new Participant(" p ", 25, 0, false, true);
        assertEquals(RegistrationResult.ALREADY_PROCESSED, advanced.register(corrected, START));
        assertEquals(Status.REJECTED, advanced.getStatus("p"));
        assertEquals(auditBefore, advanced.getAuditLog());
        assertPaymentRequired(advanced, new Participant("fresh", 25, 0, false, true), 950L, START);
    }

    @Test
    void enforcesAdvancedPrerequisiteWithPlacementOrScholarshipWaiver() {
        CourseEnrollment advanced = new CourseEnrollment(3, 1_000L, true);
        assertRejected(advanced, regular("regular-fail"), "PREREQUISITE");
        assertRejected(advanced, new ScholarshipParticipant("scholar-fail", 25, 0, false, false, 40, false),
                "PREREQUISITE");
        assertPaymentRequired(advanced, new Participant("regular-pass", 25, 0, false, true), 950L, START);
        assertPaymentRequired(advanced,
                new ScholarshipParticipant("waived", 25, 0, false, false, 40, true), 600L, START);
        assertPaymentRequired(advanced,
                new ScholarshipParticipant("scholar-pass", 25, 0, false, true, 40, false), 600L, START);
    }

    @ParameterizedTest
    @CsvSource({"-1, -1", "0, 950", "1, 950", "99, 10", "100, 0", "101, -1"})
    void enforcesInclusiveScholarshipLimits(int percent, long amount) {
        Participant participant = new ScholarshipParticipant("scholar", 25, 0, false, false, percent, false);
        if (amount < 0) {
            assertRejected(course, participant, "INVALID_SCHOLARSHIP");
        } else {
            assertPaymentRequired(course, participant, amount, START);
        }
    }

    @ParameterizedTest
    @CsvSource({
            "29, 1, true, 750", "30, 1, true, 750", "31, 1, true, 850",
            "30, 0, true, 950", "30, 1, false, 850"
    })
    void appliesLoyaltyDiscountToRegularParticipantsOnlyWhenEligible(
            int age, int completedCourses, boolean passed, long expectedAmount) {
        Participant participant = new Participant("p", age, completedCourses, false, passed);
        assertEquals(expectedAmount, course.calculatePayableAmount(participant));
        assertNull(course.getStatus("p"));
        assertTrue(course.getAuditLog().isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"4, 750", "40, 500", "89, 10", "90, 0", "91, 0", "100, 0"})
    void appliesScholarshipLoyaltyAtOlderAgesAndCapsDiscount(int percent, long expectedAmount) {
        Participant participant = new ScholarshipParticipant("scholar", 31, 1, false, true, percent, false);
        assertPaymentRequired(course, participant, expectedAmount, START);
    }

    @Test
    void directPricingUsesRawInputsWithoutEnrollmentValidation() {
        Participant invalid = new ScholarshipParticipant("scholar", 25, 0, false, false, 101, false);
        assertEquals(0L, course.calculatePayableAmount(invalid));
        assertNull(course.getStatus("scholar"));
        assertTrue(course.getAuditLog().isEmpty());
        assertRejected(course, invalid, "INVALID_SCHOLARSHIP");
    }

    @ParameterizedTest
    @CsvSource({"0, 0", "1, 1", "19, 19", "20, 19", "21, 20", "101, 96"})
    void roundsDiscountDownUsingIntegerArithmetic(long basePrice, long expectedAmount) {
        CourseEnrollment priced = new CourseEnrollment(1, basePrice, false);
        assertEquals(expectedAmount, priced.calculatePayableAmount(regular("p")));
    }

    @Test
    void characterizesPriceOverflowAtLargestAcceptedBasePrice() {
        CourseEnrollment priced = new CourseEnrollment(1, Long.MAX_VALUE, false);
        Participant fullScholarship = new ScholarshipParticipant("p", 25, 0, false, false, 100, false);
        assertPaymentRequired(priced, fullScholarship, Long.MIN_VALUE, START);
    }

    @Test
    void zeroAmountStillRequiresAnAcceptedPayment() {
        CourseEnrollment free = new CourseEnrollment(1, 0L, false);
        assertPaymentRequired(free, regular("p"), 0L, -1L);
        assertEquals(PaymentResult.PAID, free.pay("p", true, 0L));
        assertEquals(Status.ENROLLED, free.getStatus("p"));
        assertEquals(List.of("PAYMENT_REQUIRED:p:0:-1", "PAYMENT_ACCEPTED:p"), free.getAuditLog());
    }

    @Test
    void usesNormalizedCaseSensitiveIdsAndIgnoresDuplicateRegistrations() {
        assertPaymentRequired(course, regular(" AbC "), 950L, START);
        Participant duplicate = new Participant("AbC", 15, 1, true, false);
        assertEquals(RegistrationResult.ALREADY_PROCESSED, course.register(duplicate, START + 1));
        assertEquals(Status.PENDING_PAYMENT, course.getStatus("AbC"));
        assertNull(course.getStatus(" AbC "));
        assertEquals(PaymentResult.NOT_PAYABLE, course.pay(" AbC ", true, START));
        assertEquals(CancelResult.NOT_CANCELLABLE, course.cancel(" AbC "));
        assertEquals(950L, course.getPayableAmount("AbC"));
        assertEquals(List.of("PAYMENT_REQUIRED:AbC:950:100"), course.getAuditLog());
        assertEquals(RegistrationResult.WAITLISTED, course.register(regular("abc"), START));
        assertEquals(RegistrationResult.ALREADY_PROCESSED, course.register(regular(" abc "), START));
        assertEquals(List.of("abc"), course.getWaitlistSnapshot());
    }

    @Test
    void fillsMultipleSeatsAndWaitlistsAtCapacity() {
        CourseEnrollment twoSeats = new CourseEnrollment(2, 1_000L, false);
        assertPaymentRequired(twoSeats, regular("first"), 950L, START);
        assertEquals(PaymentResult.PAID, twoSeats.pay("first", true, START));
        assertPaymentRequired(twoSeats, regular("second"), 950L, START);
        assertEquals(RegistrationResult.WAITLISTED, twoSeats.register(regular("third"), START));
        assertEquals(Status.WAITLISTED, twoSeats.getStatus("third"));
        assertEquals(List.of("third"), twoSeats.getWaitlistSnapshot());
    }

    @Test
    void acceptsPaymentAfterTwoFailuresAndResetsAttemptCounter() {
        assertPaymentRequired(course, regular("p"), 950L, START);
        assertEquals(PaymentResult.FAILED, course.pay("p", false, 101L));
        assertEquals(1, course.getFailedAttempts("p"));
        assertEquals(PaymentResult.FAILED, course.pay("p", false, 102L));
        assertEquals(2, course.getFailedAttempts("p"));
        assertEquals(Status.PENDING_PAYMENT, course.getStatus("p"));
        assertEquals(PaymentResult.PAID, course.pay("p", true, 103L));
        assertEquals(Status.ENROLLED, course.getStatus("p"));
        assertEquals(0, course.getFailedAttempts("p"));
        assertEquals(0L, course.getLockedUntil("p"));
        assertEquals(PaymentResult.NOT_PAYABLE, course.pay("p", true, 104L));
        assertEquals(RegistrationResult.ALREADY_PROCESSED, course.register(regular("p"), 104L));
        assertEquals(List.of("PAYMENT_REQUIRED:p:950:100", "PAYMENT_FAILED:p:1",
                "PAYMENT_FAILED:p:2", "PAYMENT_ACCEPTED:p"), course.getAuditLog());
    }

    @ParameterizedTest
    @ValueSource(longs = {117L, 118L})
    void unlocksOnlyWhenPayIsCalledAtOrAfterTheDeadline(long paymentTime) {
        lockParticipant();
        List<String> auditBefore = List.copyOf(course.getAuditLog());
        assertEquals(PaymentResult.LOCKED, course.pay("p", true, 116L));
        assertEquals(PaymentResult.LOCKED, course.pay("p", false, 116L));
        assertEquals(3, course.getFailedAttempts("p"));
        assertEquals(117L, course.getLockedUntil("p"));
        assertEquals(auditBefore, course.getAuditLog());

        assertEquals(RegistrationResult.WAITLISTED, course.register(regular("queued"), paymentTime));
        assertEquals(Status.LOCKED, course.getStatus("p"));
        assertEquals(CancelResult.NOT_CANCELLABLE, course.cancel("p"));
        assertEquals(RegistrationResult.ALREADY_PROCESSED, course.register(regular("p"), paymentTime));
        assertEquals(PaymentResult.PAID, course.pay("p", true, paymentTime));
        assertEquals(Status.ENROLLED, course.getStatus("p"));
        assertEquals(0, course.getFailedAttempts("p"));
        assertEquals(117L, course.getLockedUntil("p"));
        assertEquals(List.of("PAYMENT_REQUIRED:p:950:100", "PAYMENT_FAILED:p:1",
                "PAYMENT_FAILED:p:2", "PAYMENT_FAILED:p:3", "LOCKED:p:117", "WAITLISTED:queued",
                "UNLOCKED:p", "PAYMENT_ACCEPTED:p"), course.getAuditLog());
    }

    @Test
    void failedPaymentAtUnlockImmediatelyRelocksWithRetainedAttemptCount() {
        lockParticipant();

        assertEquals(PaymentResult.LOCKED, course.pay("p", false, 117L));
        assertEquals(Status.LOCKED, course.getStatus("p"));
        assertEquals(4, course.getFailedAttempts("p"));
        assertEquals(132L, course.getLockedUntil("p"));
        assertEquals(PaymentResult.LOCKED, course.pay("p", true, 131L));
        assertEquals(PaymentResult.PAID, course.pay("p", true, 132L));
        assertEquals(Status.ENROLLED, course.getStatus("p"));
        assertEquals(0, course.getFailedAttempts("p"));
        assertEquals(List.of("PAYMENT_REQUIRED:p:950:100", "PAYMENT_FAILED:p:1",
                "PAYMENT_FAILED:p:2", "PAYMENT_FAILED:p:3", "LOCKED:p:117", "UNLOCKED:p",
                "PAYMENT_FAILED:p:4", "LOCKED:p:132", "UNLOCKED:p", "PAYMENT_ACCEPTED:p"),
                course.getAuditLog());
    }

    @Test
    void characterizesLockDeadlineOverflowAtLargestEpochMinute() {
        assertPaymentRequired(course, regular("p"), 950L, START);
        assertEquals(PaymentResult.FAILED, course.pay("p", false, Long.MAX_VALUE));
        assertEquals(PaymentResult.FAILED, course.pay("p", false, Long.MAX_VALUE));
        assertEquals(PaymentResult.LOCKED, course.pay("p", false, Long.MAX_VALUE));
        assertEquals(Long.MIN_VALUE + 14, course.getLockedUntil("p"));
        assertEquals(PaymentResult.PAID, course.pay("p", true, Long.MAX_VALUE));
        assertEquals(Status.ENROLLED, course.getStatus("p"));
    }

    @Test
    void cancellingPendingPaymentFreesSeatWithoutPromotingWaitlist() {
        assertPaymentRequired(course, regular("active"), 950L, START);
        assertEquals(PaymentResult.FAILED, course.pay("active", false, START));
        assertEquals(RegistrationResult.WAITLISTED, course.register(regular("queued"), START));

        assertEquals(CancelResult.CANCELLED, course.cancel("active"));
        assertEquals(Status.CANCELLED, course.getStatus("active"));
        assertEquals(1, course.getFailedAttempts("active"));
        assertEquals(950L, course.getPayableAmount("active"));
        assertEquals(Status.WAITLISTED, course.getStatus("queued"));
        assertEquals(List.of("queued"), course.getWaitlistSnapshot());
        assertEquals(RegistrationResult.ALREADY_PROCESSED, course.register(regular("active"), START));
        assertPaymentRequired(course, regular("new"), 950L, 101L);
        assertEquals(List.of("PAYMENT_REQUIRED:active:950:100", "PAYMENT_FAILED:active:1",
                "WAITLISTED:queued", "CANCELLED:active", "PAYMENT_REQUIRED:new:950:101"),
                course.getAuditLog());
    }

    @Test
    void enrolledCancellationsRefundAndPromoteOneParticipantInFifoOrder() {
        assertPaymentRequired(course, regular("active"), 950L, START);
        assertEquals(PaymentResult.PAID, course.pay("active", true, START));
        assertEquals(RegistrationResult.WAITLISTED, course.register(regular("removed"), START));
        Participant first = new ScholarshipParticipant("first", 31, 1, false, true, 40, false);
        assertEquals(RegistrationResult.WAITLISTED, course.register(first, START));
        assertEquals(RegistrationResult.WAITLISTED, course.register(regular("second"), START));
        assertEquals(500L, course.getPayableAmount("first"));

        assertEquals(CancelResult.CANCELLED, course.cancel("removed"));
        assertEquals(Status.CANCELLED, course.getStatus("removed"));
        assertEquals(List.of("first", "second"), course.getWaitlistSnapshot());
        assertEquals(CancelResult.REFUNDED, course.cancel("active"));
        assertEquals(Status.CANCELLED, course.getStatus("active"));
        assertEquals(Status.PENDING_PAYMENT, course.getStatus("first"));
        assertEquals(500L, course.getPayableAmount("first"));
        assertEquals(0, course.getFailedAttempts("first"));
        assertEquals(Status.WAITLISTED, course.getStatus("second"));
        assertEquals(List.of("second"), course.getWaitlistSnapshot());

        assertEquals(PaymentResult.PAID, course.pay("first", true, 102L));
        assertEquals(CancelResult.REFUNDED, course.cancel("first"));
        assertEquals(Status.CANCELLED, course.getStatus("first"));
        assertEquals(Status.PENDING_PAYMENT, course.getStatus("second"));
        assertTrue(course.getWaitlistSnapshot().isEmpty());
        assertEquals(List.of("PAYMENT_REQUIRED:active:950:100", "PAYMENT_ACCEPTED:active",
                "WAITLISTED:removed", "WAITLISTED:first", "WAITLISTED:second", "CANCELLED:removed",
                "REFUNDED:active", "PROMOTED:first", "PAYMENT_ACCEPTED:first", "REFUNDED:first",
                "PROMOTED:second"), course.getAuditLog());
    }

    @Test
    void refundWithEmptyWaitlistReleasesTheSeat() {
        assertPaymentRequired(course, regular("p"), 950L, START);
        assertEquals(PaymentResult.PAID, course.pay("p", true, START));
        assertEquals(CancelResult.REFUNDED, course.cancel("p"));
        assertEquals(Status.CANCELLED, course.getStatus("p"));
        assertTrue(course.getWaitlistSnapshot().isEmpty());
        assertEquals(List.of("PAYMENT_REQUIRED:p:950:100", "PAYMENT_ACCEPTED:p", "REFUNDED:p"),
                course.getAuditLog());
        assertPaymentRequired(course, regular("replacement"), 950L, START);
    }

    @Test
    void unknownAndNullIdQueriesReturnDefaults() {
        for (String id : new String[] {"missing", null}) {
            assertAll(
                    () -> assertNull(course.getStatus(id)),
                    () -> assertEquals(0, course.getFailedAttempts(id)),
                    () -> assertEquals(0L, course.getLockedUntil(id)),
                    () -> assertThrows(IllegalArgumentException.class, () -> course.getPayableAmount(id)),
                    () -> assertEquals(PaymentResult.NOT_PAYABLE, course.pay(id, true, START)),
                    () -> assertEquals(CancelResult.NOT_CANCELLABLE, course.cancel(id)));
        }
        assertTrue(course.getAuditLog().isEmpty());
    }

    @Test
    void rejectsPaymentForWaitlistedRejectedAndCancelledRecordsWithoutAudit() {
        assertPaymentRequired(course, regular("active"), 950L, START);
        assertEquals(RegistrationResult.WAITLISTED, course.register(regular("queued"), START));
        assertRejected(course, new Participant("rejected", 15, 0, false, false), "AGE_OUT_OF_RANGE");
        assertEquals(CancelResult.CANCELLED, course.cancel("active"));
        List<String> auditBefore = List.copyOf(course.getAuditLog());

        assertEquals(PaymentResult.NOT_PAYABLE, course.pay("queued", true, START));
        assertEquals(PaymentResult.NOT_PAYABLE, course.pay("rejected", false, START));
        assertEquals(PaymentResult.NOT_PAYABLE, course.pay("active", true, START));
        assertEquals(CancelResult.NOT_CANCELLABLE, course.cancel("rejected"));
        assertEquals(CancelResult.NOT_CANCELLABLE, course.cancel("active"));
        assertEquals(Status.WAITLISTED, course.getStatus("queued"));
        assertEquals(Status.REJECTED, course.getStatus("rejected"));
        assertEquals(Status.CANCELLED, course.getStatus("active"));
        assertEquals(auditBefore, course.getAuditLog());
    }

    @Test
    void exposesAnImmutableWaitlistSnapshotAndUnmodifiableLiveAuditLog() {
        assertPaymentRequired(course, regular("active"), 950L, START);
        assertEquals(RegistrationResult.WAITLISTED, course.register(regular("queued"), START));
        List<String> snapshot = course.getWaitlistSnapshot();
        List<String> audit = course.getAuditLog();

        assertThrows(UnsupportedOperationException.class, () -> snapshot.add("intruder"));
        assertThrows(UnsupportedOperationException.class, () -> audit.clear());
        assertEquals(CancelResult.CANCELLED, course.cancel("queued"));
        assertEquals(List.of("queued"), snapshot);
        assertTrue(course.getWaitlistSnapshot().isEmpty());
        assertEquals(List.of("PAYMENT_REQUIRED:active:950:100", "WAITLISTED:queued", "CANCELLED:queued"),
                audit);
    }

    private void lockParticipant() {
        assertPaymentRequired(course, regular("p"), 950L, START);
        assertEquals(PaymentResult.FAILED, course.pay("p", false, 100L));
        assertEquals(PaymentResult.FAILED, course.pay("p", false, 101L));
        assertEquals(PaymentResult.LOCKED, course.pay("p", false, 102L));
        assertEquals(Status.LOCKED, course.getStatus("p"));
        assertEquals(3, course.getFailedAttempts("p"));
        assertEquals(117L, course.getLockedUntil("p"));
    }

    private static Participant regular(String id) {
        return new Participant(id, 25, 0, false, false);
    }

    private static void assertPaymentRequired(
            CourseEnrollment enrollment, Participant participant, long amount, long now) {
        assertEquals(RegistrationResult.PAYMENT_REQUIRED, enrollment.register(participant, now));
        String id = participant.getId();
        List<String> audit = enrollment.getAuditLog();
        assertAll(
                () -> assertEquals(Status.PENDING_PAYMENT, enrollment.getStatus(id)),
                () -> assertEquals(amount, enrollment.getPayableAmount(id)),
                () -> assertEquals("PAYMENT_REQUIRED:" + id + ":" + amount + ":" + now,
                        audit.get(audit.size() - 1)));
    }

    private static void assertRejected(CourseEnrollment enrollment, Participant participant, String reason) {
        assertEquals(RegistrationResult.REJECTED, enrollment.register(participant, START));
        String id = participant.getId();
        List<String> audit = enrollment.getAuditLog();
        assertAll(
                () -> assertEquals(Status.REJECTED, enrollment.getStatus(id)),
                () -> assertEquals(0L, enrollment.getPayableAmount(id)),
                () -> assertEquals("REJECTED:" + id + ":" + reason, audit.get(audit.size() - 1)));
    }
}
