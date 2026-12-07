package ru.dolg.step;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dolg.common.ConflictException;
import ru.dolg.common.NotFoundException;
import ru.dolg.work.Work;
import ru.dolg.work.WorkRepository;

import java.util.List;

/**
 * Поток декомпозиции из D4: библиотека → (позже LLM) → показ пользователю.
 *
 * <p>Сервис ничего не сохраняет: шаги возвращаются черновиком, человек их
 * правит и только потом подтверждает через {@code PUT /steps}. Это снимает
 * главный риск LLM — правдоподобную, но неприменимую последовательность.
 */
@Service
@Transactional(readOnly = true)
public class DecompositionService {

    /** Общий набор: срабатывает, когда типа работы нет в библиотеке. */
    private static final List<StepTemplate> GENERIC_STEPS = List.of(
            new StepTemplate("Открыть методичку и выписать требования", 15),
            new StepTemplate("Разбить работу на части и записать по пунктам", 15),
            new StepTemplate("Сделать черновик первой части", 25),
            new StepTemplate("Доделать остальные части", 25),
            new StepTemplate("Оформить по требованиям", 20),
            new StepTemplate("Проверить, что всё по списку", 10)
    );

    private final WorkRepository works;
    private final StepRepository steps;
    private final StepsSource source;

    public DecompositionService(WorkRepository works, StepRepository steps, StepsSource source) {
        this.works = works;
        this.steps = steps;
        this.source = source;
    }

    public DecomposeResult decompose(Long workId, boolean replace) {
        Work work = works.findById(workId)
                .orElseThrow(() -> new NotFoundException("работа " + workId + " не найдена"));

        if (!replace && steps.countByWork_Id(workId) > 0) {
            throw new ConflictException("у работы уже есть шаги; передайте replace=true, чтобы заменить");
        }

        List<StepTemplate> fromLibrary = source.stepsFor(work.getKind(), work.getTitle());
        if (!fromLibrary.isEmpty()) {
            return new DecomposeResult(source.name(), fromLibrary);
        }
        return new DecomposeResult("fallback", GENERIC_STEPS);
    }
}
