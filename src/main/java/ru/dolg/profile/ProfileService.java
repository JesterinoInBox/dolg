package ru.dolg.profile;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Единственное место, которое знает, что профиль в базе ровно один. */
@Service
@Transactional(readOnly = true)
public class ProfileService {

    private final ProfileRepository repository;

    public ProfileService(ProfileRepository repository) {
        this.repository = repository;
    }

    public Optional<Profile> find() {
        return repository.findById(Profile.SINGLE_ID);
    }

    /** PUT создаёт строку, если её ещё нет: идемпотентно для клиента. */
    @Transactional
    public Profile save(ProfileRequest request) {
        Profile profile = repository.findById(Profile.SINGLE_ID).orElseGet(Profile::new);
        profile.setName(request.name().trim());
        profile.setGroupName(trimToNull(request.groupName()));
        profile.setUniversity(trimToNull(request.university()));
        return repository.save(profile);
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
