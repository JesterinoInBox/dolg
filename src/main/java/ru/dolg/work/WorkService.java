package ru.dolg.work;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dolg.common.NotFoundException;

import java.util.List;

/** Фильтры складываются в один запрос, без фильтрации в памяти. */
@Service
@Transactional(readOnly = true)
public class WorkService {

    private final WorkRepository repository;

    public WorkService(WorkRepository repository) {
        this.repository = repository;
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
        return works.stream().map(WorkDto::from).toList();
    }

    public WorkDto find(Long id) {
        return repository.findById(id)
                .map(WorkDto::from)
                .orElseThrow(() -> new NotFoundException("работа " + id + " не найдена"));
    }

    /**
     * Новая работа всегда начинается со статуса NEW: «в работе» — это следствие
     * первой сессии, а не то, что пользователь выбирает в форме.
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
