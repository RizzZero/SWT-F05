package edu.university.enrollment.baseline_ai;

import edu.university.enrollment.Participant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParticipantTest {
    @Test
    void trimsIdAndStoresConstructorValues() {
        Participant participant = new Participant(" \tStudent-01 \n", 31, 2, true, false);

        assertAll(
                () -> assertEquals("Student-01", participant.getId()),
                () -> assertEquals(31, participant.getAge()),
                () -> assertEquals(2, participant.getCompletedCourses()),
                () -> assertTrue(participant.isBlacklisted()),
                () -> assertFalse(participant.hasPassedPlacementTest()));
    }

    @Test
    void rejectsNullId() {
        assertThrows(NullPointerException.class, () -> new Participant(null, 25, 0, false, false));
    }

    @Test
    void retainsOutOfRangeValuesForEnrollmentValidation() {
        Participant participant = new Participant(" \t", 15, -1, false, true);

        assertAll(
                () -> assertEquals("", participant.getId()),
                () -> assertEquals(15, participant.getAge()),
                () -> assertEquals(-1, participant.getCompletedCourses()),
                () -> assertFalse(participant.isBlacklisted()),
                () -> assertTrue(participant.hasPassedPlacementTest()));
    }

    @ParameterizedTest
    @CsvSource({"-1, 5", "0, 5", "1, 15", "8, 15"})
    void returnsMaximumDiscountBasedOnCompletedCourses(int completedCourses, int expectedDiscount) {
        Participant participant = new Participant("regular", 25, completedCourses, false, false);
        assertEquals(expectedDiscount, participant.getMaximumDiscountPercent());
    }

    @ParameterizedTest
    @CsvSource({"false, false, true", "false, true, true", "true, false, false", "true, true, true"})
    void evaluatesPrerequisite(boolean advanced, boolean passed, boolean expected) {
        Participant participant = new Participant("regular", 25, 0, false, passed);
        assertEquals(expected, participant.satisfiesCoursePrerequisite(advanced));
    }
}
