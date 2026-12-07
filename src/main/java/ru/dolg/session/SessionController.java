package ru.dolg.session;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SessionController {

    private final SessionService sessions;

    public SessionController(SessionService sessions) {
        this.sessions = sessions;
    }

    @PostMapping("/api/works/{workId}/sessions")
    public SessionDto start(@PathVariable Long workId,
                            @Valid @RequestBody(required = false) SessionStartRequest request) {
        return sessions.start(workId, request);
    }

    @GetMapping("/api/works/{workId}/session")
    public ResponseEntity<SessionDto> active(@PathVariable Long workId) {
        SessionDto active = sessions.active(workId);
        return active == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(active);
    }

    @PatchMapping("/api/sessions/{id}")
    public ResponseEntity<?> act(@PathVariable Long id, @Valid @RequestBody SessionActionRequest request) {
        return switch (request.action()) {
            case "pause" -> ResponseEntity.ok(sessions.pause(id));
            case "resume" -> ResponseEntity.ok(sessions.resume(id));
            case "complete" -> ResponseEntity.ok(sessions.complete(id));
            case "cancel" -> {
                sessions.cancel(id);
                yield ResponseEntity.noContent().build();
            }
            default -> ResponseEntity.badRequest().build();
        };
    }
}