package com.iflytek.skillhub.domain.enterprise.category;

import jakarta.persistence.*;
import java.time.Clock;
import java.time.Instant;

/**
 * 分类项，归属于某个维度，如：后端开发（role）、代码评审（sdlc）、Java（tech-stack）。
 */
@Entity
@Table(name = "category_item")
public class CategoryItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "dimension_id", nullable = false)
    private Long dimensionId;

    @Column(nullable = false, length = 64)
    private String slug;

    @Column(name = "display_name", nullable = false, length = 128)
    private String displayName;

    @Column(length = 256)
    private String icon;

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

    protected CategoryItem() {
    }

    public CategoryItem(Long dimensionId, String slug, String displayName, int sortOrder, String createdBy) {
        this.dimensionId = dimensionId;
        this.slug = slug;
        this.displayName = displayName;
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
    public Long getDimensionId() { return dimensionId; }
    public String getSlug() { return slug; }
    public String getDisplayName() { return displayName; }
    public String getIcon() { return icon; }
    public int getSortOrder() { return sortOrder; }
    public boolean isEnabled() { return enabled; }
    public String getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public void setIcon(String icon) { this.icon = icon; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
}
