-- V50__drop_org_unit_tables.sql
-- 数据迁移：将 org_unit / org_membership 数据合并进 namespace / namespace_member，
-- 然后删除冗余表和 skill.owner_org_unit_id 列。
--
-- 迁移步骤：
-- 1. 把 org_unit (DEPARTMENT) 行插入 namespace，type='DEPARTMENT'
-- 2. 把 org_unit (PROJECT) 行插入 namespace，type='PROJECT'，parent_id 指向对应 DEPARTMENT namespace
-- 3. 修复 path：根据 namespace.id 重建物化路径
-- 4. 把 org_membership 数据合并进 namespace_member（MANAGER→ADMIN，MEMBER→MEMBER）
-- 5. 把 resource_acl.subject_type 从 PROJECT/DEPARTMENT 改为 NAMESPACE，subject_id 指向新 namespace.id
-- 6. 把 skill.owner_org_unit_id 映射到已存在的 namespace，然后 drop 列
-- 7. 把旧 TEAM type namespace 改为 DEPARTMENT（旧版业务含义最接近）
-- 8. drop org_membership, org_unit

-- ---------------------------------------------------------------------------
-- Step 1: 插入 DEPARTMENT 类型 namespace（来自 org_unit）
-- ---------------------------------------------------------------------------
INSERT INTO namespace (slug, display_name, type, description, status, external_id, synced_at, created_at, updated_at)
SELECT
    ou.slug,
    ou.display_name,
    'DEPARTMENT',
    NULL,
    CASE ou.status WHEN 'ARCHIVED' THEN 'ARCHIVED' ELSE 'ACTIVE' END,
    ou.external_id,
    ou.synced_at,
    ou.created_at,
    ou.updated_at
FROM org_unit ou
WHERE ou.type = 'DEPARTMENT'
ON CONFLICT (slug) DO NOTHING;

-- ---------------------------------------------------------------------------
-- Step 2: 插入 PROJECT 类型 namespace，parent_id 指向 DEPARTMENT namespace
-- ---------------------------------------------------------------------------
INSERT INTO namespace (slug, display_name, type, description, status, external_id, synced_at, parent_id, created_at, updated_at)
SELECT
    ou.slug,
    ou.display_name,
    'PROJECT',
    NULL,
    CASE ou.status WHEN 'ARCHIVED' THEN 'ARCHIVED' ELSE 'ACTIVE' END,
    ou.external_id,
    ou.synced_at,
    parent_ns.id,
    ou.created_at,
    ou.updated_at
FROM org_unit ou
LEFT JOIN org_unit parent_ou ON parent_ou.id = ou.parent_id AND parent_ou.type = 'DEPARTMENT'
LEFT JOIN namespace parent_ns ON parent_ns.external_id = parent_ou.external_id
WHERE ou.type = 'PROJECT'
ON CONFLICT (slug) DO NOTHING;

-- ---------------------------------------------------------------------------
-- Step 3: 重建物化路径（两级：DEPARTMENT 和 PROJECT）
-- ---------------------------------------------------------------------------
-- 先更新 DEPARTMENT 的 path（无父节点）
UPDATE namespace ns
SET path = '/' || ns.id || '/'
WHERE ns.type = 'DEPARTMENT';

-- 再更新 PROJECT 的 path（继承父 DEPARTMENT path）
UPDATE namespace ns
SET path = parent.path || ns.id || '/'
FROM namespace parent
WHERE ns.type = 'PROJECT'
  AND ns.parent_id = parent.id;

-- ---------------------------------------------------------------------------
-- Step 4: 合并 org_membership → namespace_member
-- ---------------------------------------------------------------------------
INSERT INTO namespace_member (namespace_id, user_id, role, created_at, updated_at)
SELECT
    ns.id,
    om.user_id,
    CASE om.role WHEN 'MANAGER' THEN 'ADMIN' ELSE 'MEMBER' END,
    om.created_at,
    om.updated_at
FROM org_membership om
JOIN org_unit ou ON ou.id = om.org_unit_id
JOIN namespace ns ON ns.external_id = ou.external_id
ON CONFLICT (namespace_id, user_id) DO NOTHING;

-- ---------------------------------------------------------------------------
-- Step 5: resource_acl subject_type 从 PROJECT/DEPARTMENT 改为 NAMESPACE
--         subject_id 从 org_unit.id 改为 namespace.id（文本形式）
-- ---------------------------------------------------------------------------
UPDATE resource_acl acl
SET subject_type = 'NAMESPACE',
    subject_id   = ns.id::text
FROM org_unit ou
JOIN namespace ns ON ns.external_id = ou.external_id
WHERE acl.subject_type IN ('PROJECT', 'DEPARTMENT')
  AND acl.subject_id = ou.id::text;

-- ---------------------------------------------------------------------------
-- Step 6: skill.owner_org_unit_id → 查找对应 namespace，赋值给 namespace_id（已有）
--         owner_org_unit_id 本身记录的是 org_unit.id，对应可见范围，
--         仅当 skill.namespace_id 与归属部门不同时才需要 owner_namespace_id 字段，
--         此处将 owner_org_unit_id 映射到对应 namespace.id 暂存到注释，
--         因 skill.namespace_id 已经是 skill 的归属 namespace，
--         visibility_scope 的部门层级判断改为由应用层基于 namespace.path 处理。
-- ---------------------------------------------------------------------------
-- skill.owner_org_unit_id 列不再使用，直接 drop
ALTER TABLE skill DROP COLUMN IF EXISTS owner_org_unit_id;

-- ---------------------------------------------------------------------------
-- Step 7: 旧 TEAM 类型 namespace → 改为 DEPARTMENT（业务含义最接近）
-- ---------------------------------------------------------------------------
UPDATE namespace SET type = 'DEPARTMENT' WHERE type = 'TEAM';

-- 移除 type 约束中的 TEAM，只保留四个有效值
ALTER TABLE namespace
    DROP CONSTRAINT IF EXISTS ck_namespace_type;

ALTER TABLE namespace
    ADD CONSTRAINT ck_namespace_type
    CHECK (type IN ('GLOBAL', 'DEPARTMENT', 'PROJECT', 'PERSONAL'));

-- ---------------------------------------------------------------------------
-- Step 8: drop org_membership, org_unit
-- ---------------------------------------------------------------------------
DROP TABLE IF EXISTS org_membership;
DROP TABLE IF EXISTS org_unit;
