package ru.dolg.work;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Без сервисов пока обходимся: контроллер появится в блоке 4 спринта. */
public interface WorkRepository extends JpaRepository<Work, Long> {

    List<Work> findAllByOrderByDeadlineAscCreatedAtDesc();

    List<Work> findByStatusOrderByDeadlineAsc(WorkStatus status);

    List<Work> findBySubjectIgnoreCaseOrderByDeadlineAsc(String subject);

    List<Work> findByStatusAndSubjectIgnoreCaseOrderByDeadlineAsc(WorkStatus status, String subject);
}
