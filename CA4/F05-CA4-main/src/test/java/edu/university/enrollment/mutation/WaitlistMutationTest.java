
package edu.university.enrollment.mutation;

import edu.university.enrollment.CourseEnrollment;
import edu.university.enrollment.Participant;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WaitlistMutationTest {

    private static final long NOW = 100L;

    /*
     * Deliberately inconsistent identifier behavior.
     *
     * getId() calls during waitlisted registration:
     * 1. Duplicate detection
     * 2. Participant validation
     * 3. Record insertion
     * 4. Waitlist insertion
     * 5. Audit logging
     */
    private static final class InconsistentIdParticipant
            extends Participant {

        private final String queueId;
        private int calls;

        InconsistentIdParticipant(
                String recordId, String queueId) {

            super(recordId, 25, 0, false, true);
            this.queueId = queueId;
        }

        @Override
        public String getId() {
            calls++;

            if (calls == 4) {
                return queueId;
            }

            return super.getId();
        }
    }

    private CourseEnrollment createFullCourse() {

        CourseEnrollment course =
                new CourseEnrollment(1, 1000L, false);

        Participant enrolled =
                new Participant("A", 25, 0, false, true);

        assertEquals(
                CourseEnrollment.RegistrationResult.PAYMENT_REQUIRED,
                course.register(enrolled, NOW));

        assertEquals(
                CourseEnrollment.PaymentResult.PAID,
                course.pay("A", true, NOW));

        return course;
    }

    // M2: Remove the null check at line 147.
    @Test
    void M2_missingRecordMustBeSkipped() {

        CourseEnrollment course = createFullCourse();

        Participant inconsistent =
                new InconsistentIdParticipant("B", "MISSING");

        assertEquals(
                CourseEnrollment.RegistrationResult.WAITLISTED,
                course.register(inconsistent, NOW));

        Participant validWaiter =
                new Participant("C", 25, 0, false, true);

        assertEquals(
                CourseEnrollment.RegistrationResult.WAITLISTED,
                course.register(validWaiter, NOW));

        // Establish the infection condition.
        assertEquals(
                List.of("MISSING", "C"),
                course.getWaitlistSnapshot());

        assertNull(course.getStatus("MISSING"));

        // The original implementation skips the missing record.
        CourseEnrollment.CancelResult result =
                assertDoesNotThrow(() -> course.cancel("A"));

        assertAll(
                () -> assertEquals(
                        CourseEnrollment.CancelResult.REFUNDED,
                        result),

                () -> assertEquals(
                        CourseEnrollment.Status.CANCELLED,
                        course.getStatus("A")),

                () -> assertEquals(
                        CourseEnrollment.Status.PENDING_PAYMENT,
                        course.getStatus("C")),

                () -> assertEquals(
                        CourseEnrollment.Status.WAITLISTED,
                        course.getStatus("B")),

                () -> assertTrue(
                        course.getWaitlistSnapshot().isEmpty()),

                () -> assertTrue(
                        course.getAuditLog().contains("PROMOTED:C")),

                () -> assertFalse(
                        course.getAuditLog().contains(
                                "PROMOTED:MISSING"))
        );
    }

    // M3: Remove the WAITLISTED status check at line 147.
    @Test
    void M3_rejectedRecordMustNotBePromoted() {

        CourseEnrollment course = createFullCourse();

        Participant rejected =
                new Participant("R", 15, 0, false, true);

        assertEquals(
                CourseEnrollment.RegistrationResult.REJECTED,
                course.register(rejected, NOW));

        Participant inconsistent =
                new InconsistentIdParticipant("B", "R");

        assertEquals(
                CourseEnrollment.RegistrationResult.WAITLISTED,
                course.register(inconsistent, NOW));

        Participant validWaiter =
                new Participant("C", 25, 0, false, true);

        assertEquals(
                CourseEnrollment.RegistrationResult.WAITLISTED,
                course.register(validWaiter, NOW));

        // Establish the infection condition.
        assertEquals(
                List.of("R", "C"),
                course.getWaitlistSnapshot());

        assertEquals(
                CourseEnrollment.Status.REJECTED,
                course.getStatus("R"));

        assertEquals(
                CourseEnrollment.CancelResult.REFUNDED,
                course.cancel("A"));

        assertAll(
                () -> assertEquals(
                        CourseEnrollment.Status.CANCELLED,
                        course.getStatus("A")),

                () -> assertEquals(
                        CourseEnrollment.Status.REJECTED,
                        course.getStatus("R")),

                () -> assertEquals(
                        CourseEnrollment.Status.PENDING_PAYMENT,
                        course.getStatus("C")),

                () -> assertEquals(
                        CourseEnrollment.Status.WAITLISTED,
                        course.getStatus("B")),

                () -> assertTrue(
                        course.getWaitlistSnapshot().isEmpty()),

                () -> assertFalse(
                        course.getAuditLog().contains("PROMOTED:R")),

                () -> assertTrue(
                        course.getAuditLog().contains("PROMOTED:C"))
        );
    }
}
