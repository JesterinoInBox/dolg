package ru.dolg.step;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class StepController {

    private final StepService service;

    public StepController(StepService service) {
        this.service = service;
    }

    @GetMapping("/works/{workId}/steps")
    public List<StepDto> list(@PathVariable Long workId) {
        return service.list(workId);
    }

    @PutMapping("/works/{workId}/steps")
    public List<StepDto> replace(@PathVariable Long workId, @Valid @RequestBody StepsRequest request) {
        return service.replace(workId, request);
    }

    @PatchMapping("/steps/{stepId}")
    public StepDto setDone(@PathVariable Long stepId, @Valid @RequestBody StepDoneRequest request) {
        return service.setDone(stepId, request.done());
    }
}
