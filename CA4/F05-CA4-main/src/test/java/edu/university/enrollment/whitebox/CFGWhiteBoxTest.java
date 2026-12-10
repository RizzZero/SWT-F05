
package edu.university.enrollment.whitebox;

import edu.university.enrollment.CourseEnrollment;
import edu.university.enrollment.CourseEnrollment.RegistrationResult;
import edu.university.enrollment.CourseEnrollment.Status;
import edu.university.enrollment.Participant;
import edu.university.enrollment.ScholarshipParticipant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CFGWhiteBoxTest {

    private static final long NOW = 100L;
    private CourseEnrollment course;

    @BeforeEach
    void setUp() {
        course = new CourseEnrollment(2, 1000L, true);
    }

    private void assertRejectedPath(
            Participant participant,
            String reason) {

        String id = participant.getId();

        assertEquals(
                RegistrationResult.REJECTED,
                course.register(participant, NOW));

        assertAll(
                () -> assertEquals(
                        Status.REJECTED,
                        course.getStatus(id)),

                () -> assertEquals(
                        0L,
                        course.getPayableAmount(id)),

                () -> assertEquals(
                        List.of("REJECTED:" + id + ":" + reason),
                        course.getAuditLog()),

                () -> assertTrue(
                        course.getWaitlistSnapshot().isEmpty()),

                () -> assertEquals(
                        0,
                        course.getFailedAttempts(id)),

                () -> assertEquals(
                        0L,
                        course.getLockedUntil(id))
        );
    }

    private void assertValidPath(
            Participant participant,
            long expectedAmount) {

        String id = participant.getId();

        assertEquals(
                RegistrationResult.PAYMENT_REQUIRED,
                course.register(participant, NOW));

        assertAll(
                () -> assertEquals(
                        Status.PENDING_PAYMENT,
                        course.getStatus(id)),

                () -> assertEquals(
                        expectedAmount,
                        course.getPayableAmount(id)),

                () -> assertEquals(
                        List.of("PAYMENT_REQUIRED:" + id
                                + ":" + expectedAmount
                                + ":" + NOW),
                        course.getAuditLog()),

                () -> assertTrue(
                        course.getWaitlistSnapshot().isEmpty()),

                () -> assertEquals(
                        0,
                        course.getFailedAttempts(id)),

                () -> assertEquals(
                        0L,
                        course.getLockedUntil(id))
        );
    }

    // P01: 1-2-11-18
    // TR01, TR19
    @Test
    void P01_blankId() {
        Participant participant =
                new Participant("", 25, 0, false, true);

        assertRejectedPath(participant, "EMPTY_ID");
    }

    // P02: 1-2-3-12-18
    // TR02, TR03, TR20
    @Test
    void P02_ageBelowMinimum() {
        Participant participant =
                new Participant("A", 15, 0, false, true);

        assertRejectedPath(participant, "AGE_OUT_OF_RANGE");
    }

    // P03: 1-2-3-4-12-18
    // TR02, TR04, TR05, TR21
    @Test
    void P03_ageAboveMaximum() {
        Participant participant =
                new Participant("A", 101, 0, false, true);

        assertRejectedPath(participant, "AGE_OUT_OF_RANGE");
    }

    // P04: 1-2-3-4-5-13-18
    // TR02, TR04, TR06, TR07, TR22
    @Test
    void P04_blacklistedParticipant() {
        Participant participant =
                new Participant("A", 25, 0, true, true);

        assertRejectedPath(participant, "BLACKLISTED");
    }

    // P05: 1-2-3-4-5-6-14-18
    // TR02, TR04, TR06, TR08, TR09, TR23
    @Test
    void P05_negativeCompletedCourses() {
        Participant participant =
                new Participant("A", 25, -1, false, true);

        assertRejectedPath(participant, "INVALID_HISTORY");
    }

    // P06: 1-2-3-4-5-6-7-15-18
    // TR02, TR04, TR06, TR08, TR10, TR11, TR24
    @Test
    void P06_failedPrerequisite() {
        Participant participant =
                new Participant("A", 25, 0, false, false);

        assertRejectedPath(participant, "PREREQUISITE");
    }

    // P07: 1-2-3-4-5-6-7-8-17-18
    // TR02, TR04, TR06, TR08, TR10, TR12, TR14, TR27
    @Test
    void P07_validRegularParticipant() {
        Participant participant =
                new Participant("A", 25, 0, false, true);

        assertValidPath(participant, 950L);
    }

    // P08: 1-2-3-4-5-6-7-8-9-16-18
    // TR02, TR04, TR06, TR08, TR10, TR12, TR13, TR15, TR25
    @Test
    void P08_negativeScholarship() {
        Participant participant =
                new ScholarshipParticipant(
                        "A", 25, 0, false, true, -1, false);

        assertRejectedPath(participant, "INVALID_SCHOLARSHIP");
    }

    // P09: 1-2-3-4-5-6-7-8-9-10-16-18
    // TR02, TR04, TR06, TR08, TR10, TR12, TR13,
    // TR16, TR17, TR26
    @Test
    void P09_scholarshipAboveMaximum() {
        Participant participant =
                new ScholarshipParticipant(
                        "A", 25, 0, false, true, 101, false);

        assertRejectedPath(participant, "INVALID_SCHOLARSHIP");
    }

    // P10: 1-2-3-4-5-6-7-8-9-10-17-18
    // TR02, TR04, TR06, TR08, TR10, TR12, TR13,
    // TR16, TR18, TR28
    @Test
    void P10_validScholarshipParticipant() {
        Participant participant =
                new ScholarshipParticipant(
                        "A", 25, 0, false, true, 40, false);

        assertValidPath(participant, 600L);
    }
}
