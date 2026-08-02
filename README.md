# Nexus

> 企业级 Skill / MCP / Plugin 统一能力市场  
> 基于[科大讯飞 SkillHub](https://github.com/iflytek/skillhub) 二次开发，Apache-2.0 许可证

**Nexus** 是公司内部的 AI 能力枢纽：Skill、MCP、Plugin 在这里汇聚，Codex、Claude Code、Cursor、OpenClaw 等 Agent 与 IDE 从这里取用。

面向 Codex、Claude Code、Cursor、OpenClaw 等 Agent 和 IDE，提供 Skill 能力的发现、安装、审核、版本管理和使用统计服务。平台分三期建设：第一期 Skill 市场、第二期 MCP 市场、第三期 Plugin 市场。

## 目录

- [总体架构](#总体架构)
- [快速开始](#快速开始)
- [目录结构](#目录结构)
- [本地开发](#本地开发)
- [数据库迁移](#数据库迁移)
- [企业扩展](#企业扩展)
- [CLI 使用](#cli-使用)
- [三期路线图](#三期路线图)
- [上游同步](#上游同步)

---

## 总体架构

### 第一期（当前）：Skill 市场

```mermaid
flowchart TD
    USER["用户 / Agent / IDE"]
    WEB["Skill 门户\nReact + Vite\n:3000"]
    CLI["企业 SkillHub CLI\nNode / TypeScript"]
    API["Skill 平台后端\nSpring Boot\n:8080"]
    DB["PostgreSQL\n:5432"]
    STORE["文件存储\n本地 / S3"]
    SCAN["安全 Scanner\n:8000"]
    EXT["外部 Skill 平台"]
    RAM["公司 SSO / RAM"]

    USER --> WEB & CLI
    WEB & CLI --> API
    API --> DB & STORE & SCAN
    EXT -->|适配器同步| API
    RAM -->|组织关系同步| API
```

### 第二期（规划）：MCP 市场

SkillHub 增加 MCP 类型，引入 ToolHive 作为 MCP 安装与运行引擎：

```mermaid
flowchart LR
    HUB["SkillHub 平台"] --> CLI["企业 CLI"]
    CLI --> SKILL["Skill 安装"]
    CLI --> ENGINE["ToolHive 引擎"]
    ENGINE --> MCP["MCP 安装与运行"]
```

### 第三期（规划）：Plugin 市场

SkillHub 增加 Plugin 类型，复用 ToolHive Plugin Adapter，Claude Code / Codex Plugin 优先支持。

---

## 快速开始

### 前置依赖

| 工具 | 最低版本 | 说明 |
|---|---|---|
| Java | 17+ | 推荐 21 LTS |
| Node.js | 20+ | 后端构建脚本 + 前端开发 |
| pnpm | 10+ | 工作区包管理 |
| Docker | 20+ | PostgreSQL + Redis 中间件 |
| Bun | 1.3+ | 仅 CLI 子包开发需要 |

```bash
# 1. 检查环境
pnpm doctor

# 2. 启动中间件（PostgreSQL + Redis）
pnpm mw:up

# 3. 初始化数据库
pnpm db:migrate

# 4. 复制本地配置
cp .env.example .env

# 5. 启动后端 + 前端
pnpm dev
```

启动后访问：

| 服务 | 地址 |
|---|---|
| 前端门户 | http://localhost:3000 |
| 后端 API | http://localhost:8080/api/v1 |
| API 文档 | http://localhost:8080/swagger-ui.html |
| 安全 Scanner | http://localhost:8000/health |

**本地鉴权**（`local` profile 下两种方式，均已验证）：

```bash
# 方式一：Mock Header（最快，无需密码）
# LocalDevDataInitializer 预置了 local-user 和 local-admin（后者带 SUPER_ADMIN）
curl -H 'X-Mock-User-Id: local-admin' http://localhost:8080/api/v1/auth/me

# 方式二：账号密码登录（需带 CSRF Cookie）
curl -c /tmp/cj http://localhost:8080/api/v1/auth/methods >/dev/null
curl -b /tmp/cj -c /tmp/cj -X POST http://localhost:8080/api/v1/auth/direct/login \
  -H 'Content-Type: application/json' \
  -H "X-XSRF-TOKEN: $(grep XSRF-TOKEN /tmp/cj | awk '{print $7}')" \
  -d '{"provider":"local","username":"admin","password":"ChangeMe!2026"}'
```

公开接口（`/api/v1/skills`、`/api/v1/labels`）无需登录即可访问。

---

## 目录结构

```
ai-hub-center/
├── server/                   # Spring Boot 后端（多模块 Maven）
│   ├── skillhub-app/         # 主应用、Controller、Service、配置
│   ├── skillhub-domain/      # 领域模型（Skill、Namespace、Label、企业扩展）
│   │   └── .../enterprise/   # 企业扩展：org/category/external/stats
│   ├── skillhub-auth/        # 认证模块（OAuth2、SSO、API Token）
│   ├── skillhub-search/      # 搜索模块
│   ├── skillhub-storage/     # 存储抽象（本地 / S3）
│   ├── skillhub-infra/       # 基础设施（Redis、事件、工具）
│   └── skillhub-notification/ # 通知模块
├── web/                      # React + Vite 前端
├── cli/                      # SkillHub CLI（Node / TypeScript）
│   └── src/agents/profiles/  # Claude Code / Codex / Cursor / OpenClaw 适配
├── scanner/                  # Skill 安全扫描服务（Python，可选）
├── builtin-skills/           # 官方内置 Skill 包
├── charts/                   # Helm Chart（生产部署）
├── deploy/                   # k8s manifests
├── scripts/
│   ├── dev/                  # 本地开发脚本（Node，替代 Makefile）
│   └── *.sh                  # CI / 运维脚本
├── docs/
│   ├── design/               # 产品和技术设计文档
│   └── upstream/             # 上游 SkillHub 原始技术文档
├── .env.example              # 本地环境变量示例
├── package.json              # 根工作区（pnpm workspace）
├── pnpm-workspace.yaml
├── docker-compose.yml        # 本地中间件（postgres + redis）
└── NOTICE                    # Apache-2.0 上游版权声明
```

---

## 本地开发

### 开发命令速查

```bash
# 环境检查
pnpm doctor

# 中间件
pnpm mw:up        # 启动 PostgreSQL + Redis
pnpm mw:down      # 停止
pnpm mw:status    # 查看状态

# 数据库
pnpm db:migrate   # 执行待运行的 Flyway 迁移
pnpm db:info      # 查看迁移状态
pnpm db:reset     # 清库并重新迁移（危险！）

# 启动开发服务器
pnpm dev          # 后端 + 前端同时启动
pnpm dev:server   # 仅后端（Spring Boot spring-boot:run）
pnpm dev:web      # 仅前端（Vite）
pnpm dev:scanner  # 安全 Scanner（通过 Docker 启动）

# 构建
pnpm build        # 完整构建（后端 + 前端）
pnpm build:server # 仅后端（mvnw package -DskipTests）
pnpm build:web    # 仅前端
pnpm build:cli    # CLI（需要 bun）

# 测试
pnpm test         # 后端 + 前端测试
pnpm test:server  # 仅后端（mvnw test）
pnpm test:web     # 仅前端（vitest）
pnpm test:cli     # CLI（需要 bun）

# 代码质量
pnpm typecheck    # 前端 TypeScript 类型检查
pnpm lint         # 前端 ESLint

# API 类型生成
pnpm generate-api # 从后端 OpenAPI 生成前端类型定义
```

### 单独启动后端（不用脚本）

```bash
cd server
SPRING_PROFILES_ACTIVE=local,enterprise \
  ./mvnw -pl skillhub-app -am spring-boot:run
```

### 单独启动前端（不用脚本）

```bash
cd web
pnpm install
pnpm dev
```

### Spring Profile 说明

| Profile | 用途 |
|---|---|
| `local` | 本地开发默认，启用 mock 鉴权、本地文件存储 |
| `enterprise` | 企业扩展功能（四级权限、多维分类、外部平台同步） |
| `local,enterprise` | 本地开发 + 企业扩展（推荐开发时使用） |

---

## 数据库迁移

迁移文件位于 `server/skillhub-app/src/main/resources/db/migration/`。命名规则：

```
V{序号}__{说明}.sql          # 原有上游迁移（V1–V43）
V44__enterprise_*.sql       # 企业扩展迁移（V44+）
```

企业扩展迁移说明：

| 文件 | 内容 |
|---|---|
| `V44__enterprise_org_and_acl.sql` | 组织单元、成员关系、资源 ACL、四级可见范围 |
| `V45__enterprise_category_system.sql` | 多维分类体系（维度 + 分类项 + 预置数据） |
| `V46__enterprise_external_adapter.sql` | 外部 Skill 平台注册与映射 |
| `V47__enterprise_install_events.sql` | 安装事件、每日统计聚合、排行榜快照 |

添加新迁移：

```bash
# 新建文件，序号接上一个
touch server/skillhub-app/src/main/resources/db/migration/V48__your_change.sql
# 执行
pnpm db:migrate
```

---

## 企业扩展

### 四级可见范围

原有 SkillVisibility（PUBLIC / NAMESPACE_ONLY / PRIVATE）作为底层兼容字段保留，业务层新增 `visibility_scope`：

| 值 | 含义 |
|---|---|
| `PERSONAL` | 仅发布者本人可见 |
| `PROJECT` | 指定项目成员可见 |
| `DEPARTMENT` | 指定部门成员可见（含子部门） |
| `PUBLIC` | 公司内所有人可见 |

鉴权由 `EnterpriseVisibilityResolver` 处理，叠加在原有 `VisibilityChecker` 之上，不改动上游代码。

### 多维分类

预置三个维度：人员角色、软件工程阶段、技术栈。可在管理界面添加自定义维度和分类项。一个 Skill 可跨维度多选分类项。

### 外部平台接入

实现 `ExternalPlatformAdapter` 接口并注册为 Spring Bean，支持三种同步模式：`INDEX_ONLY`（只读索引）、`MIRROR`（本地镜像）、`PUSH`（向外推送）。

### 资源 ACL

`resource_acl` 表对资源（Skill / MCP / Plugin）进行主体级授权，支持按用户、项目、部门授予 VIEW / INSTALL / MAINTAIN / REVIEW 权限。

---

## CLI 使用

```bash
# 安装（全局）
npm install -g @company/skillhub

# 或通过 npx（无需全局安装）
npx @company/skillhub install team/code-review

# 常用命令
skillhub search <关键词>                          # 搜索 Skill
skillhub info <namespace/skill>                  # 查看详情
skillhub install <namespace/skill> [选项]        # 安装
skillhub upgrade <namespace/skill>               # 升级
skillhub uninstall <namespace/skill>             # 卸载
skillhub doctor                                  # 检查客户端环境

# 指定客户端和作用域
skillhub install team/code-review --client codex --scope project
```

支持的 Agent / IDE：Claude Code、Codex、Cursor、OpenClaw（其他见 `cli/src/agents/profiles/`）

---

## 三期路线图

### 第一期：Skill 市场（当前）

- [x] Skill 门户（搜索、分类、详情、版本、评分、排行榜）
- [x] 四级权限（PERSONAL / PROJECT / DEPARTMENT / PUBLIC）
- [x] 资源级 ACL
- [x] 上传、审核、版本管理、安全扫描
- [x] 多维分类（人员角色、工程阶段、技术栈）
- [x] ZIP 下载与 CLI 安装
- [x] Claude Code / Codex / Cursor / OpenClaw 适配
- [x] 安装事件统计与排行榜
- [ ] 外部平台适配器实现（接入公司内部 Skill 平台）
- [ ] 公司 SSO / RAM 对接
- [ ] 管理后台（分类管理、平台注册、审核界面）

### 第二期：MCP 市场

- [ ] MCP 类型扩展（远程 HTTP / npm / Python / 容器）
- [ ] Skill → MCP 依赖声明（`requires.mcpServers`）
- [ ] ToolHive 引擎集成（MCP 安装与运行）
- [ ] MCP 调用量、成功率、耗时统计

### 第三期：Plugin 市场

- [ ] Plugin Manifest 与组件清单
- [ ] Claude Code / Codex Plugin 安装
- [ ] Hook 安全审核（默认禁用，审核通过后启用）
- [ ] Plugin 激活与运行统计

---

## 上游同步

本项目在科大讯飞 SkillHub（Apache-2.0）基础上二次开发。上游更新同步流程：

```bash
# 1. 拉取上游变更到临时分支
git fetch https://github.com/iflytek/skillhub.git main
git checkout -b upstream-sync-<日期> FETCH_HEAD

# 2. 在企业分支上 cherry-pick 或 merge 目标提交
git checkout main
git merge upstream-sync-<日期> --no-commit

# 3. 解决冲突（企业扩展代码以 server/skillhub-domain/enterprise/ 隔离，冲突通常较少）

# 4. 记录同步基线
# 更新 docs/design/upstream-sync.md
```

企业扩展代码与上游代码的隔离策略：

- **新表**：以 `V44+` 迁移文件独立添加，不改写 `V1–V43`。
- **新字段**：向 `Skill` 等上游实体追加字段，不修改原有字段名和类型。
- **新逻辑**：`EnterpriseVisibilityResolver` 叠加在 `VisibilityChecker` 之上，不替换它。
- **新模块**：`skillhub-domain/.../enterprise/` 包与上游包平行，不侵入上游包。

---

## 版权说明

本项目基于 [Apache License 2.0](LICENSE) 发布。上游版权信息详见 [NOTICE](NOTICE)。
