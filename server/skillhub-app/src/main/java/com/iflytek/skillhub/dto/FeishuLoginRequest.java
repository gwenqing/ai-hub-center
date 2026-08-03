package com.iflytek.skillhub.dto;

import jakarta.validation.constraints.NotBlank;

public record FeishuLoginRequest(
        @NotBlank String code,
        @NotBlank String state) {}
