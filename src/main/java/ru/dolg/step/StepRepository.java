package ru.dolg.step;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface StepRepository extends JpaRepository<Step, Long> {

    List<Step> findByWork_IdOrderByOrderIndexAsc(Long workId);

    long countByWork_Id(Long workId);

    long countByWork_IdAndDoneTrue(Long workId);

    long countByWork_IdAndDoneFalse(Long workId);

    void deleteByWork_Id(Long workId);

    /**
     * Счётчики шагов сразу для всех работ дашборда: один запрос вместо N,
     * чтобы список не превращался в N+1 при каждом открытии.
     */
    @Query("""
            select s.work.id as workId,
                   count(s) as total,
                   sum(case when s.done = true then 1 else 0 end) as done
            from Step s
            where s.work.id in :workIds
            group by s.work.id
            """)
    List<StepCount> countByWorkIds(@Param("workIds") Collection<Long> workIds);

    /** Проекция агрегата: workId, сколько шагов всего, сколько закрыто. */
    interface StepCount {
        Long getWorkId();

        Long getTotal();

        Long getDone();
    }
}
