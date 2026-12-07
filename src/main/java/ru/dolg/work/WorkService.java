package ru.dolg.work;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dolg.common.NotFoundException;
import ru.dolg.step.StepRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Фильтры складываются в один запрос, без фильтрации в памяти. */
@Service
@Transactional(readOnly = true)
public class WorkService {

    private final WorkRepository repository;
    private final StepRepository steps;

    public WorkService(WorkRepository repository, StepRepository steps) {
        this.repository = repository;
        this.steps = steps;
    }

    public List<WorkDto> list(WorkStatus status, String subject) {
        String normalized = normalize(subject);

        List<Work> works;
        if (status != null && normalized != null) {
            works = repository.findByStatusAndSubjectIgnoreCaseOrderByDeadlineAsc(status, normalized);
        } else if (status != null) {
            works = repository.findByStatusOrderByDeadlineAsc(status);
        } else if (normalized != null) {
            works = repository.findBySubjectIgnoreCaseOrderByDeadlineAsc(normalized);
        } else {
            works = repository.findAllByOrderByDeadlineAscCreatedAtDesc();
        }
        return withStepCounts(works);
    }

    public WorkDto find(Long id) {
        Work work = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("работа " + id + " не найдена"));
        return withStepCounts(List.of(work)).get(0);
    }

    /**
     * Новая работа всегда начинается со статуса NEW: «в работе» — это следствие
     * закрытого шага, а не то, что пользователь выбирает в форме.
     */
    @Transactional
    public WorkDto create(WorkRequest request) {
        Work work = new Work();
        work.setSubject(request.subject().trim());
        work.setTitle(request.title().trim());
        work.setTeacher(trimToNull(request.teacher()));
        work.setKind(trimToNull(request.kind()));
        work.setDifficulty(request.difficulty() == null ? Difficulty.MEDIUM : request.difficulty());
        work.setDeadline(request.deadline());
        work.setEstimatedMinutes(request.estimatedMinutes());
        return WorkDto.from(repository.save(work));
    }

    /** Счётчики шагов одним запросом: дашборд показывает «3 из 8», а не догадку. */
    private List<WorkDto> withStepCounts(List<Work> works) {
        if (works.isEmpty()) {
            return List.of();
        }
        Map<Long, StepRepository.StepCount> counts = new HashMap<>();
        List<Long> ids = works.stream().map(Work::getId).toList();
        for (StepRepository.StepCount count : steps.countByWorkIds(ids)) {
            counts.put(count.getWorkId(), count);
        }
        return works.stream().map(work -> {
            StepRepository.StepCount count = counts.get(work.getId());
            int total = count == null ? 0 : nz(count.getTotal());
            int done = count == null ? 0 : nz(count.getDone());
            return WorkDto.from(work, total, done);
        }).toList();
    }

    private static int nz(Long value) {
        return value == null ? 0 : value.intValue();
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
