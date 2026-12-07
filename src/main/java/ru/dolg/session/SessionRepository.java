package ru.dolg.session;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SessionRepository extends JpaRepository<Session, Long> {

    List<Session> findByWork_IdOrderByStartedAtDesc(Long workId);

    /** Блок, который идёт прямо сейчас (не больше одного на приложение). */
    Optional<Session> findFirstByCompletedFalseOrderByStartedAtDesc();

    long countByCompletedFalse();

    /** Один незакрытый блок на работу: второй не начинается, пока первый идёт. */
    boolean existsByWork_IdAndCompletedFalse(Long workId);

    Optional<Session> findFirstByWork_IdAndCompletedFalseOrderByStartedAtDesc(Long workId);

    List<Session> findByCompletedTrueOrderByStartedAtDesc();

    List<Session> findByCompletedTrueAndStartedAtAfterOrderByStartedAtDesc(java.time.LocalDateTime after);
}
