-- V49__namespace_org_hierarchy.sql
-- 统一组织层级：部门/项目直接映射到 namespace，废弃独立的 org_unit / org_membership 表。
--
-- 设计要点：
-- 1. namespace.type 扩展为四种：GLOBAL / DEPARTMENT / PROJECT / PERSONAL
--    原有 TEAM 类型保留为过渡期旧值，由后续 V50 迁移数据后再 drop。
-- 2. namespace.parent_id 支持部门树（PROJECT 挂在 DEPARTMENT 下，DEPARTMENT 可多级嵌套）。
-- 3. namespace.path 物化祖先路径（/1/8/23/），一次查询命中整条部门链。
-- 4. namespace.external_id 作为公司 RAM 同步的幂等键。
-- 5. AclSubjectType：PROJECT / DEPARTMENT 两种 subject 统一为 NAMESPACE，
--    resource_acl.subject_id 一律引用 namespace.id。

-- ---------------------------------------------------------------------------
-- namespace 表扩展
-- ---------------------------------------------------------------------------
ALTER TABLE namespace
    ADD COLUMN IF NOT EXISTS parent_id   BIGINT       REFERENCES namespace(id),
    ADD COLUMN IF NOT EXISTS path        VARCHAR(1024) NOT NULL DEFAULT '/',
    ADD COLUMN IF NOT EXISTS external_id VARCHAR(128),
    ADD COLUMN IF NOT EXISTS synced_at   TIMESTAMPTZ;

-- 旧 TEAM 类型行保持 type='TEAM'，V50 负责迁移后更新为 DEPARTMENT 或 PROJECT
ALTER TABLE namespace
    DROP CONSTRAINT IF EXISTS ck_namespace_type;

ALTER TABLE namespace
    ADD CONSTRAINT ck_namespace_type
    CHECK (type IN ('GLOBAL', 'TEAM', 'DEPARTMENT', 'PROJECT', 'PERSONAL'));

CREATE UNIQUE INDEX IF NOT EXISTS uk_namespace_external
    ON namespace (external_id) WHERE external_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_namespace_parent ON namespace (parent_id);
CREATE INDEX IF NOT EXISTS idx_namespace_path   ON namespace (path);
CREATE INDEX IF NOT EXISTS idx_namespace_type   ON namespace (type);

COMMENT ON COLUMN namespace.parent_id   IS 'DEPARTMENT 树的父节点；PROJECT 挂在所属 DEPARTMENT 下';
COMMENT ON COLUMN namespace.path        IS '物化祖先路径 /id/id/，用于部门链一次查询';
COMMENT ON COLUMN namespace.external_id IS '公司 RAM 中的唯一标识，同步的幂等键';

-- ---------------------------------------------------------------------------
-- resource_acl subject_type 扩展：增加 NAMESPACE，兼容保留旧值
-- ---------------------------------------------------------------------------
ALTER TABLE resource_acl
    DROP CONSTRAINT IF EXISTS resource_acl_subject_type_check;

ALTER TABLE resource_acl
    ADD CONSTRAINT resource_acl_subject_type_check
    CHECK (subject_type IN ('USER', 'NAMESPACE', 'PROJECT', 'DEPARTMENT'));

COMMENT ON COLUMN resource_acl.subject_id IS
    'USER 时为 user_account.id；NAMESPACE/PROJECT/DEPARTMENT 时为 namespace.id 文本形式';

-- ---------------------------------------------------------------------------
-- namespace_member.role 扩展：增加 VIEWER
-- ---------------------------------------------------------------------------
ALTER TABLE namespace_member
    DROP CONSTRAINT IF EXISTS namespace_member_role_check;

-- role 字段为 VARCHAR，无需修改列定义，直接放宽约束即可
COMMENT ON COLUMN namespace_member.role IS
    'OWNER | ADMIN | MEMBER | VIEWER — VIEWER 只读/安装，DEPARTMENT/PROJECT type namespace 成员由外部同步写入';
