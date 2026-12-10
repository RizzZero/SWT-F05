
package edu.university.enrollment.whitebox;

import edu.university.enrollment.CourseEnrollment;
import edu.university.enrollment.Participant;
import edu.university.enrollment.ScholarshipParticipant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CACCWhiteBoxTest {

    private CourseEnrollment course;

    @BeforeEach
    void setUp() {
        course = new CourseEnrollment(2, 1000L, false);
    }

    private void assertPricing(
            Participant participant,
            int expectedBaseDiscount,
            int expectedLoyaltyDiscount,
            long expectedAmount) {

        long actualAmount =
                course.calculatePayableAmount(participant);

        assertAll(
                () -> assertEquals(
                        expectedBaseDiscount,
                        participant.getMaximumDiscountPercent()),

                () -> assertEquals(
                        expectedAmount,
                        actualAmount),

                () -> assertEquals(
                        expectedLoyaltyDiscount,
                        (1000L - actualAmount) / 10
                                - expectedBaseDiscount),

                () -> assertNull(
                        course.getStatus(participant.getId())),

                () -> assertTrue(
                        course.getAuditLog().isEmpty()),

                () -> assertTrue(
                        course.getWaitlistSnapshot().isEmpty()),

                () -> assertEquals(
                        0,
                        course.getFailedAttempts(
                                participant.getId())),

                () -> assertEquals(
                        0L,
                        course.getLockedUntil(
                                participant.getId()))
        );
    }

    // C01: A=F, B=T, C=T, D=F, P=F
    // Major clause A: false witness
    @Test
    void C01_A_false_noCompletedCourses() {
        Participant participant =
                new Participant("A", 30, 0, false, true);

        assertPricing(participant, 5, 0, 950L);
    }

    // C02: A=T, B=F, C=T, D=F, P=F
    // Major clause B: false witness
    @Test
    void C02_B_false_placementNotPassed() {
        Participant participant =
                new Participant("A", 30, 1, false, false);

        assertPricing(participant, 15, 0, 850L);
    }

    // C03: A=T, B=T, C=F, D=F, P=F
    // Major clauses C and D: false witness
    @Test
    void C03_CD_false_olderRegularParticipant() {
        Participant participant =
                new Participant("A", 31, 1, false, true);

        assertPricing(participant, 15, 0, 850L);
    }

    // C04: A=T, B=T, C=T, D=F, P=T
    // Major clauses A, B and C: true witness
    @Test
    void C04_ABC_true_eligibleRegularParticipant() {
        Participant participant =
                new Participant("A", 30, 1, false, true);

        assertPricing(participant, 15, 10, 750L);
    }

    // C05: A=T, B=T, C=F, D=T, P=T
    // Major clause D: true witness
    @Test
    void C05_D_true_olderScholarshipParticipant() {
        Participant participant =
                new ScholarshipParticipant(
                        "A", 31, 1, false, true, 0, false);

        assertPricing(participant, 15, 10, 750L);
    }
}
