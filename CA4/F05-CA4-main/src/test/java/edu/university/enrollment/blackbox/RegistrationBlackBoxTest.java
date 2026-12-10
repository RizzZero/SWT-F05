
package edu.university.enrollment.blackbox;

import edu.university.enrollment.CourseEnrollment;
import edu.university.enrollment.Participant;
import edu.university.enrollment.ScholarshipParticipant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;
import static edu.university.enrollment.CourseEnrollment.RegistrationResult.*;
import static edu.university.enrollment.CourseEnrollment.Status.PENDING_PAYMENT;

class RegistrationBlackBoxTest {

    private CourseEnrollment course() {
        return new CourseEnrollment(2, 1000, false);
    }

    private Participant validParticipant(String id) {
        return new Participant(id, 25, 0, false, false);
    }

    private void assertRejected(
            CourseEnrollment course,
            Participant participant,
            String reason) {

        assertEquals(REJECTED,
                course.register(participant, 100));

        assertEquals(CourseEnrollment.Status.REJECTED,
                course.getStatus(participant.getId()));

        assertEquals(0L,
                course.getPayableAmount(participant.getId()));

        assertEquals(
                "REJECTED:" + participant.getId() + ":" + reason,
                course.getAuditLog().get(0));
    }

    // EP01-EP02, BV01
    @ParameterizedTest
    @CsvSource({"0,false", "1,true", "2,true"})
    void capacityBoundary(int capacity, boolean valid) {
        if (valid) {
            CourseEnrollment c =
                    new CourseEnrollment(capacity, 1000, false);

            assertEquals(capacity, c.getCapacity());
        } else {
            assertThrows(IllegalArgumentException.class,
                    () -> new CourseEnrollment(capacity, 1000, false));
        }
    }

    // EP03-EP05, BV02
    @ParameterizedTest
    @CsvSource({"-1,false", "0,true", "1,true"})
    void basePriceBoundary(long price, boolean valid) {
        if (valid) {
            assertDoesNotThrow(
                    () -> new CourseEnrollment(2, price, false));
        } else {
            assertThrows(IllegalArgumentException.class,
                    () -> new CourseEnrollment(2, price, false));
        }
    }

    // EP06
    @Test
    void nullParticipantIsRejectedByPublicMethods() {
        CourseEnrollment c = course();

        assertThrows(NullPointerException.class,
                () -> c.register(null, 100));

        assertThrows(NullPointerException.class,
                () -> c.calculatePayableAmount((Participant) null));

        assertTrue(c.getAuditLog().isEmpty());
    }

    // EP08
    @Test
    void nullIdIsInvalidAtConstruction() {
        assertThrows(NullPointerException.class,
                () -> new Participant(null, 25, 0, false, false));

        assertThrows(NullPointerException.class,
                () -> new ScholarshipParticipant(
                        null, 25, 0, false, false, 20, false));
    }

    // EP09-EP10, BV03
    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\t", "\u2003"})
    void blankIdsAreRejected(String id) {
        assertRejected(course(), validParticipant(id), "EMPTY_ID");
    }

    // EP07, EP11, BV03
    @ParameterizedTest
    @ValueSource(strings = {"A", "AB"})
    void nonblankIdLengthBoundary(String id) {
        CourseEnrollment c = course();

        assertEquals(PAYMENT_REQUIRED,
                c.register(validParticipant(id), 100));

        assertEquals(PENDING_PAYMENT, c.getStatus(id));
    }

    // EP12-EP13
    @Test
    void normalizedDuplicateAndCaseSensitiveIds() {
        CourseEnrollment c = course();

        assertEquals(PAYMENT_REQUIRED,
                c.register(validParticipant("P1"), 100));

        int auditSize = c.getAuditLog().size();

        assertEquals(ALREADY_PROCESSED,
                c.register(validParticipant(" P1 "), 101));

        assertEquals(auditSize, c.getAuditLog().size());

        assertEquals(PAYMENT_REQUIRED,
                c.register(validParticipant("p1"), 102));

        assertEquals(PENDING_PAYMENT, c.getStatus("P1"));
        assertEquals(PENDING_PAYMENT, c.getStatus("p1"));
    }

    // EP14-EP16, BV04-BV05
    @ParameterizedTest
    @CsvSource({
        "15,false",
        "16,true",
        "17,true",
        "99,true",
        "100,true",
        "101,false"
    })
    void registrationAgeBoundaries(int age, boolean valid) {
        CourseEnrollment c = course();

        Participant p =
                new Participant("A", age, 0, false, false);

        if (valid) {
            assertEquals(PAYMENT_REQUIRED, c.register(p, 100));
            assertEquals(PENDING_PAYMENT, c.getStatus("A"));
        } else {
            assertRejected(c, p, "AGE_OUT_OF_RANGE");
        }
    }

    // EP17-EP18
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void blacklistPartitions(boolean blacklisted) {
        CourseEnrollment c = course();

        Participant p =
                new Participant("A", 25, 0, blacklisted, false);

        if (blacklisted) {
            assertRejected(c, p, "BLACKLISTED");
        } else {
            assertEquals(PAYMENT_REQUIRED, c.register(p, 100));
            assertEquals(PENDING_PAYMENT, c.getStatus("A"));
        }
    }

    // EP19-EP21, BV06-BV07
    @ParameterizedTest
    @CsvSource({
        "-1,-1",
        "0,950",
        "1,850",
        "2,850"
    })
    void completedCourseBoundaries(int history, long expected) {
        CourseEnrollment c = course();

        Participant p =
                new Participant("A", 25, history, false, false);

        if (history < 0) {
            assertRejected(c, p, "INVALID_HISTORY");
        } else {
            assertEquals(PAYMENT_REQUIRED, c.register(p, 100));
            assertEquals(expected, c.getPayableAmount("A"));
        }
    }

    // EP22-EP24, BV08-BV09
    @ParameterizedTest
    @CsvSource({
        "-1,false",
        "0,true",
        "1,true",
        "99,true",
        "100,true",
        "101,false"
    })
    void scholarshipRegistrationBoundaries(
            int percent, boolean valid) {

        CourseEnrollment c = course();

        Participant p = new ScholarshipParticipant(
                "S", 25, 0, false, false, percent, false);

        if (valid) {
            assertEquals(PAYMENT_REQUIRED, c.register(p, 100));

            long expected =
                    1000L - 10L * Math.max(5, percent);

            assertEquals(expected, c.getPayableAmount("S"));
        } else {
            assertRejected(c, p, "INVALID_SCHOLARSHIP");
        }
    }

    // RP01-RP03
    @ParameterizedTest
    @CsvSource({
        "false,false,true",
        "false,true,true",
        "true,false,false",
        "true,true,true"
    })
    void regularPrerequisitePartitions(
            boolean advanced,
            boolean placement,
            boolean eligible) {

        CourseEnrollment c =
                new CourseEnrollment(2, 1000, advanced);

        Participant p =
                new Participant("R", 25, 0, false, placement);

        if (eligible) {
            assertEquals(PAYMENT_REQUIRED, c.register(p, 100));
        } else {
            assertRejected(c, p, "PREREQUISITE");
        }
    }

    // SP01-SP05
    @ParameterizedTest
    @CsvSource({
        "false,false,false,true",
        "false,false,true,true",
        "false,true,false,true",
        "false,true,true,true",
        "true,false,false,false",
        "true,true,false,true",
        "true,false,true,true",
        "true,true,true,true"
    })
    void scholarshipPrerequisitePartitions(
            boolean advanced,
            boolean placement,
            boolean waiver,
            boolean eligible) {

        CourseEnrollment c =
                new CourseEnrollment(2, 1000, advanced);

        Participant p = new ScholarshipParticipant(
                "S", 25, 0, false, placement, 20, waiver);

        if (eligible) {
            assertEquals(PAYMENT_REQUIRED, c.register(p, 100));
            assertEquals(PENDING_PAYMENT, c.getStatus("S"));
        } else {
            assertRejected(c, p, "PREREQUISITE");
        }
    }

    // EP25-EP26, BV17
    @Test
    void capacityDependentRegistrationBoundary() {
        CourseEnrollment c = course();

        assertEquals(PAYMENT_REQUIRED,
                c.register(validParticipant("A"), 100));

        // Active count = capacity - 1
        assertEquals(PAYMENT_REQUIRED,
                c.register(validParticipant("B"), 101));

        // Active count = capacity
        assertEquals(
                CourseEnrollment.RegistrationResult.WAITLISTED,
                c.register(validParticipant("C"), 102));

        assertEquals(PENDING_PAYMENT, c.getStatus("A"));
        assertEquals(PENDING_PAYMENT, c.getStatus("B"));

        assertEquals(CourseEnrollment.Status.WAITLISTED,
                c.getStatus("C"));

        assertEquals(java.util.List.of("C"),
                c.getWaitlistSnapshot());
    }
}
