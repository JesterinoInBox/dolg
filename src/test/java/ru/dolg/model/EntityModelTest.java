package ru.dolg.model;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import ru.dolg.session.Session;
import ru.dolg.session.SessionRepository;
import ru.dolg.step.Step;
import ru.dolg.step.StepRepository;
import ru.dolg.work.Difficulty;
import ru.dolg.work.Work;
import ru.dolg.work.WorkRepository;
import ru.dolg.work.WorkStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Смоук-тест модели: маппинги, значения по умолчанию, связи и derived-запросы.
 * Гоняется на in-memory H2, файловую базу пользователя не трогает.
 */
@DataJpaTest
class EntityModelTest {

    @Autowired
    private WorkRepository works;

    @Autowired
    private StepRepository steps;

    @Autowired
    private SessionRepository sessions;

    @Test
    void savesWorkWithStepsAndSessions() {
        Work work = new Work();
        work.setSubject("Физика");
        work.setTitle("Лабораторная №1 — свободное падение");
        work.setTeacher("Иванов И. И.");
        work.setKind("LAB");
        work.setDeadline(LocalDate.now().plusDays(5));
        works.save(work);

        assertThat(work.getId()).isNotNull();
        assertThat(work.getStatus()).isEqualTo(WorkStatus.NEW);
        assertThat(work.getDifficulty()).isEqualTo(Difficulty.MEDIUM);
        assertThat(work.getCreatedAt()).isNotNull();

        Step step = new Step(work, 0, "Открыть методичку и выписать требования", 15);
        steps.save(step);

        Session session = new Session(work, LocalDateTime.now(), 25);
        sessions.save(session);
        assertThat(session.getStartedAt()).isNotNull();
        assertThat(session.isCompleted()).isFalse();

        assertThat(steps.findByWork_IdOrderByOrderIndexAsc(work.getId())).hasSize(1);
        assertThat(steps.countByWork_IdAndDoneFalse(work.getId())).isEqualTo(1);

        step.markDone();
        steps.save(step);
        assertThat(steps.countByWork_IdAndDoneFalse(work.getId())).isZero();
        assertThat(step.getDoneAt()).isNotNull();

        assertThat(works.findByStatusOrderByDeadlineAsc(WorkStatus.NEW)).hasSize(1);
        assertThat(works.findBySubjectIgnoreCaseOrderByDeadlineAsc("физика")).hasSize(1);
        assertThat(sessions.findByWork_IdOrderByStartedAtDesc(work.getId())).hasSize(1);
    }
}
