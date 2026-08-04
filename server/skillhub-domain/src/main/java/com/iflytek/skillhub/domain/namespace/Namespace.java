package com.iflytek.skillhub.domain.namespace;

import jakarta.persistence.*;
import java.time.Clock;
import java.time.Instant;

@Entity
@Table(name = "namespace")
public class Namespace {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String slug;

    @Column(name = "display_name", nullable = false, length = 128)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private NamespaceStatus status = NamespaceStatus.ACTIVE;

    @Column(length = 512)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private NamespaceType type = NamespaceType.DEPARTMENT;

    @Column(name = "parent_id")
    private Long parentId;

    /** 物化祖先路径，形如 /1/8/23/，根节点为 /。 */
    @Column(nullable = false, length = 1024)
    private String path = "/";

    /** 公司 RAM 中的唯一标识，同步的幂等键；手动创建的 namespace 为 null。 */
    @Column(name = "external_id", length = 128)
    private String externalId;

    /** 绑定的 inoai 部门 ID，对应 hr_depts.dept_id。 */
    @Column(name = "bind_dept_id", length = 255)
    private String bindDeptId;

    /** 绑定部门的完整路径，对应 hr_depts.dept_lvl_all_id。 */
    @Column(name = "bind_dept_path", length = 255)
    private String bindDeptPath;

    @Column(name = "synced_at")
    private Instant syncedAt;

    @Column(name = "avatar_url", length = 512)
    private String avatarUrl;

    @Column(name = "created_by")
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Namespace() {}

    public Namespace(String slug, String displayName, String createdBy) {
        this.slug = slug;
        this.displayName = displayName;
        this.createdBy = createdBy;
    }

    /** 根据父节点路径和本节点 id 计算物化路径，在 persist 后调用。 */
    public void buildPath(String parentPath) {
        this.path = (parentPath == null || parentPath.isEmpty() ? "/" : parentPath) + id + "/";
    }

    @PrePersist
    void prePersist() {
        this.createdAt = Instant.now(Clock.systemUTC());
        this.updatedAt = this.createdAt;
    }

    @PreUpdate
    void preUpdate() {
        this.updatedAt = Instant.now(Clock.systemUTC());
    }

    public Long getId() { return id; }
    public String getSlug() { return slug; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public NamespaceStatus getStatus() { return status; }
    public void setStatus(NamespaceStatus status) { this.status = status; }
    public NamespaceType getType() { return type; }
    public void setType(NamespaceType type) { this.type = type; }
    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }
    public String getPath() { return path; }
    public void setPath(String path) { this.path = path; }
    public String getExternalId() { return externalId; }
    public void setExternalId(String externalId) { this.externalId = externalId; }
    public String getBindDeptId() { return bindDeptId; }
    public void setBindDeptId(String bindDeptId) { this.bindDeptId = bindDeptId; }
    public String getBindDeptPath() { return bindDeptPath; }
    public void setBindDeptPath(String bindDeptPath) { this.bindDeptPath = bindDeptPath; }
    public Instant getSyncedAt() { return syncedAt; }
    public void setSyncedAt(Instant syncedAt) { this.syncedAt = syncedAt; }
    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }
    public String getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
