package ru.dolg.profile;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Контроллер не ходит в репозиторий: только сервис и DTO.
 * GET отдаёт 204, пока профиля нет — фронту не нужно различать «пусто» и «ошибка».
 */
@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService service;

    public ProfileController(ProfileService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<ProfileDto> get() {
        return service.find()
                .map(profile -> ResponseEntity.ok(ProfileDto.from(profile)))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping
    public ProfileDto save(@Valid @RequestBody ProfileRequest request) {
        return ProfileDto.from(service.save(request));
    }
}
