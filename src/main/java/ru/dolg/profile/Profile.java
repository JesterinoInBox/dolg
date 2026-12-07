package ru.dolg.profile;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * Профиль — ровно одна строка (D1: без авторизации, один человек на одной
 * машине). Идентификатор всегда {@link #SINGLE_ID}, поэтому «второй профиль»
 * создать нельзя даже случайно.
 */
@Entity
@Table(name = "profile")
public class Profile {

    public static final long SINGLE_ID = 1L;

    @Id
    private Long id = SINGLE_ID;

    @NotBlank
    @Size(max = 120)
    @Column(nullable = false, length = 120)
    private String name;

    @Size(max = 60)
    @Column(name = "group_name", length = 60)
    private String groupName;

    @Size(max = 200)
    @Column(length = 200)
    private String university;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getGroupName() {
        return groupName;
    }

    public void setGroupName(String groupName) {
        this.groupName = groupName;
    }

    public String getUniversity() {
        return university;
    }

    public void setUniversity(String university) {
        this.university = university;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
