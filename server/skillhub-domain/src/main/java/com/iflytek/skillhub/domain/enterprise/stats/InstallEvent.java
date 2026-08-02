package com.iflytek.skillhub.domain.enterprise.stats;

import com.iflytek.skillhub.domain.enterprise.ResourceType;
import jakarta.persistence.*;
import java.time.Clock;
import java.time.Instant;

/**
 * 原始安装事件。
 *
 * <p>DOWNLOAD 由服务端在下载接口直接写入；
 * INSTALL / UPGRADE / UNINSTALL 由 CLI 安装完成后回执上报；
 * CALL 在第二期 MCP Runtime 接入时启用。
 *
 * <p>{@code eventId} 为 CLI 生成的 UUID，用于幂等去重，服务端收到重复 eventId 时静默忽略。
 */
@Entity
@Table(name = "install_event")
public class InstallEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** CLI 生成的去重键，服务端收到重复值时静默忽略。 */
    @Column(name = "event_id", nullable = false, unique = true, length = 64)
    private String eventId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 32)
    private InstallEventType eventType;

    @Enumerated(EnumType.STRING)
    @Column(name = "resource_type", nullable = false, length = 32)
    private ResourceType resourceType = ResourceType.SKILL;

    @Column(name = "resource_id", nullable = false)
    private Long resourceId;

    @Column(name = "version_id")
    private Long versionId;

    /** 安装目标客户端，如 codex / claude-code / cursor / openclaw。 */
    @Column(length = 64)
    private String client;

    /** 安装范围：USER / PROJECT；null 表示全局。 */
    @Column(length = 32)
    private String scope;

    @Column(name = "actor_user_id", length = 128)
    private String actorUserId;

    /** 第二期：CALL 事件关联的项目 ID。 */
    @Column(name = "project_id")
    private Long projectId;

    @Column(name = "cli_version", length = 32)
    private String cliVersion;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    protected InstallEvent() {
    }

    public InstallEvent(String eventId, InstallEventType eventType, ResourceType resourceType,
                        Long resourceId, Long versionId, String actorUserId) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.resourceType = resourceType;
        this.resourceId = resourceId;
        this.versionId = versionId;
        this.actorUserId = actorUserId;
    }

    @PrePersist
    protected void onCreate() {
        if (occurredAt == null) {
            occurredAt = Instant.now(Clock.systemUTC());
        }
    }

    public Long getId() { return id; }
    public String getEventId() { return eventId; }
    public InstallEventType getEventType() { return eventType; }
    public ResourceType getResourceType() { return resourceType; }
    public Long getResourceId() { return resourceId; }
    public Long getVersionId() { return versionId; }
    public String getClient() { return client; }
    public String getScope() { return scope; }
    public String getActorUserId() { return actorUserId; }
    public Long getProjectId() { return projectId; }
    public String getCliVersion() { return cliVersion; }
    public Instant getOccurredAt() { return occurredAt; }

    public void setClient(String client) { this.client = client; }
    public void setScope(String scope) { this.scope = scope; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public void setCliVersion(String cliVersion) { this.cliVersion = cliVersion; }
    public void setOccurredAt(Instant occurredAt) { this.occurredAt = occurredAt; }
}
