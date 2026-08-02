-- V48__skill_install_call_counters.sql
-- 在 skill 表上增加安装量和调用量冗余计数器，用于排行榜排序。
-- 数值由 InstallEvent 触发异步累加（与 download_count 逻辑一致）。
-- 定时任务每日从 install_stats_daily 对账修正，保证最终一致。

ALTER TABLE skill
    ADD COLUMN IF NOT EXISTS install_count BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS call_count    BIGINT NOT NULL DEFAULT 0;

CREATE INDEX IF NOT EXISTS idx_skill_install_count ON skill (install_count DESC, updated_at DESC, id DESC);
CREATE INDEX IF NOT EXISTS idx_skill_call_count    ON skill (call_count    DESC, updated_at DESC, id DESC);

COMMENT ON COLUMN skill.install_count IS 'CLI INSTALL 事件累加，定时任务对账';
COMMENT ON COLUMN skill.call_count    IS 'CLI CALL  事件累加，定时任务对账';
