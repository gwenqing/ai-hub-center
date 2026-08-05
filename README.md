# 汇川智汇 AI 能力中心

> 面向员工工作需求的 AI 能力发现、治理、匹配、分发与共创中心
> 基于[科大讯飞 SkillHub](https://github.com/iflytek/skillhub) 二次开发，Apache-2.0 许可证

当前代码是一套可用的 **Skill Registry 底座**，正在渐进演进为“汇川智汇 AI 能力中心”。现阶段已经具备 Skill 发布、审核、版本、安全扫描、搜索、门户与 CLI 安装；MCP、Agent、Workflow、Solution 的统一目录，自然语言需求匹配、需求共创和 inoai 同步尚未实现。

产品边界以 [`docs/design/汇川智汇技术可行性评估与实施架构.md`](docs/design/汇川智汇技术可行性评估与实施架构.md) 为准：平台负责能力汇聚、治理、发现、匹配、分发与共创，**不负责 MCP、Agent 或 Workflow 的统一运行**。能力实际运行在 inoai、IDE、Agent 或其他外部平台。

## 当前完成度

| 能力 | 实际状态 |
|---|---|
| Skill 上传、版本、审核、下载 | 基本完成 |
| React 门户、Spring Boot 后端 | 基本完整 |
| 飞书登录、部门信息读取 | 已实现 |
| Cisco AI Skill Scanner | 已接入 |
| CLI 安装 Skill、多客户端目录 | 已实现 |
| CLI 安装事件上报 | 已接入；需要认证 token，失败不回滚本地安装 |
| 四级可见性 | 有字段与部分 Namespace 过滤，ACL 尚未闭环 |
| 资源 ACL | 仅有数据库结构，尚未进入统一鉴权链路 |
| 外部平台同步 | 仅有表和实体，尚无可用 Adapter |
| MCP / Plugin 市场、Skill 自动安装 MCP | 未实现 |
| inoai 同步、自然语言匹配、需求共创、Solution | 未实现 |

目标产品业务完成度约为 **30%**。已有底座继续复用，不做整体重写。

## 目录

- [总体架构](#总体架构)
- [快速开始](#快速开始)
- [目录结构](#目录结构)
- [本地开发](#本地开发)
- [数据库迁移](#数据库迁移)
- [企业扩展](#企业扩展)
- [CLI 使用](#cli-使用)
- [演进路线](#演进路线)
- [上游同步](#上游同步)

---

## 总体架构

### 当前可运行底座

```mermaid
flowchart TD
    USER["员工 / 开发者 / Agent / IDE"]
    WEB["Skill 门户\nReact + Vite\n:3000"]
    CLI["企业 SkillHub CLI\nNode / TypeScript"]
    API["Skill 平台后端\nSpring Boot\n:8080"]
    DB["PostgreSQL\n:5432"]
    STORE["文件存储\n本地 / S3"]
    SCAN["安全 Scanner\n:8000"]
    EXT["外部能力平台（待接 Adapter）"]
    HR["飞书 / HR 部门目录"]

    USER --> WEB & CLI
    WEB & CLI --> API
    API --> DB & STORE & SCAN
    EXT -.->|规划中的 Adapter 同步| API
    HR -->|登录与部门信息| API
```

### 目标能力中心

```mermaid
flowchart TD
    NEED["员工自然语言需求"] --> MATCH["需求理解 / 混合检索 / 约束过滤"]
    MATCH --> CATALOG["Capability 统一目录"]
    CATALOG --> TYPES["Skill / MCP / Agent / Workflow / Solution"]
    TYPES --> TARGETS["inoai / IDE / Agent / 外部平台"]
    MATCH -->|无合适能力| DEMAND["需求共创"]
```

能力中心保存目录、治理、权限、配置要求与使用入口，不内置统一运行引擎。CLI 后续可以挂载客户端所需的本地 MCP，但这属于分发适配，不代表平台托管 MCP 运行。

---

## 快速开始

### 前置依赖

| 工具 | 最低版本 | 说明 |
|---|---|---|
| Java | 21+ | 后端构建与运行 |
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
pnpm test         # 后端 + 前端 + CLI 测试（CLI 需要 Bun）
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
| `enterprise` | 企业扩展字段与脚手架（权限、外部平台、统计） |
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
| `V45__enterprise_category_system.sql` | 已退役分类体系的历史迁移（不可从已发布的 Flyway 历史删除） |
| `V46__enterprise_external_adapter.sql` | 外部 Skill 平台注册与映射 |
| `V47__enterprise_install_events.sql` | 安装事件、每日统计聚合、排行榜快照 |
| `V51__drop_enterprise_category_system.sql` | 删除已退役分类体系的数据表 |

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

当前 `visibility_scope` 已落库，但主要读取链路仍复用 `VisibilityChecker` 和 Namespace 成员关系。PROJECT / DEPARTMENT 的完整层级继承、ACL 合并与过期判断尚未闭环，因此这些字段不能视为已经完成的资源级权限能力。

### 外部平台接入

数据库已预留 `external_platform`、`external_skill_mapping` 和 `platform_sync_job`，同步模式包含 `INDEX_ONLY`、`MIRROR`、`PUSH`。当前尚无可用 Adapter、调度、增量游标、重试/死信和管理 API。

### 资源 ACL

`resource_acl` 表预留了 USER / NAMESPACE 主体及 VIEW / INSTALL / MAINTAIN / REVIEW 权限，但目前尚未进入详情、搜索、下载、维护和审核的统一鉴权链路。

---

## CLI 使用

```bash
# 安装（全局）
npm install -g @company/skillhub

# 或通过 npx（无需全局安装）
npx @company/skillhub install team/code-review

# 常用命令
skillhub search <关键词>                          # 搜索 Skill
skillhub install <namespace/skill> [选项]        # 安装
skillhub list                                    # 查看本地安装
skillhub remove <namespace/skill>                # 移除本地安装
skillhub publish <path>                          # 发布 Skill
skillhub doctor                                  # 检查客户端环境

# 指定客户端和作用域
skillhub install team/code-review --agent codex --scope project
```

支持的 Agent / IDE：Claude Code、Codex、Cursor、OpenClaw（其他见 `cli/src/agents/profiles/`）

OpenClaw 的项目级安装目标是当前 Workspace 的 `skills/`；通常先进入 `~/.openclaw/workspace` 再执行 `--agent openclaw --scope project`。用户级安装目标是共享 managed 路径 `~/.openclaw/skills`。

---

## 演进路线

1. 统一能力中心的产品边界、术语与 Capability 模型；
2. 保持 pnpm、CI、AGENTS.md 和贡献文档的命令一致；
3. 完成 PERSONAL / PROJECT / DEPARTMENT / PUBLIC 与资源 ACL 的真实鉴权闭环；
4. 实现首个 inoai / 公司内部能力平台 Adapter，包含游标、幂等、重试和审计；
5. 建设自然语言需求匹配、无结果转需求单、共创与 Solution；
6. 最后设计 Skill → MCP 依赖协议、CredentialRef 和各客户端挂载适配。

MCP、Agent、Workflow、Plugin 是能力目录中的不同形态，不再按“Skill → MCP → Plugin 三期市场”建设，也不引入平台级统一运行职责。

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
- **新逻辑**：新能力优先通过独立领域服务和 Adapter 扩展，避免继续扩大 `Skill` 单体模型。
- **新模块**：`skillhub-domain/.../enterprise/` 包与上游包平行，不侵入上游包。

---

## 版权说明

本项目基于 [Apache License 2.0](LICENSE) 发布。上游版权信息详见 [NOTICE](NOTICE)。
