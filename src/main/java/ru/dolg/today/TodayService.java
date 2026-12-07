package ru.dolg.today;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dolg.common.ConflictException;
import ru.dolg.common.NotFoundException;
import ru.dolg.step.Step;
import ru.dolg.step.StepRepository;
import ru.dolg.work.Work;
import ru.dolg.work.WorkRepository;
import ru.dolg.work.WorkStatus;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** План дня: до трёх шагов, которые человек закрывает сегодня. */
@Service
public class TodayService {

    /** План живёт по московскому времени: серия и «сегодня» считаются там же. */
    public static final ZoneId ZONE = ZoneId.of("Europe/Moscow");

    /** Сколько шагов добирается автоматически, если план пуст. */
    private static final int AUTO_SIZE = 3;

    /** Больше пяти шагов в день — это уже не план, а свалка. */
    private static final int MAX_SIZE = 5;

    private final DayPlanRepository planRepository;
    private final StepRepository stepRepository;
    private final WorkRepository workRepository;

    public TodayService(DayPlanRepository planRepository,
                        StepRepository stepRepository,
                        WorkRepository workRepository) {
        this.planRepository = planRepository;
        this.stepRepository = stepRepository;
        this.workRepository = workRepository;
    }

    public static LocalDate today() {
        return LocalDate.now(ZONE);
    }

    /**
     * План на сегодня: незакрытые вчерашние шаги переезжают в сегодня,
     * а если пунктов меньше трёх — добираем первые незакрытые шаги
     * из ближайших по дедлайну работ.
     */
    @Transactional
    public List<TodayItemDto> todayPlan() {
        LocalDate today = today();
        carryOver(today);
        topUp(today);

        List<DayPlanItem> items = planRepository.findAllByPlanDateOrderByPositionAsc(today);
        return toDtos(items);
    }

    private void carryOver(LocalDate today) {
        List<DayPlanItem> stale = planRepository.findByPlanDateBefore(today);
        for (DayPlanItem item : stale) {
            Step step = stepRepository.findById(item.getStepId()).orElse(null);
            boolean stillOpen = step != null && !step.isDone();
            if (stillOpen && !planRepository.existsByPlanDateAndStepId(today, step.getId())) {
                item.setPlanDate(today);
                item.setPosition(planRepository.maxPosition(today) + 1);
                planRepository.save(item);
            } else {
                planRepository.delete(item);
            }
        }
    }

    private void topUp(LocalDate today) {
        List<DayPlanItem> current = planRepository.findAllByPlanDateOrderByPositionAsc(today);
        long open = current.stream().filter(item -> isOpen(item)).count();
        if (open >= AUTO_SIZE) {
            return;
        }

        Set<Long> takenSteps = current.stream().map(DayPlanItem::getStepId).collect(Collectors.toSet());
        Set<Long> takenWorks = current.stream().map(DayPlanItem::getWorkId).collect(Collectors.toSet());
        int position = planRepository.maxPosition(today);

        for (Work work : openWorks()) {
            if (open >= AUTO_SIZE) {
                break;
            }
            for (Step step : stepRepository.findByWork_IdOrderByOrderIndexAsc(work.getId())) {
                if (open >= AUTO_SIZE) {
                    break;
                }
                if (step.isDone() || takenSteps.contains(step.getId())) {
                    continue;
                }
                // сначала по одному шагу на работу, второй круг — если работ мало
                if (takenWorks.contains(work.getId())) {
                    continue;
                }
                planRepository.save(new DayPlanItem(today, step.getId(), work.getId(), ++position));
                takenSteps.add(step.getId());
                takenWorks.add(work.getId());
                open++;
            }
        }

        // работ меньше, чем мест в плане — добираем вторые шаги тех же работ
        if (open < AUTO_SIZE) {
            for (Work work : openWorks()) {
                if (open >= AUTO_SIZE) {
                    break;
                }
                for (Step step : stepRepository.findByWork_IdOrderByOrderIndexAsc(work.getId())) {
                    if (open >= AUTO_SIZE) {
                        break;
                    }
                    if (step.isDone() || takenSteps.contains(step.getId())) {
                        continue;
                    }
                    planRepository.save(new DayPlanItem(today, step.getId(), work.getId(), ++position));
                    takenSteps.add(step.getId());
                    open++;
                }
            }
        }
    }

    private List<Work> openWorks() {
        return workRepository.findAllByOrderByDeadlineAscCreatedAtDesc().stream()
                .filter(work -> work.getStatus() != WorkStatus.DONE)
                .toList();
    }

    private boolean isOpen(DayPlanItem item) {
        return stepRepository.findById(item.getStepId()).map(step -> !step.isDone()).orElse(false);
    }

    private List<TodayItemDto> toDtos(List<DayPlanItem> items) {
        if (items.isEmpty()) {
            return List.of();
        }

        Set<Long> workIds = items.stream().map(DayPlanItem::getWorkId).collect(Collectors.toSet());
        Set<Long> stepIds = items.stream().map(DayPlanItem::getStepId).collect(Collectors.toSet());

        Map<Long, Work> works = workRepository.findAllById(workIds).stream()
                .collect(Collectors.toMap(Work::getId, Function.identity()));
        Map<Long, Step> steps = stepRepository.findAllById(stepIds).stream()
                .collect(Collectors.toMap(Step::getId, Function.identity()));

        List<TodayItemDto> result = new ArrayList<>();
        for (DayPlanItem item : items) {
            Work work = works.get(item.getWorkId());
            Step step = steps.get(item.getStepId());
            if (work == null || step == null) {
                continue;
            }
            result.add(new TodayItemDto(item.getId(), step.getId(), work.getId(), item.getPosition(),
                    work.getSubject(), work.getTitle(), step.getText(), step.getMinutes(), step.isDone()));
        }
        return result;
    }

    /** Добавить шаг в план вручную. */
    @Transactional
    public TodayItemDto add(Long stepId) {
        LocalDate today = today();
        Step step = stepRepository.findById(stepId)
                .orElseThrow(() -> new NotFoundException("шаг " + stepId + " не найден"));
        Work work = step.getWork();

        if (planRepository.existsByPlanDateAndStepId(today, stepId)) {
            throw new ConflictException("шаг уже в плане на сегодня");
        }
        if (planRepository.countByPlanDate(today) >= MAX_SIZE) {
            throw new ConflictException("в плане уже пять шагов — закрой что-нибудь, прежде чем добавлять");
        }
        if (step.isDone()) {
            throw new ConflictException("шаг уже закрыт");
        }

        DayPlanItem item = planRepository.save(
                new DayPlanItem(today, stepId, work.getId(), planRepository.maxPosition(today) + 1));
        return new TodayItemDto(item.getId(), stepId, work.getId(), item.getPosition(),
                work.getSubject(), work.getTitle(), step.getText(), step.getMinutes(), false);
    }

    /** Убрать пункт из плана: шаг при этом остаётся в работе. */
    @Transactional
    public void remove(Long itemId) {
        DayPlanItem item = planRepository.findById(itemId)
                .orElseThrow(() -> new NotFoundException("пункт плана " + itemId + " не найден"));
        planRepository.delete(item);
    }
}