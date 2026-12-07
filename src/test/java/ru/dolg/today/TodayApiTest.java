package ru.dolg.today;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import ru.dolg.step.Step;
import ru.dolg.step.StepRepository;
import ru.dolg.work.Difficulty;
import ru.dolg.work.Work;
import ru.dolg.work.WorkRepository;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:today-api;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class TodayApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private WorkRepository workRepository;

    @Autowired
    private StepRepository stepRepository;

    @Autowired
    private DayPlanRepository planRepository;

    private Work physics;
    private Work history;
    private Work maths;

    @BeforeEach
    void setUp() {
        planRepository.deleteAll();
        stepRepository.deleteAll();
        workRepository.deleteAll();

        physics = work("Физика", "Лабораторная №1", LocalDate.now().plusDays(2));
        history = work("История", "Реферат про Петра", LocalDate.now().plusDays(5));
        maths = work("Матанализ", "Задача №4", LocalDate.now().plusDays(9));

        step(physics, "Открыть методичку", 1, false);
        step(physics, "Провести измерения", 2, false);
        step(history, "Найти источники", 1, false);
        step(maths, "Разобрать пример", 1, false);
    }

    @Test
    void emptyBaseGivesEmptyPlan() throws Exception {
        planRepository.deleteAll();
        stepRepository.deleteAll();
        workRepository.deleteAll();

        mockMvc.perform(get("/api/today"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void planIsFilledWithThreeNearestSteps() throws Exception {
        mockMvc.perform(get("/api/today"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].subject").value("Физика"))
                .andExpect(jsonPath("$[0].position").value(1))
                .andExpect(jsonPath("$[1].subject").value("История"))
                .andExpect(jsonPath("$[2].subject").value("Матанализ"));
    }

    @Test
    void openingPlanTwiceDoesNotDuplicateItems() throws Exception {
        mockMvc.perform(get("/api/today")).andExpect(status().isOk());
        mockMvc.perform(get("/api/today"))
                .andExpect(jsonPath("$.length()").value(3));

        assertThat(planRepository.countByPlanDate(TodayService.today())).isEqualTo(3);
    }

    @Test
    void completedStepStaysInPlanAndIsReplacedWithNextOne() throws Exception {
        mockMvc.perform(get("/api/today")).andExpect(status().isOk());

        Step first = stepRepository.findByWork_IdOrderByOrderIndexAsc(physics.getId()).get(0);
        first.markDone();
        stepRepository.save(first);

        mockMvc.perform(get("/api/today"))
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].done").value(true))
                .andExpect(jsonPath("$[3].stepText").value("Провести измерения"));
    }

    @Test
    void yesterdayItemsMoveToToday() throws Exception {
        Step step = stepRepository.findByWork_IdOrderByOrderIndexAsc(physics.getId()).get(0);
        planRepository.save(new DayPlanItem(TodayService.today().minusDays(1), step.getId(),
                physics.getId(), 1));

        mockMvc.perform(get("/api/today"))
                .andExpect(jsonPath("$[0].stepText").value("Открыть методичку"));

        assertThat(planRepository.countByPlanDate(TodayService.today().minusDays(1))).isZero();
    }

    @Test
    void threeItemsAreEnough() throws Exception {
        mockMvc.perform(get("/api/today")).andExpect(status().isOk());
        mockMvc.perform(get("/api/today"))
                .andExpect(jsonPath("$[0].subject").value("Физика"));
    }

    @Test
    void addAndRemoveItem() throws Exception {
        Step step = stepRepository.findByWork_IdOrderByOrderIndexAsc(maths.getId()).get(0);

        String body = mockMvc.perform(post("/api/today/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stepId\":" + step.getId() + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stepText").value("Разобрать пример"))
                .andReturn().getResponse().getContentAsString();

        long itemId = Long.parseLong(body.replaceAll(".*\"id\":(\\d+).*", "$1"));
        mockMvc.perform(delete("/api/today/items/" + itemId))
                .andExpect(status().isNoContent());
    }

    @Test
    void duplicateItemIsConflict() throws Exception {
        mockMvc.perform(get("/api/today")).andExpect(status().isOk());
        Step step = stepRepository.findByWork_IdOrderByOrderIndexAsc(physics.getId()).get(0);

        mockMvc.perform(post("/api/today/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stepId\":" + step.getId() + "}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    void planStopsAtFiveItems() throws Exception {
        Work extra = work("Право", "Эссе", LocalDate.now().plusDays(12));
        for (int i = 1; i <= 5; i++) {
            step(extra, "Шаг " + i, i, false);
        }
        step(history, "Второй шаг", 2, false);
        step(maths, "Второй шаг", 2, false);
        List<Step> spare = stepRepository.findByWork_IdOrderByOrderIndexAsc(extra.getId());

        // в плане уже три шага, значит влезают ещё два — до пяти
        mockMvc.perform(get("/api/today")).andExpect(status().isOk());
        for (int i = 0; i < 2; i++) {
            mockMvc.perform(post("/api/today/items")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"stepId\":" + spare.get(i).getId() + "}"))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(post("/api/today/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stepId\":" + spare.get(2).getId() + "}"))
                .andExpect(status().isConflict());
    }

    @Test
    void doneStepCannotBeAdded() throws Exception {
        Step step = stepRepository.findByWork_IdOrderByOrderIndexAsc(physics.getId()).get(0);
        step.markDone();
        stepRepository.save(step);

        mockMvc.perform(post("/api/today/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stepId\":" + step.getId() + "}"))
                .andExpect(status().isConflict());
    }

    private Work work(String subject, String title, LocalDate deadline) {
        Work work = new Work();
        work.setSubject(subject);
        work.setTitle(title);
        work.setTeacher("Иванов И. И.");
        work.setKind("лабораторная");
        work.setDifficulty(Difficulty.MEDIUM);
        work.setDeadline(deadline);
        work.setEstimatedMinutes(75);
        return workRepository.save(work);
    }

    private Step step(Work work, String text, int index, boolean done) {
        Step step = new Step(work, index, text, 10);
        if (done) {
            step.markDone();
        }
        return stepRepository.save(step);
    }
}