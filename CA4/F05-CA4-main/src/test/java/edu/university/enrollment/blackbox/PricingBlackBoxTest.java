
package edu.university.enrollment.blackbox;

import edu.university.enrollment.CourseEnrollment;
import edu.university.enrollment.Participant;
import edu.university.enrollment.ScholarshipParticipant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class PricingBlackBoxTest {

    private CourseEnrollment course() {
        return new CourseEnrollment(2, 1000, false);
    }

    // LD01-LD05
    @ParameterizedTest
    @CsvSource({
        "-1,true,25,false,950",
        "0,true,25,false,950",
        "1,false,25,false,850",
        "1,true,25,false,750",
        "1,true,31,false,850",
        "1,true,31,true,750"
    })
    void loyaltyDiscountPartitions(
            int history,
            boolean placement,
            int age,
            boolean scholarship,
            long expected) {

        Participant p = scholarship
                ? new ScholarshipParticipant(
                    "S", age, history, false,
                    placement, 0, false)
                : new Participant(
                    "R", age, history, false, placement);

        assertEquals(expected,
                course().calculatePayableAmount(p));
    }

    // BV10
    @ParameterizedTest
    @CsvSource({
        "29,750",
        "30,750",
        "31,850"
    })
    void regularLoyaltyAgeBoundary(
            int age, long expected) {

        Participant p = new Participant(
                "R", age, 1, false, true);

        assertEquals(expected,
                course().calculatePayableAmount(p));
    }

    // BV11
    @ParameterizedTest
    @CsvSource({
        "29,750",
        "30,750",
        "31,750"
    })
    void scholarshipLoyaltyAgeBoundary(
            int age, long expected) {

        Participant p = new ScholarshipParticipant(
                "S", age, 1, false, true, 0, false);

        assertEquals(expected,
                course().calculatePayableAmount(p));
    }

    // SD01-SD03, BV12
    @ParameterizedTest
    @CsvSource({
        "4,5,950",
        "5,5,950",
        "6,6,940"
    })
    void scholarshipVersusFivePercent(
            int scholarship,
            int expectedDiscount,
            long expectedPrice) {

        Participant p = new ScholarshipParticipant(
                "S", 25, 0, false,
                false, scholarship, false);

        assertEquals(expectedDiscount,
                p.getMaximumDiscountPercent());

        assertEquals(expectedPrice,
                course().calculatePayableAmount(p));
    }

    // SD01-SD03, BV13
    @ParameterizedTest
    @CsvSource({
        "14,15,850",
        "15,15,850",
        "16,16,840"
    })
    void scholarshipVersusFifteenPercent(
            int scholarship,
            int expectedDiscount,
            long expectedPrice) {

        Participant p = new ScholarshipParticipant(
                "S", 25, 1, false,
                false, scholarship, false);

        assertEquals(expectedDiscount,
                p.getMaximumDiscountPercent());

        assertEquals(expectedPrice,
                course().calculatePayableAmount(p));
    }

    // DC01-DC03, BV14
    @ParameterizedTest
    @CsvSource({
        "89,10",
        "90,0",
        "91,0"
    })
    void loyaltyDiscountSaturationBoundary(
            int scholarship, long expected) {

        Participant p = new ScholarshipParticipant(
                "S", 25, 1, false,
                true, scholarship, false);

        assertEquals(expected,
                course().calculatePayableAmount(p));
    }

    // BV15
    @ParameterizedTest
    @CsvSource({
        "99,10",
        "100,0",
        "101,0"
    })
    void directPricingDiscountCap(
            int scholarship, long expected) {

        CourseEnrollment c = course();

        Participant p = new ScholarshipParticipant(
                "S", 25, 0, false,
                false, scholarship, false);

        assertEquals(expected,
                c.calculatePayableAmount(p));

        assertNull(c.getStatus("S"));
        assertTrue(c.getAuditLog().isEmpty());
        assertTrue(c.getWaitlistSnapshot().isEmpty());
    }

    // Direct pricing bypasses registration validation
    @Test
    void directPricingDoesNotValidateRegistrationFields() {

        CourseEnrollment c =
                new CourseEnrollment(2, 1000, true);

        Participant p = new ScholarshipParticipant(
                "", 15, -1, true,
                false, -1, false);

        assertEquals(950L,
                c.calculatePayableAmount(p));

        assertNull(c.getStatus(""));
        assertTrue(c.getAuditLog().isEmpty());
    }

    // PA01-PA03, BV16
    @ParameterizedTest
    @CsvSource({
        "0,0",
        "19,19",
        "20,19",
        "21,20",
        "1000,950"
    })
    void priceRoundingAndZeroBoundary(
            long price, long expected) {

        CourseEnrollment c =
                new CourseEnrollment(2, price, false);

        Participant p = new Participant(
                "R", 25, 0, false, false);

        assertEquals(expected,
                c.calculatePayableAmount(p));
    }

    // PA04, BV22
    @ParameterizedTest
    @CsvSource({
        "92233720368547757,0",
        "92233720368547758,0",
        "92233720368547759,184467440737095516"
    })
    void firstPriceMultiplicationOverflowBoundary(
            long price, long expected) {

        CourseEnrollment c =
                new CourseEnrollment(2, price, false);

        Participant p = new ScholarshipParticipant(
                "S", 25, 0, false,
                false, 100, false);

        assertEquals(expected,
                c.calculatePayableAmount(p));
    }

    // Extreme overflow characterization
    @Test
    void maximumLongPriceOverflow() {

        CourseEnrollment c = new CourseEnrollment(
                2, Long.MAX_VALUE, false);

        Participant p = new ScholarshipParticipant(
                "S", 25, 0, false,
                false, 100, false);

        assertEquals(Long.MIN_VALUE,
                c.calculatePayableAmount(p));
    }

    @Test
    void prerequisiteWaiverDoesNotReplacePlacementForLoyalty() {

        CourseEnrollment c =
                new CourseEnrollment(2, 1000, true);

        Participant p = new ScholarshipParticipant(
                "S", 35, 1, false,
                false, 20, true);

        assertTrue(p.satisfiesCoursePrerequisite(true));

        assertEquals(800L,
                c.calculatePayableAmount(p));

        assertEquals(
                CourseEnrollment.RegistrationResult.PAYMENT_REQUIRED,
                c.register(p, 100));

        assertEquals(800L,
                c.getPayableAmount("S"));
    }
}
