package ru.dolg.work;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.dolg.step.DecomposeResult;
import ru.dolg.step.DecompositionService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/works")
public class WorkController {

    private final WorkService service;
    private final DecompositionService decomposition;

    public WorkController(WorkService service, DecompositionService decomposition) {
        this.service = service;
        this.decomposition = decomposition;
    }

    @GetMapping
    public List<WorkDto> list(@RequestParam(required = false) WorkStatus status,
                              @RequestParam(required = false) String subject) {
        return service.list(status, subject);
    }

    @GetMapping("/{id}")
    public WorkDto find(@PathVariable Long id) {
        return service.find(id);
    }

    /** 201 + Location: клиенту не нужно угадывать, откуда читать созданное. */
    @PostMapping
    public ResponseEntity<WorkDto> create(@Valid @RequestBody WorkRequest request) {
        WorkDto created = service.create(request);
        return ResponseEntity.created(URI.create("/api/works/" + created.id())).body(created);
    }

    /**
     * Черновик шагов: ничего не сохраняет, клиент показывает его на правку.
     * {@code replace=true} — когда шаги уже есть и пользователь просит заново.
     */
    @PostMapping("/{id}/decompose")
    public DecomposeResult decompose(@PathVariable Long id,
                                     @RequestParam(defaultValue = "false") boolean replace) {
        return decomposition.decompose(id, replace);
    }
}
