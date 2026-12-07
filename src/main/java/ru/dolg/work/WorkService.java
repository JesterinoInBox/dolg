package ru.dolg.work;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    private static String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
