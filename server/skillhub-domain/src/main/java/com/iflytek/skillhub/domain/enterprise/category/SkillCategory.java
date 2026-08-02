package com.iflytek.skillhub.domain.enterprise.category;

import jakarta.persistence.*;
import java.time.Clock;
import java.time.Instant;

/**
 * Skill 与分类项的多对多关联。
 * 一个 Skill 可同时归属多个维度、多个分类项。
 */
@Entity
@Table(name = "skill_category")
public class SkillCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "skill_id", nullable = false)
    private Long skillId;

    @Column(name = "category_item_id", nullable = false)
    private Long categoryItemId;

    @Column(name = "created_by", length = 128)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected SkillCategory() {
    }

    public SkillCategory(Long skillId, Long categoryItemId, String createdBy) {
        this.skillId = skillId;
        this.categoryItemId = categoryItemId;
        this.createdBy = createdBy;
    }

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now(Clock.systemUTC());
    }

    public Long getId() { return id; }
    public Long getSkillId() { return skillId; }
    public Long getCategoryItemId() { return categoryItemId; }
    public String getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
}
