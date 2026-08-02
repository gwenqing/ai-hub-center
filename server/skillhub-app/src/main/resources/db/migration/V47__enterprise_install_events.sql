-- V47__enterprise_install_events.sql
-- 企业扩展：安装事件与聚合统计
--
-- 设计要点：
-- 1. 下载由服务端直接记账；安装/升级/卸载由 CLI 回执上报。
-- 2. 每个事件携带 event_id 做幂等，防止 CLI 重试重复计数。
-- 3. 第一期用 PostgreSQL 原始事件 + 定时聚合，不引入 Kafka 或 OpenSearch。
-- 4. 表结构预留 resource_type 以便二三期 MCP / Plugin 复用。

-- ---------------------------------------------------------------------------
-- 原始安装事件
-- ---------------------------------------------------------------------------
CREATE TABLE install_event (
    id BIGSERIAL PRIMARY KEY,
    -- CLI 生成的去重键
    event_id VARCHAR(64) NOT NULL UNIQUE,
    event_type VARCHAR(32) NOT NULL
        CHECK (event_type IN ('DOWNLOAD', 'INSTALL', 'UPGRADE', 'UNINSTALL', 'CALL')),
    resource_type VARCHAR(32) NOT NULL DEFAULT 'SKILL'
        CHECK (resource_type IN ('SKILL', 'MCP', 'PLUGIN')),
    resource_id BIGINT NOT NULL,
    -- 安装的版本，DOWNLOAD 时为下载版本
    version_id BIGINT REFERENCES skill_version(id),
    -- 安装目标客户端（codex / claude-code / cursor / openclaw 等）
    client VARCHAR(64),
    -- 安装范围：USER / PROJECT，NULL 表示全局
    scope VARCHAR(32) CHECK (scope IN ('USER', 'PROJECT')),
    actor_user_id VARCHAR(128) REFERENCES user_account(id),
    -- CALL 事件关联的项目（第二期 MCP 使用）
    project_id BIGINT,
    -- CLI 客户端版本，用于兼容性分析
    cli_version VARCHAR(32),
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_install_event_resource ON install_event (resource_type, resource_id, event_type);
CREATE INDEX idx_install_event_occurred ON install_event (occurred_at);
CREATE INDEX idx_install_event_actor ON install_event (actor_user_id, occurred_at DESC);

COMMENT ON TABLE install_event IS '原始安装事件，DOWNLOAD 由服务端记，其余由 CLI 回执上报';
COMMENT ON COLUMN install_event.event_id IS 'CLI 生成的 UUID，用于幂等去重';

-- ---------------------------------------------------------------------------
-- 每日聚合统计（定时任务填充，读取无需 scan 原始事件）
-- ---------------------------------------------------------------------------
CREATE TABLE install_stats_daily (
    id BIGSERIAL PRIMARY KEY,
    stat_date DATE NOT NULL,
    resource_type VARCHAR(32) NOT NULL,
    resource_id BIGINT NOT NULL,
    -- 当天各事件类型的计数
    download_count BIGINT NOT NULL DEFAULT 0,
    install_count BIGINT NOT NULL DEFAULT 0,
    upgrade_count BIGINT NOT NULL DEFAULT 0,
    uninstall_count BIGINT NOT NULL DEFAULT 0,
    call_count BIGINT NOT NULL DEFAULT 0,
    -- 独立用户数（去重后）
    unique_users INTEGER NOT NULL DEFAULT 0,
    aggregated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (stat_date, resource_type, resource_id)
);

CREATE INDEX idx_stats_daily_resource ON install_stats_daily (resource_type, resource_id, stat_date DESC);
CREATE INDEX idx_stats_daily_date ON install_stats_daily (stat_date DESC);

COMMENT ON TABLE install_stats_daily IS '每日聚合统计，由定时任务从 install_event 汇总';

-- ---------------------------------------------------------------------------
-- 排行快照（按周期生成，供排行榜 API 直接读取）
-- ---------------------------------------------------------------------------
CREATE TABLE resource_ranking_snapshot (
    id BIGSERIAL PRIMARY KEY,
    period_type VARCHAR(16) NOT NULL CHECK (period_type IN ('DAILY', 'WEEKLY', 'MONTHLY', 'ALL_TIME')),
    period_label VARCHAR(16) NOT NULL,   -- 如 2026-08 / 2026-W31
    resource_type VARCHAR(32) NOT NULL,
    resource_id BIGINT NOT NULL,
    rank_type VARCHAR(32) NOT NULL
        CHECK (rank_type IN ('DOWNLOAD', 'INSTALL', 'CALL', 'RATING', 'TRENDING')),
    rank INTEGER NOT NULL,
    score NUMERIC(20, 4) NOT NULL DEFAULT 0,
    generated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (period_type, period_label, resource_type, resource_id, rank_type)
);

CREATE INDEX idx_ranking_snapshot_lookup ON resource_ranking_snapshot
    (resource_type, rank_type, period_type, period_label, rank);

COMMENT ON TABLE resource_ranking_snapshot IS '排行榜快照，由定时任务生成，排行榜 API 直接查询';
