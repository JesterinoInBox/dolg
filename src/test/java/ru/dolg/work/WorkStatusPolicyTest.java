package ru.dolg.work;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WorkStatusPolicyTest {

    @Test
    void withoutStepsWorkIsNew() {
        assertThat(WorkStatusPolicy.evaluate(0, 0)).isEqualTo(WorkStatus.NEW);
    }

    @Test
    void nothingDoneIsStillNew() {
        assertThat(WorkStatusPolicy.evaluate(6, 0)).isEqualTo(WorkStatus.NEW);
    }

    @Test
    void firstDoneStepStartsWork() {
        assertThat(WorkStatusPolicy.evaluate(2, 1)).isEqualTo(WorkStatus.IN_PROGRESS);
        assertThat(WorkStatusPolicy.evaluate(6, 1)).isEqualTo(WorkStatus.IN_PROGRESS);
    }

    @Test
    void eightyPercentIsAlmostDone() {
        assertThat(WorkStatusPolicy.evaluate(5, 4)).isEqualTo(WorkStatus.ALMOST_DONE);
        assertThat(WorkStatusPolicy.evaluate(5, 3)).isEqualTo(WorkStatus.IN_PROGRESS);
        assertThat(WorkStatusPolicy.evaluate(10, 8)).isEqualTo(WorkStatus.ALMOST_DONE);
    }

    @Test
    void allDoneIsDone() {
        assertThat(WorkStatusPolicy.evaluate(6, 6)).isEqualTo(WorkStatus.DONE);
        assertThat(WorkStatusPolicy.evaluate(1, 1)).isEqualTo(WorkStatus.DONE);
    }
}
