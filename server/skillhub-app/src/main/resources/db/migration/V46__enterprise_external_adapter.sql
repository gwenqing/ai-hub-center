-- V46__enterprise_external_adapter.sql
-- 企业扩展：外部 Skill 平台接入
--
-- 设计要点：
-- 1. 外部平台元数据由后端适配器同步，不手动维护。
-- 2. 本地 Skill 与外部条目通过 external_skill_mapping 关联，不按名称匹配。
-- 3. 支持三种同步模式：只读索引（INDEX_ONLY）、本地镜像（MIRROR）、对外推送（PUSH）。

-- ---------------------------------------------------------------------------
-- 外部平台注册表
-- ---------------------------------------------------------------------------
CREATE TABLE external_platform (
    id BIGSERIAL PRIMARY KEY,
    slug VARCHAR(64) NOT NULL UNIQUE,
    display_name VARCHAR(128) NOT NULL,
    -- INDEX_ONLY: 只同步元数据，安装时从来源下载
    -- MIRROR:     同步元数据 + ZIP 到本地对象存储
    -- PUSH:       本平台发布后同步推送到目标平台
    sync_mode VARCHAR(32) NOT NULL CHECK (sync_mode IN ('INDEX_ONLY', 'MIRROR', 'PUSH')),
    base_url VARCHAR(512),
    -- 认证配置（AES 加密的 JSON，不存明文 token）
    auth_config_encrypted TEXT,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    -- 最近一次全量同步时间
    last_sync_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

COMMENT ON TABLE external_platform IS '外部 Skill 平台注册，每个平台由一个适配器实现';
COMMENT ON COLUMN external_platform.auth_config_encrypted IS '认证配置，AES 加密存储，不存明文凭据';

-- ---------------------------------------------------------------------------
-- 外部 Skill 与本地 Skill 的映射
-- ---------------------------------------------------------------------------
CREATE TABLE external_skill_mapping (
    id BIGSERIAL PRIMARY KEY,
    platform_id BIGINT NOT NULL REFERENCES external_platform(id),
    -- 来源平台的 Skill 唯一标识（非名称）
    external_skill_id VARCHAR(256) NOT NULL,
    external_version VARCHAR(64),
    -- 对应的本地 Skill（MIRROR 模式下必填，INDEX_ONLY 可选）
    local_skill_id BIGINT REFERENCES skill(id),
    -- 外部 Skill 包体的 SHA-256，用于检测内容变更
    content_sha256 VARCHAR(64),
    -- PENDING: 待同步  IN_PROGRESS: 同步中  SYNCED: 已完成  FAILED: 失败  SKIPPED: 主动跳过
    sync_status VARCHAR(32) NOT NULL DEFAULT 'PENDING'
        CHECK (sync_status IN ('PENDING', 'IN_PROGRESS', 'SYNCED', 'FAILED', 'SKIPPED')),
    sync_error TEXT,
    last_sync_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (platform_id, external_skill_id, external_version)
);

CREATE INDEX idx_esm_platform_status ON external_skill_mapping (platform_id, sync_status);
CREATE INDEX idx_esm_local_skill ON external_skill_mapping (local_skill_id) WHERE local_skill_id IS NOT NULL;

COMMENT ON TABLE external_skill_mapping IS '外部 Skill 与本地 Skill 的映射，通过来源平台 + 外部 ID 唯一定位';
COMMENT ON COLUMN external_skill_mapping.external_skill_id IS '来源平台的唯一标识，不使用名称匹配';

-- ---------------------------------------------------------------------------
-- 同步作业日志
-- ---------------------------------------------------------------------------
CREATE TABLE platform_sync_job (
    id BIGSERIAL PRIMARY KEY,
    platform_id BIGINT NOT NULL REFERENCES external_platform(id),
    -- FULL: 全量  INCREMENTAL: 增量
    job_type VARCHAR(32) NOT NULL CHECK (job_type IN ('FULL', 'INCREMENTAL')),
    status VARCHAR(32) NOT NULL DEFAULT 'RUNNING'
        CHECK (status IN ('RUNNING', 'COMPLETED', 'FAILED', 'CANCELLED')),
    total_items INTEGER,
    synced_items INTEGER NOT NULL DEFAULT 0,
    failed_items INTEGER NOT NULL DEFAULT 0,
    error_summary TEXT,
    started_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    finished_at TIMESTAMPTZ
);

CREATE INDEX idx_sync_job_platform ON platform_sync_job (platform_id, started_at DESC);

COMMENT ON TABLE platform_sync_job IS '外部平台同步作业记录';
