package com.iflytek.skillhub.domain.enterprise.category;

import jakarta.persistence.*;
import java.time.Clock;
import java.time.Instant;

/**
 * 分类维度，如：人员角色、软件工程阶段、技术栈。
 *
 * <p>SYSTEM 维度由平台预置，不可删除；USER 维度由管理员在界面上维护。
 */
@Entity
@Table(name = "category_dimension")
public class CategoryDimension {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String slug;

    @Column(name = "display_name", nullable = false, length = 128)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private CategoryDimensionType type = CategoryDimensionType.SYSTEM;

    /** 是否允许一个 Skill 在此维度选择多个分类项。 */
    @Column(name = "multi_value", nullable = false)
    private boolean multiValue = true;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "created_by", length = 128)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CategoryDimension() {
    }

    public CategoryDimension(String slug, String displayName, CategoryDimensionType type,
                             boolean multiValue, int sortOrder, String createdBy) {
        this.slug = slug;
        this.displayName = displayName;
        this.type = type;
        this.multiValue = multiValue;
        this.sortOrder = sortOrder;
        this.createdBy = createdBy;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now(Clock.systemUTC());
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now(Clock.systemUTC());
    }

    public Long getId() { return id; }
    public String getSlug() { return slug; }
    public String getDisplayName() { return displayName; }
    public CategoryDimensionType getType() { return type; }
    public boolean isMultiValue() { return multiValue; }
    public int getSortOrder() { return sortOrder; }
    public boolean isEnabled() { return enabled; }
    public String getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public void setMultiValue(boolean multiValue) { this.multiValue = multiValue; }
}
