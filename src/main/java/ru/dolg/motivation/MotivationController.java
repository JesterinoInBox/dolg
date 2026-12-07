package ru.dolg.motivation;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MotivationController {

    private final MotivationService motivation;

    public MotivationController(MotivationService motivation) {
        this.motivation = motivation;
    }

    @GetMapping("/api/motivation")
    public MotivationDto current() {
        return motivation.snapshot();
    }
}