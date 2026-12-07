package ru.dolg.step;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.dolg.session.Session;
import ru.dolg.session.SessionRepository;
import ru.dolg.work.Work;
import ru.dolg.work.WorkRepository;
import ru.dolg.work.WorkStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Шаги и декомпозиция через HTTP: заменa списка, переключение, авто-статус,
 * границы валидации. Контекст поднимается на in-memory H2, файловая база
 * пользователя не участвует.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:steps-api;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class StepsApiTest {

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

    private Work work;

    @BeforeEach
    void setUp() {
        sessions.deleteAll();
        steps.deleteAll();
        works.deleteAll();

        work = new Work();
        work.setSubject("Физика");
        work.setTitle("Лабораторная №1 — свободное падение");
        work.setKind("лабораторная");
        works.save(work);
    }

    @Test
    void decomposeReturnsLibraryDraftWithoutSaving() throws Exception {
        mvc.perform(post("/api/works/{id}/decompose", work.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("library"))
                .andExpect(jsonPath("$.steps.length()").value(6))
                .andExpect(jsonPath("$.steps[0].minutes").value(15));

        assertThat(steps.countByWork_Id(work.getId())).isZero();
    }

    @Test
    void decomposeFallsBackToGenericStepsForUnknownKind() throws Exception {
        work.setKind("что-то своё");
        work.setTitle("Непонятная работа без подсказок в названии");
        works.save(work);

        mvc.perform(post("/api/works/{id}/decompose", work.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("fallback"))
                .andExpect(jsonPath("$.steps.length()").value(6));
    }

    @Test
    void replaceSavesOrderedStepsAndKeepsStatusNew() throws Exception {
        mvc.perform(put("/api/works/{id}/steps", work.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(List.of(
                                Map.of("text", "Открыть методичку", "minutes", 15),
                                Map.of("text", "Сделать измерения", "minutes", 25)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].orderIndex").value(1))
                .andExpect(jsonPath("$[1].done").value(false));

        assertThat(works.findById(work.getId()).orElseThrow().getStatus()).isEqualTo(WorkStatus.NEW);
    }

    @Test
    void closingStepsMovesStatusThroughInProgressToDone() throws Exception {
        mvc.perform(put("/api/works/{id}/steps", work.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(List.of(
                                Map.of("text", "Первый", "minutes", 10),
                                Map.of("text", "Второй", "minutes", 10)))));

        List<Step> saved = steps.findByWork_IdOrderByOrderIndexAsc(work.getId());
        long first = saved.get(0).getId();
        long second = saved.get(1).getId();

        mvc.perform(patch("/api/steps/{id}", first)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"done\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.done").value(true))
                .andExpect(jsonPath("$.doneAt").isNotEmpty());
        assertThat(works.findById(work.getId()).orElseThrow().getStatus()).isEqualTo(WorkStatus.IN_PROGRESS);

        mvc.perform(patch("/api/steps/{id}", second)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"done\":true}"))
                .andExpect(status().isOk());
        assertThat(works.findById(work.getId()).orElseThrow().getStatus()).isEqualTo(WorkStatus.DONE);
    }

    @Test
    void emptyListClearsStepsAndReturnsStatusNew() throws Exception {
        mvc.perform(put("/api/works/{id}/steps", work.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(List.of(Map.of("text", "Шаг", "minutes", 10)))));
        mvc.perform(put("/api/works/{id}/steps", work.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"steps\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        assertThat(steps.countByWork_Id(work.getId())).isZero();
        assertThat(works.findById(work.getId()).orElseThrow().getStatus()).isEqualTo(WorkStatus.NEW);
    }

    @Test
    void decomposeRefusesToOverwriteExistingSteps() throws Exception {
        mvc.perform(put("/api/works/{id}/steps", work.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(List.of(Map.of("text", "Шаг", "minutes", 10)))));

        mvc.perform(post("/api/works/{id}/decompose", work.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    void stepsCannotBeReplacedWhileSessionIsRunning() throws Exception {
        mvc.perform(put("/api/works/{id}/steps", work.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(List.of(Map.of("text", "Шаг", "minutes", 10)))));
        sessions.save(new Session(work, LocalDateTime.now(), 25));

        mvc.perform(put("/api/works/{id}/steps", work.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"steps\":[]}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    void rejectsTooLongStepAndUnknownIds() throws Exception {
        mvc.perform(put("/api/works/{id}/steps", work.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(List.of(Map.of("text", "Слишком долго", "minutes", 30)))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        mvc.perform(patch("/api/steps/{id}", 9999)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"done\":true}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));

        mvc.perform(get("/api/works/{id}/steps", 9999))
                .andExpect(status().isNotFound());
    }

    private String body(List<Map<String, Object>> steps) throws Exception {
        return json.writeValueAsString(Map.of("steps", steps));
    }
}
