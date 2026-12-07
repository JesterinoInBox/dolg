package ru.dolg.today;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/today")
public class TodayController {

    private final TodayService todayService;

    public TodayController(TodayService todayService) {
        this.todayService = todayService;
    }

    @GetMapping
    public List<TodayItemDto> today() {
        return todayService.todayPlan();
    }

    @PostMapping("/items")
    public TodayItemDto add(@Valid @RequestBody TodayItemRequest request) {
        return todayService.add(request.stepId());
    }

    @DeleteMapping("/items/{id}")
    public ResponseEntity<Void> remove(@PathVariable Long id) {
        todayService.remove(id);
        return ResponseEntity.noContent().build();
    }
}