-- V45__enterprise_category_system.sql
-- 企业扩展：多维分类体系
--
-- 设计要点：
-- 1. 分类分为"维度（dimension）"和"分类项（item）"两层。
--    维度示例：人员角色、软件工程阶段、技术栈
--    分类项示例：后端开发、代码评审、Java
-- 2. 与 label_definition（标签）独立：标签是 RECOMMENDED / PRIVILEGED 的能力标记，
--    分类是结构化的多维筛选体系，两者用途不同，不合并。
-- 3. 一个 Skill 可以同时属于多个维度的多个分类项。
-- 4. 预留 MCP / PLUGIN 资源类型，二三期复用。

-- ---------------------------------------------------------------------------
-- 分类维度
-- ---------------------------------------------------------------------------
CREATE TABLE category_dimension (
    id BIGSERIAL PRIMARY KEY,
    slug VARCHAR(64) NOT NULL UNIQUE,
    display_name VARCHAR(128) NOT NULL,
    -- SYSTEM 维度由平台预置，不可删除；USER 维度由管理员创建
    type VARCHAR(16) NOT NULL DEFAULT 'SYSTEM' CHECK (type IN ('SYSTEM', 'USER')),
    -- 多选：false 表示 Skill 每个维度只能选一项
    multi_value BOOLEAN NOT NULL DEFAULT TRUE,
    sort_order INTEGER NOT NULL DEFAULT 0,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_by VARCHAR(128) REFERENCES user_account(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_category_dimension_sort ON category_dimension (enabled, sort_order, id);

COMMENT ON TABLE category_dimension IS '分类维度，如：人员角色、软件工程阶段、技术栈';

-- 预置三个系统维度
INSERT INTO category_dimension (slug, display_name, type, sort_order)
VALUES
    ('role',      '人员角色',       'SYSTEM', 10),
    ('sdlc',      '软件工程阶段',   'SYSTEM', 20),
    ('tech-stack','技术栈',         'SYSTEM', 30);

-- ---------------------------------------------------------------------------
-- 分类项
-- ---------------------------------------------------------------------------
CREATE TABLE category_item (
    id BIGSERIAL PRIMARY KEY,
    dimension_id BIGINT NOT NULL REFERENCES category_dimension(id) ON DELETE CASCADE,
    slug VARCHAR(64) NOT NULL,
    display_name VARCHAR(128) NOT NULL,
    -- 可选图标（icon 名称或 URL）
    icon VARCHAR(256),
    sort_order INTEGER NOT NULL DEFAULT 0,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_by VARCHAR(128) REFERENCES user_account(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (dimension_id, slug)
);

CREATE INDEX idx_category_item_dimension ON category_item (dimension_id, enabled, sort_order, id);

COMMENT ON TABLE category_item IS '分类项，如：后端开发、代码评审、Java';

-- 预置人员角色分类项
INSERT INTO category_item (dimension_id, slug, display_name, sort_order)
SELECT d.id, v.slug, v.display_name, v.sort_order
FROM category_dimension d,
     (VALUES
         ('frontend-dev',  '前端开发',   10),
         ('backend-dev',   '后端开发',   20),
         ('fullstack-dev', '全栈开发',   30),
         ('qa',            '测试工程师', 40),
         ('devops',        'DevOps',     50),
         ('pm',            '产品经理',   60),
         ('architect',     '架构师',     70)
     ) AS v(slug, display_name, sort_order)
WHERE d.slug = 'role';

-- 预置软件工程阶段分类项
INSERT INTO category_item (dimension_id, slug, display_name, sort_order)
SELECT d.id, v.slug, v.display_name, v.sort_order
FROM category_dimension d,
     (VALUES
         ('requirement',  '需求分析', 10),
         ('design',       '设计',     20),
         ('coding',       '编码',     30),
         ('code-review',  '代码评审', 40),
         ('testing',      '测试',     50),
         ('deployment',   '部署',     60),
         ('monitoring',   '监控运维', 70)
     ) AS v(slug, display_name, sort_order)
WHERE d.slug = 'sdlc';

-- 预置技术栈分类项（初始常用集合，后续管理界面维护）
INSERT INTO category_item (dimension_id, slug, display_name, sort_order)
SELECT d.id, v.slug, v.display_name, v.sort_order
FROM category_dimension d,
     (VALUES
         ('java',       'Java',       10),
         ('kotlin',     'Kotlin',     20),
         ('python',     'Python',     30),
         ('typescript', 'TypeScript', 40),
         ('javascript', 'JavaScript', 50),
         ('go',         'Go',         60),
         ('rust',       'Rust',       70),
         ('react',      'React',      80),
         ('vue',        'Vue',        90),
         ('spring',     'Spring',    100),
         ('sql',        'SQL',       110)
     ) AS v(slug, display_name, sort_order)
WHERE d.slug = 'tech-stack';

-- ---------------------------------------------------------------------------
-- Skill 与分类项的关联
-- ---------------------------------------------------------------------------
CREATE TABLE skill_category (
    id BIGSERIAL PRIMARY KEY,
    skill_id BIGINT NOT NULL REFERENCES skill(id) ON DELETE CASCADE,
    category_item_id BIGINT NOT NULL REFERENCES category_item(id) ON DELETE CASCADE,
    created_by VARCHAR(128) REFERENCES user_account(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (skill_id, category_item_id)
);

CREATE INDEX idx_skill_category_item ON skill_category (category_item_id);
CREATE INDEX idx_skill_category_skill ON skill_category (skill_id);

COMMENT ON TABLE skill_category IS 'Skill 与分类项多对多关联，一个 Skill 可跨维度多选';
