package com.iflytek.skillhub.domain.enterprise.external;

import jakarta.persistence.*;
import java.time.Clock;
import java.time.Instant;

/**
 * 外部平台 Skill 与本地 Skill 的对应关系。
 *
 * <p>通过 {@code platformId + externalSkillId + externalVersion} 唯一定位，
 * 不使用名称匹配，防止同名 Skill 串扰。
 */
@Entity
@Table(name = "external_skill_mapping")
public class ExternalSkillMapping {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "platform_id", nullable = false)
    private Long platformId;

    @Column(name = "external_skill_id", nullable = false, length = 256)
    private String externalSkillId;

    @Column(name = "external_version", length = 64)
    private String externalVersion;

    @Column(name = "local_skill_id")
    private Long localSkillId;

    @Column(name = "content_sha256", length = 64)
    private String contentSha256;

    @Enumerated(EnumType.STRING)
    @Column(name = "sync_status", nullable = false, length = 32)
    private SyncStatus syncStatus = SyncStatus.PENDING;

    @Column(name = "sync_error", columnDefinition = "TEXT")
    private String syncError;

    @Column(name = "last_sync_at")
    private Instant lastSyncAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ExternalSkillMapping() {
    }

    public ExternalSkillMapping(Long platformId, String externalSkillId, String externalVersion) {
        this.platformId = platformId;
        this.externalSkillId = externalSkillId;
        this.externalVersion = externalVersion;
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

    public void markSynced(Long localSkillId, String contentSha256) {
        this.localSkillId = localSkillId;
        this.contentSha256 = contentSha256;
        this.syncStatus = SyncStatus.SYNCED;
        this.syncError = null;
        this.lastSyncAt = Instant.now(Clock.systemUTC());
    }

    public void markFailed(String error) {
        this.syncStatus = SyncStatus.FAILED;
        this.syncError = error;
        this.lastSyncAt = Instant.now(Clock.systemUTC());
    }

    public Long getId() { return id; }
    public Long getPlatformId() { return platformId; }
    public String getExternalSkillId() { return externalSkillId; }
    public String getExternalVersion() { return externalVersion; }
    public Long getLocalSkillId() { return localSkillId; }
    public String getContentSha256() { return contentSha256; }
    public SyncStatus getSyncStatus() { return syncStatus; }
    public String getSyncError() { return syncError; }
    public Instant getLastSyncAt() { return lastSyncAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setSyncStatus(SyncStatus syncStatus) { this.syncStatus = syncStatus; }
    public void setLocalSkillId(Long localSkillId) { this.localSkillId = localSkillId; }
}
