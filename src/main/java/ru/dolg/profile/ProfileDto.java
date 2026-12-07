package ru.dolg.profile;

import java.time.LocalDateTime;

/** То, что отдаём в JSON: без сущности, без служебных полей. */
public record ProfileDto(
        Long id,
        String name,
        String groupName,
        String university,
        LocalDateTime createdAt
) {
    public static ProfileDto from(Profile profile) {
        return new ProfileDto(
                profile.getId(),
                profile.getName(),
                profile.getGroupName(),
                profile.getUniversity(),
                profile.getCreatedAt()
        );
    }
}
