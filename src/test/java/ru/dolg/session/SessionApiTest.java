package ru.dolg.session;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.dolg.motivation.MotivationService;
import ru.dolg.reward.RewardRepository;
import ru.dolg.step.Step;
import ru.dolg.step.StepRepository;
import ru.dolg.work.Work;
import ru.dolg.work.WorkRepository;
import ru.dolg.work.WorkStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Таймер: один блок за раз, пауза не копит минуты, завершение закрывает шаг
 * и пересчитывает статус, серия — по московским дням.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:timer-api;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class SessionApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private WorkRepository works;

    @Autowired
    private StepRepository steps;

    @Autowired
    private SessionRepository sessions;

    @Autowired
    private RewardRepository rewards;

    private Work work;
    private Step step;

    @BeforeEach
    void setUp() {
        sessions.deleteAll();
        steps.deleteAll();
        works.deleteAll();
        rewards.deleteAll();

        work = new Work();
        work.setSubject("Физика");
        work.setTitle("Лабораторная №1");
        works.save(work);

        step = steps.save(new Step(work, 0, "Открыть методичку", 15));
    }

    @Test
    void startReturnsPlannedBlockInSeconds() throws Exception {
        mvc.perform(post("/api/works/{id}/sessions", work.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stepId\":" + step.getId() + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plannedMin").value(25))
                .andExpect(jsonPath("$.remainingSeconds").value(1500))
                .andExpect(jsonPath("$.running").value(true))
                .andExpect(jsonPath("$.completed").value(false));
    }

    @Test
    void secondBlockIsRejectedWhileFirstIsRunning() throws Exception {
        mvc.perform(post("/api/works/{id}/sessions", work.getId())
                .contentType(MediaType.APPLICATION_JSON).content("{}"));

        Work other = new Work();
        other.setSubject("История");
        other.setTitle("Реферат");
        works.save(other);

        mvc.perform(post("/api/works/{id}/sessions", other.getId())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    void pauseStopsTheClockAndResumeStartsItAgain() throws Exception {
        Session running = sessions.save(new Session(work, step.getId(), LocalDateTime.now().minusMinutes(10), 25));

        mvc.perform(patch("/api/sessions/{id}", running.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"pause\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.running").value(false))
                .andExpect(jsonPath("$.elapsedSeconds").value(org.hamcrest.Matchers.greaterThanOrEqualTo(599)));

        mvc.perform(patch("/api/sessions/{id}", running.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"pause\"}"))
                .andExpect(status().isOk());

        mvc.perform(patch("/api/sessions/{id}", running.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"resume\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.running").value(true));
    }

    @Test
    void completeClosesStepAndMovesStatus() throws Exception {
        JsonNode started = json.readTree(mvc.perform(post("/api/works/{id}/sessions", work.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stepId\":" + step.getId() + "}"))
                .andReturn().getResponse().getContentAsString());
        long sessionId = started.get("id").asLong();

        mvc.perform(patch("/api/sessions/{id}", sessionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"complete\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.session.completed").value(true))
                .andExpect(jsonPath("$.session.actualMin").value(1))
                .andExpect(jsonPath("$.praise").isNotEmpty())
                .andExpect(jsonPath("$.reward.code").value("first_block"));

        assertThat(steps.findById(step.getId()).orElseThrow().isDone()).isTrue();
        assertThat(works.findById(work.getId()).orElseThrow().getStatus()).isEqualTo(WorkStatus.DONE);
        assertThat(sessions.findFirstByCompletedFalseOrderByStartedAtDesc()).isEmpty();
    }

    @Test
    void cancelRemovesSessionWithoutTouchingSteps() throws Exception {
        JsonNode started = json.readTree(mvc.perform(post("/api/works/{id}/sessions", work.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stepId\":" + step.getId() + "}"))
                .andReturn().getResponse().getContentAsString());

        mvc.perform(patch("/api/sessions/{id}", started.get("id").asLong())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"cancel\"}"))
                .andExpect(status().isNoContent());

        assertThat(sessions.count()).isZero();
        assertThat(steps.findById(step.getId()).orElseThrow().isDone()).isFalse();
        assertThat(works.findById(work.getId()).orElseThrow().getStatus()).isEqualTo(WorkStatus.NEW);
    }

    @Test
    void activeBlockIsVisibleAndUnknownActionRejected() throws Exception {
        JsonNode started = json.readTree(mvc.perform(post("/api/works/{id}/sessions", work.getId())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andReturn().getResponse().getContentAsString());

        mvc.perform(get("/api/works/{id}/session", work.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(started.get("id").asLong()));

        mvc.perform(patch("/api/sessions/{id}", started.get("id").asLong())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"dance\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void rewardIsGivenOnceAndMotivationCountsToday() throws Exception {
        for (int i = 0; i < 2; i++) {
            LocalDateTime start = LocalDateTime.now();
            Session session = new Session(work, null, start, 25);
            session.complete(25);
            sessions.save(session);
        }

        mvc.perform(get("/api/motivation"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completedTotal").value(2))
                .andExpect(jsonPath("$.completedToday").value(2))
                .andExpect(jsonPath("$.streakDays").value(1))
                .andExpect(jsonPath("$.nextReward.code").value("ten_blocks"));
    }

    @Test
    void streakCountsConsecutiveDaysEndingTodayOrYesterday() {
        Work dummy = work;
        LocalDate today = LocalDate.of(2026, 12, 7);

        List<Session> three = List.of(
                sessionOn(dummy, today),
                sessionOn(dummy, today.minusDays(1)),
                sessionOn(dummy, today.minusDays(2)),
                sessionOn(dummy, today.minusDays(5)));
        assertThat(MotivationService.streakDays(three, today)).isEqualTo(3);

        List<Session> brokenButYesterday = List.of(sessionOn(dummy, today.minusDays(1)),
                sessionOn(dummy, today.minusDays(2)));
        assertThat(MotivationService.streakDays(brokenButYesterday, today)).isEqualTo(2);

        List<Session> old = List.of(sessionOn(dummy, today.minusDays(3)));
        assertThat(MotivationService.streakDays(old, today)).isZero();
    }

    private Session sessionOn(Work work, LocalDate day) {
        Session session = new Session(work, null, day.atTime(19, 0), 25);
        session.complete(25);
        return session;
    }
}
