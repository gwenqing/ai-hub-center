package com.iflytek.skillhub.domain.enterprise.external;

import jakarta.persistence.*;
import java.time.Clock;
import java.time.Instant;

/**
 * 已注册的外部 Skill 平台，每个平台由一个 {@code ExternalPlatformAdapter} 实现类对接。
 *
 * <p>认证配置以 AES 加密形式存入 {@code authConfigEncrypted}，不保存明文 token。
 * 解密由 {@code ExternalPlatformAuthService} 完成，domain 层不感知密钥。
 */
@Entity
@Table(name = "external_platform")
public class ExternalPlatform {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String slug;

    @Column(name = "display_name", nullable = false, length = 128)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(name = "sync_mode", nullable = false, length = 32)
    private SyncMode syncMode;

    @Column(name = "base_url", length = 512)
    private String baseUrl;

    /** AES 加密的 JSON 认证配置，不存明文凭据。 */
    @Column(name = "auth_config_encrypted", columnDefinition = "TEXT")
    private String authConfigEncrypted;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "last_sync_at")
    private Instant lastSyncAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ExternalPlatform() {
    }

    public ExternalPlatform(String slug, String displayName, SyncMode syncMode) {
        this.slug = slug;
        this.displayName = displayName;
        this.syncMode = syncMode;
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
    public SyncMode getSyncMode() { return syncMode; }
    public String getBaseUrl() { return baseUrl; }
    public String getAuthConfigEncrypted() { return authConfigEncrypted; }
    public boolean isEnabled() { return enabled; }
    public Instant getLastSyncAt() { return lastSyncAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    public void setAuthConfigEncrypted(String authConfigEncrypted) { this.authConfigEncrypted = authConfigEncrypted; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public void setLastSyncAt(Instant lastSyncAt) { this.lastSyncAt = lastSyncAt; }
    public void setSyncMode(SyncMode syncMode) { this.syncMode = syncMode; }
}
