package edu.university.enrollment.baseline_ai;

import edu.university.enrollment.ScholarshipParticipant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScholarshipParticipantTest {
    @Test
    void storesScholarshipFieldsAndInheritsIdNormalization() {
        ScholarshipParticipant participant =
                new ScholarshipParticipant(" scholar ", 31, 2, false, false, 40, true);

        assertAll(
                () -> assertEquals("scholar", participant.getId()),
                () -> assertEquals(40, participant.getScholarshipPercent()),
                () -> assertTrue(participant.hasPrerequisiteWaiver()));
    }

    @Test
    void rejectsNullIdThroughBaseConstructor() {
        assertThrows(NullPointerException.class,
                () -> new ScholarshipParticipant(null, 25, 0, false, false, 40, true));
    }

    @ParameterizedTest
    @CsvSource({
            "0, -1, 5", "0, 0, 5", "0, 4, 5", "0, 5, 5", "0, 6, 6",
            "1, 14, 15", "1, 15, 15", "1, 16, 16", "1, 100, 100", "1, 101, 101"
    })
    void selectsTheGreaterOfRegularDiscountAndScholarship(
            int completedCourses, int scholarshipPercent, int expectedDiscount) {
        ScholarshipParticipant participant = new ScholarshipParticipant(
                "scholar", 25, completedCourses, false, false, scholarshipPercent, false);

        assertAll(
                () -> assertEquals(scholarshipPercent, participant.getScholarshipPercent()),
                () -> assertEquals(expectedDiscount, participant.getMaximumDiscountPercent()));
    }

    @ParameterizedTest
    @CsvSource({
            "false, false, false, true", "false, false, true, true",
            "false, true, false, true", "false, true, true, true",
            "true, false, false, false", "true, false, true, true",
            "true, true, false, true", "true, true, true, true"
    })
    void evaluatesPrerequisiteWithPlacementAndWaiver(
            boolean advanced, boolean passed, boolean waiver, boolean expected) {
        ScholarshipParticipant participant =
                new ScholarshipParticipant("scholar", 25, 0, false, passed, 40, waiver);

        assertAll(
                () -> assertEquals(waiver, participant.hasPrerequisiteWaiver()),
                () -> assertEquals(expected, participant.satisfiesCoursePrerequisite(advanced)));
    }
}
