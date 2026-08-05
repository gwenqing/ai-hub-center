package com.iflytek.skillhub.dto.cli;

public record CliResolveResponse(
        Long skillId,
        String namespace,
        String slug,
        String version,
        Long versionId,
        String fingerprint,
        String downloadUrl
) {}
