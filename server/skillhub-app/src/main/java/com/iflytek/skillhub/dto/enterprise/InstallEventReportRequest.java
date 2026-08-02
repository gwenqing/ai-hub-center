package com.iflytek.skillhub.dto.enterprise;

import com.iflytek.skillhub.domain.enterprise.stats.InstallEventType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * CLI 安装回执上报请求。
 *
 * <p>{@code eventId} 由 CLI 生成（建议 UUID v4），服务端据此幂等去重，
 * 重复上报静默忽略，不会重复计数。
 */
public record InstallEventReportRequest(
        @NotBlank
        @Size(max = 64)
        String eventId,

        /** INSTALL / UPGRADE / UNINSTALL / CALL。DOWNLOAD 由服务端自行记账，不接受客户端上报。 */
        @NotBlank
        @Pattern(regexp = "INSTALL|UPGRADE|UNINSTALL|CALL")
        String eventType,

        /** 安装的版本 ID，可选。 */
        Long versionId,

        /** 目标客户端标识，如 claude-code / codex / cursor / openclaw。 */
        @Size(max = 64)
        String client,

        /** USER 或 PROJECT，可选。 */
        @Pattern(regexp = "USER|PROJECT")
        String scope,

        /** 上报方 CLI 版本，用于兼容性分析。 */
        @Size(max = 32)
        String cliVersion
) {
    public InstallEventType toEventType() {
        return InstallEventType.valueOf(eventType);
    }

    /** null-safe scope normalizer. */
    public String normalizedScope() {
        return (scope != null && !scope.isBlank()) ? scope : null;
    }
}

