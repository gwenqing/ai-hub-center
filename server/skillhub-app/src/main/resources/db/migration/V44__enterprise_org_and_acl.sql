-- V44__enterprise_org_and_acl.sql
-- 企业扩展：组织单元（项目/部门）与资源级 ACL
--
-- 设计要点：
-- 1. 组织关系（项目、部门）的权威来源是公司 RAM，本表只做同步缓存，便于查询和离线鉴权。
-- 2. resource_acl 只保存"资源 -> 主体"的授权关系，不保存组织本身的层级语义。
-- 3. skill.visibility 扩展为四级：PERSONAL / PROJECT / DEPARTMENT / PUBLIC。
--    原有 PRIVATE / NAMESPACE_ONLY 保留为底层能力，通过数据迁移映射到新语义。

-- ---------------------------------------------------------------------------
-- 组织单元：项目与部门
-- ---------------------------------------------------------------------------
CREATE TABLE org_unit (
    id BIGSERIAL PRIMARY KEY,
    -- 公司 RAM 中的唯一标识，同步的幂等键
    external_id VARCHAR(128) NOT NULL,
    type VARCHAR(32) NOT NULL CHECK (type IN ('PROJECT', 'DEPARTMENT')),
    slug VARCHAR(128) NOT NULL,
    display_name VARCHAR(256) NOT NULL,
    -- 部门树的父节点；项目通常挂在某个部门下
    parent_id BIGINT REFERENCES org_unit(id),
    -- 物化的祖先路径，形如 /1/8/23/，用于一次查询命中整条部门链
    path VARCHAR(1024) NOT NULL DEFAULT '/',
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'ARCHIVED')),
    synced_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (type, external_id)
);

CREATE UNIQUE INDEX uk_org_unit_type_slug ON org_unit (type, slug);
CREATE INDEX idx_org_unit_parent ON org_unit (parent_id);
CREATE INDEX idx_org_unit_path ON org_unit (path);
CREATE INDEX idx_org_unit_status_type ON org_unit (status, type);

COMMENT ON TABLE org_unit IS '项目/部门组织单元，来源为公司 RAM，本地只做同步缓存';
COMMENT ON COLUMN org_unit.path IS '物化祖先路径 /id/id/，用于部门链一次性查询';

-- ---------------------------------------------------------------------------
-- 用户与组织单元的成员关系
-- ---------------------------------------------------------------------------
CREATE TABLE org_membership (
    id BIGSERIAL PRIMARY KEY,
    user_id VARCHAR(128) NOT NULL REFERENCES user_account(id),
    org_unit_id BIGINT NOT NULL REFERENCES org_unit(id) ON DELETE CASCADE,
    -- MEMBER 普通成员，MANAGER 可代表该组织审核与维护
    role VARCHAR(32) NOT NULL DEFAULT 'MEMBER' CHECK (role IN ('MEMBER', 'MANAGER')),
    -- TRUE 表示用户的主属部门，用于默认发布范围
    primary_unit BOOLEAN NOT NULL DEFAULT FALSE,
    synced_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (user_id, org_unit_id)
);

CREATE INDEX idx_org_membership_user ON org_membership (user_id);
CREATE INDEX idx_org_membership_org_unit ON org_membership (org_unit_id);

COMMENT ON TABLE org_membership IS '用户所属项目/部门，来源为公司 RAM';

-- ---------------------------------------------------------------------------
-- 资源 ACL
-- ---------------------------------------------------------------------------
-- resource_type 预留 MCP / PLUGIN，二三期复用同一张表。
CREATE TABLE resource_acl (
    id BIGSERIAL PRIMARY KEY,
    resource_type VARCHAR(32) NOT NULL CHECK (resource_type IN ('SKILL', 'MCP', 'PLUGIN')),
    resource_id BIGINT NOT NULL,
    subject_type VARCHAR(32) NOT NULL CHECK (subject_type IN ('USER', 'PROJECT', 'DEPARTMENT')),
    -- USER 时为 user_account.id，PROJECT / DEPARTMENT 时为 org_unit.id 的文本形式
    subject_id VARCHAR(128) NOT NULL,
    permission VARCHAR(32) NOT NULL CHECK (permission IN ('VIEW', 'INSTALL', 'MAINTAIN', 'REVIEW')),
    granted_by VARCHAR(128) REFERENCES user_account(id),
    -- NULL 表示长期有效
    expires_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (resource_type, resource_id, subject_type, subject_id, permission)
);

CREATE INDEX idx_resource_acl_resource ON resource_acl (resource_type, resource_id);
CREATE INDEX idx_resource_acl_subject ON resource_acl (subject_type, subject_id, permission);
CREATE INDEX idx_resource_acl_expires ON resource_acl (expires_at) WHERE expires_at IS NOT NULL;

COMMENT ON TABLE resource_acl IS '资源级授权关系，二三期 MCP/Plugin 复用';
COMMENT ON COLUMN resource_acl.subject_id IS 'USER 为 user_account.id；PROJECT/DEPARTMENT 为 org_unit.id 文本';

-- ---------------------------------------------------------------------------
-- Skill 四级可见范围
-- ---------------------------------------------------------------------------
-- 重要设计决策：不改写原有 skill.visibility 的取值。
--
-- 原有 visibility（PUBLIC / NAMESPACE_ONLY / PRIVATE）被 SkillVisibility 枚举、
-- VisibilityChecker、搜索模块和 CLI 大量引用。改写取值会导致 EnumType.STRING
-- 反序列化失败，且波及数百个既有测试。
--
-- 技术方案文档 §5.2 明确"原有 NAMESPACE_ONLY 可以保留为底层能力，但业务层需要
-- 明确绑定项目或部门"，因此这里：
--   - visibility       保持为底层存储与检索字段，语义不变
--   - visibility_scope 新增为业务层权威字段，表达企业四级范围
--   - owner_org_unit_id 绑定 PROJECT / DEPARTMENT 的具体组织
--
-- 两个字段由应用层 EnterpriseVisibilityResolver 保持同步，写入路径以
-- visibility_scope 为准，再投影到 visibility 供既有查询复用。
ALTER TABLE skill
    ADD COLUMN owner_org_unit_id BIGINT REFERENCES org_unit(id),
    ADD COLUMN visibility_scope VARCHAR(32);

CREATE INDEX idx_skill_owner_org_unit ON skill (owner_org_unit_id);
CREATE INDEX idx_skill_visibility_scope ON skill (visibility_scope);

-- 从既有 visibility 回填：PRIVATE -> PERSONAL，NAMESPACE_ONLY -> DEPARTMENT，PUBLIC 不变
UPDATE skill
SET visibility_scope = CASE visibility
        WHEN 'PRIVATE'        THEN 'PERSONAL'
        WHEN 'NAMESPACE_ONLY' THEN 'DEPARTMENT'
        WHEN 'PUBLIC'         THEN 'PUBLIC'
        ELSE 'PERSONAL'
    END
WHERE visibility_scope IS NULL;

ALTER TABLE skill
    ALTER COLUMN visibility_scope SET NOT NULL,
    ALTER COLUMN visibility_scope SET DEFAULT 'PERSONAL';

-- 约束在回填之后添加，保证既有行全部合法
ALTER TABLE skill
    ADD CONSTRAINT ck_skill_visibility_scope
    CHECK (visibility_scope IN ('PERSONAL', 'PROJECT', 'DEPARTMENT', 'PUBLIC'));

-- 版本级申请范围同样新增独立字段，不改写 V32 引入的 requested_visibility
ALTER TABLE skill_version
    ADD COLUMN requested_visibility_scope VARCHAR(32);

UPDATE skill_version
SET requested_visibility_scope = CASE requested_visibility
        WHEN 'PRIVATE'        THEN 'PERSONAL'
        WHEN 'NAMESPACE_ONLY' THEN 'DEPARTMENT'
        WHEN 'PUBLIC'         THEN 'PUBLIC'
        ELSE NULL
    END
WHERE requested_visibility IS NOT NULL;

ALTER TABLE skill_version
    ADD CONSTRAINT ck_skill_version_requested_visibility_scope
    CHECK (requested_visibility_scope IS NULL
           OR requested_visibility_scope IN ('PERSONAL', 'PROJECT', 'DEPARTMENT', 'PUBLIC'));

COMMENT ON COLUMN skill.visibility IS '底层存储与检索字段，保持 PUBLIC / NAMESPACE_ONLY / PRIVATE 语义不变';
COMMENT ON COLUMN skill.visibility_scope IS '业务层权威字段：PERSONAL / PROJECT / DEPARTMENT / PUBLIC，PUBLIC 表示公司内公开';
COMMENT ON COLUMN skill.owner_org_unit_id IS 'PROJECT / DEPARTMENT 范围绑定的组织单元，由应用层校验非空';
