# 企业级 Skill / MCP / Plugin 能力市场技术方案

> 版本：V2.0  
> 日期：2026-07-30  
> 建设顺序：第一期 Skill，第二期 MCP，第三期 Plugin

## 1. 建设目标

建设公司统一的 AI 能力市场，为 Codex、Claude Code、Cursor、OpenClaw、VS Code 等 Agent 和 IDE 提供能力发现、安装和治理服务。

平台分三期建设：

1. Skill 市场。
2. MCP 市场及 Skill 与 MCP 联动。
3. Plugin 市场。

核心需求如下：

| 领域 | 需求 |
|---|---|
| 权限 | 个人、项目、部门、公司公开 |
| 市场 | 搜索、分类、详情、版本、评分和排行榜 |
| 分类 | 人员角色、软件工程阶段、技术栈等多维分类 |
| 发布 | 个人上传、审核、发布、下架、版本变更说明 |
| 展示 | README、Skill Example、文件和依赖说明 |
| 安装 | 手动下载、CLI、npx、多 Agent/IDE 自动安装 |
| 统计 | 下载、安装、评分、Skill 使用、MCP 调用 |
| 安全 | 文件扫描、内容扫描、人工审核和安装准入 |
| 集成 | 接入公司已有 Skill 平台及外部 Skill 来源 |

## 2. 技术选型结论

采用分阶段的简化架构：

- 第一期：基于科大讯飞 SkillHub 二次开发。
- 第二期：在 SkillHub 中增加 MCP 市场，并引入 ToolHive 的 MCP 安装与运行能力。
- 第三期：在 SkillHub 中增加 Plugin 市场，并复用 ToolHive 的 Plugin 客户端适配能力。

第一期不单独建设 ToolHive Registry Server，不强制引入 Harbor、Kafka、OpenSearch 等组件。

整体只保留一个平台、一个业务数据库、一个文件存储和一个对外 CLI：

```text
平台：科大讯飞 SkillHub 二开
数据库：PostgreSQL
文件存储：公司对象存储或 MinIO
安装入口：企业 SkillHub CLI
权限来源：公司 SSO + RAM
安全扫描：复用并扩展 SkillHub Scanner
MCP/Plugin 执行能力：后续按需接入 ToolHive
```

## 3. 开源组件简评

本次结论基于对应仓库实际源码、数据库迁移、CLI 和测试代码审阅。

| 组件 | 审阅提交 | 源码中已实现的核心能力 | 本方案中的使用方式 |
|---|---:|---|---|
| 科大讯飞 SkillHub | `6817d98` | Skill 门户、版本、审核、评分、下载统计、安全扫描、多 IDE Skill 安装 | 第一期主平台，直接二开 |
| ToolHive | `3d44435` | Skill/MCP/Plugin 安装，MCP 运行，OCI/Git、Lockfile、Claude/Codex 适配 | 第二、三期作为安装与运行引擎 |
| ToolHive Registry Server | `91b63fc` | MCP/Skill 目录、多来源聚合、版本和同步 | 暂不引入，避免与 SkillHub 目录重复 |
| IBM ContextForge | `75e9ccc` | MCP 网关、stdio/HTTP 转换、远程服务治理 | 当前不选，后续有集中式 MCP 网关需求时再评估 |
| Nacos + HiMarket | `336b803` / `c39dd0a` | Skill/MCP 注册、审核、扫描、HiCoding 自动装载 | 阿里生态备选，不作为当前主方案 |
| AgentRegistry | `137db7c` | Agent、Skill、MCP、Plugin 统一资源模型 | 参考资源关系，不直接采用 |
| ClawHub | `9784710` | Skill/Plugin 市场、版本、排行和安全审核 | 参考市场和安全设计，不直接采用 |

关键源码判断：

- SkillHub 的权限原生为 `PUBLIC`、`NAMESPACE_ONLY`、`PRIVATE`，需要扩展项目和部门权限。
- SkillHub CLI 已包含 Claude Code、Codex、Cursor、OpenClaw 等客户端 Profile。
- ToolHive 的 `toolhive.requires` 当前表示 Skill→Skill，不是 Skill→MCP。
- ToolHive Plugin 目前重点支持 Claude Code 和 Codex，Plugin 中的 MCP 还没有统一生命周期管理。
- AgentRegistry 当前 OSS 默认公共权限过宽，不适合作为企业权限底座。

科大讯飞 SkillHub 使用 Apache-2.0 许可证，可以进行商业二次开发；交付时需保留许可证、版权和 NOTICE 信息。

## 4. 总体技术架构

### 4.1 第一期架构

```mermaid
flowchart TD
    USER["用户 / Agent / IDE"] --> WEB["SkillHub 门户"]
    USER --> CLI["企业 SkillHub CLI"]
    WEB --> API["SkillHub 平台后端"]
    CLI --> API
    API --> DB["PostgreSQL"]
    API --> STORE["对象存储"]
    API --> SCAN["安全扫描"]
    SOURCE["公司其他 Skill 平台"] --> API
```

第一期组件职责：

| 模块 | 职责 |
|---|---|
| SkillHub 门户 | 搜索、分类、详情、上传、审核、版本和排行榜 |
| SkillHub 平台后端 | 权限、版本、发布、评分、统计和外部平台接入 |
| PostgreSQL | Skill 元数据、权限、版本、分类、审核和统计 |
| 对象存储 | Skill ZIP、图片、附件和扫描报告 |
| SkillHub CLI | 下载、安装、升级、卸载和安装回执 |
| Scanner | 文件安全、密钥、脚本和提示词风险扫描 |
| 外部平台适配器 | 同步公司其他平台的 Skill |

### 4.2 第二、三期扩展

```mermaid
flowchart TD
    HUB["SkillHub 平台"] --> CLI["企业 SkillHub CLI"]
    CLI --> SKILL["Skill 安装"]
    CLI --> ENGINE["ToolHive 引擎"]
    ENGINE --> MCP["MCP 安装与运行"]
    ENGINE --> PLUGIN["Plugin 安装与启用"]
```

ToolHive 作为 SkillHub CLI 内部的执行能力使用，用户不需要直接操作 `thv` 命令。

SkillHub 继续作为唯一市场和业务目录，ToolHive 不保存权限、审核、评分和分类数据。

## 5. SkillHub 二开模块

### 5.1 门户模块

复用 SkillHub 现有页面并增加：

- 个人、项目、部门、公司公开筛选。
- 人员角色、工程阶段、技术栈分类。
- 下载最多、安装最多、调用最多、评分最高。
- Skill 依赖和支持的客户端展示。
- 外部 Skill 来源标识。

### 5.2 权限模块

权限范围统一定义为：

```text
PERSONAL
PROJECT
DEPARTMENT
PUBLIC
```

其中 `PUBLIC` 表示公司内公开。

SkillHub 原有 `NAMESPACE_ONLY` 可以保留为底层能力，但业务层需要明确绑定项目或部门，不能继续用一个 Namespace 同时表达多种组织关系。

建议新增 ACL：

```text
resource_acl
- resource_id
- subject_type      USER / PROJECT / DEPARTMENT
- subject_id
- permission        VIEW / INSTALL / MAINTAIN / REVIEW
```

用户所属项目和部门由公司 RAM 提供，SkillHub 只保存资源授权关系。

### 5.3 版本与存储模块

第一期继续使用 Skill ZIP，不引入 OCI Artifact。

存储划分：

| 内容 | 存储位置 |
|---|---|
| 名称、描述、权限、分类、审核状态 | PostgreSQL |
| Skill ZIP | 公司对象存储或 MinIO |
| README 和 Example | Skill ZIP 原文件，必要字段同步到 PostgreSQL |
| 图片和附件 | 对象存储 |
| 扫描报告 | 对象存储 |

每个版本保存 SHA-256，发布后不可修改：

```text
skill_version
- skill_id
- version
- package_url
- sha256
- changelog
- review_status
- security_status
- published_at
```

手动下载和 CLI 安装使用同一份 Skill ZIP。

### 5.4 分类模块

分类采用“分类维度 + 分类项”，不把所有标签放进一棵固定目录树。

```text
分类维度：
- 人员角色
- 软件工程阶段
- 技术栈

分类项示例：
- 后端开发
- 代码评审
- Java
```

一个 Skill 可以同时属于多个维度和分类项。

### 5.5 审核与安全模块

发布流程：

```mermaid
flowchart LR
    UPLOAD["上传"] --> SCAN["自动扫描"]
    SCAN --> REVIEW["人工审核"]
    REVIEW --> RELEASE["发布"]
```

自动扫描至少包括：

- ZIP Slip、软链接逃逸和压缩炸弹。
- 密钥、Token、内网地址等敏感信息。
- Shell、Python、Node 等可执行脚本。
- curl、wget、动态执行和危险命令。
- 提示词注入和绕过安全策略的内容。
- 外部网络、文件和命令权限。

审核结果：

```text
DRAFT
SCANNING
REVIEWING
APPROVED
REJECTED
PUBLISHED
OFFLINE
```

不通过安全审核的版本不能发布和安装。

### 5.6 CLI 安装模块

企业 CLI 基于 SkillHub CLI 二开，对用户只暴露一套命令：

```bash
skillhub search code-review
skillhub info team/code-review
skillhub install team/code-review --client codex --scope project
skillhub upgrade team/code-review
skillhub uninstall team/code-review
skillhub doctor
```

npx 只作为 CLI 启动包装：

```bash
npx @company/skillhub install team/code-review
```

客户端适配器负责：

- 检测目标 Agent/IDE。
- 计算用户级或项目级安装目录。
- 安装和更新文件。
- 校验版本和文件完整性。
- 在支持的平台中更新配置。

第一批支持：

- Claude Code。
- Codex。
- Cursor。
- OpenClaw。

后续根据客户端是否提供稳定的配置或插件接口，再扩展 VS Code、IDEA、WorkBuddy 和豆包。

### 5.7 统计模块

统计指标分开记录：

| 指标 | 数据来源 |
|---|---|
| 下载次数 | 下载接口 |
| 安装次数 | CLI 安装成功回执 |
| 升级和卸载 | CLI 回执 |
| 评分 | 用户评分接口 |
| Skill 使用次数 | 受控 Agent/IDE 上报 |
| MCP 调用次数 | 第二期 ToolHive Runtime |
| Plugin 激活次数 | 第三期客户端适配器 |

不通过在 `SKILL.md` 中强制执行 curl 统计调用。Skill 不是可信执行入口，无法保证所有 Agent 都会执行该命令。

### 5.8 第一期开发关键技术点

以下能力不是改页面即可完成，需要作为 SkillHub 二开的重点：

| 开发项 | 关键实现 | 注意事项 |
|---|---|---|
| 权限过滤 | 对接 SSO/RAM，在资源查询、详情、下载和安装接口统一执行 ACL 校验 | 不能只做前端隐藏；ZIP 下载地址必须鉴权或使用短时签名 |
| 权限数据 | 新增 `resource_acl`，分别绑定用户、项目和部门 | `PUBLIC` 定义为公司内公开；最终采用三级还是四级需要统一口径 |
| 多维分类 | 建立“分类维度、分类项、Skill 分类关系”三类数据 | 不使用单字段枚举，避免后续增加角色和技术栈时改表 |
| 版本管理 | 版本发布后只读，以版本号、ZIP、SHA-256、changelog 形成完整快照 | 升级、回滚和审计必须能定位到同一份制品 |
| Example 展示 | 约定 Skill 包目录和 Manifest 字段，上传时解析 README、Example 和依赖 | 上传阶段校验格式，避免前端针对不同 Skill 写特殊解析逻辑 |
| 审核流程 | 使用明确的状态机控制上传、扫描、审核、发布和下架 | 扫描通过不等于审核通过；被拒绝版本不能下载和安装 |
| 自动安装 | 抽象 `ClientAdapter`，每个平台实现目录发现、文件安装、配置更新和卸载 | 配置修改必须幂等、可备份、可回滚，不能覆盖用户已有配置 |
| npx 安装 | 将企业 CLI 发布为公司 npm 包，npx 只负责拉起 CLI | 私有 npm 源、Node 版本和网络代理需要纳入安装检测 |
| 安装安全 | CLI 下载后校验 SHA-256，再执行解压和安装 | 防止文件被替换；禁止 ZIP Slip、软链接逃逸和越界写入 |
| 事件统计 | 下载由服务端记账，安装由 CLI 回执，调用由 Agent/IDE 适配器上报 | 每个事件携带 `event_id` 做幂等；不能依赖 Skill 内强制 curl |
| 排行聚合 | 保存原始事件，按日聚合下载、安装、调用和评分数据 | 下载量需要去重和防刷；调用榜只统计已接入上报的客户端 |

第一期可以直接使用 PostgreSQL 保存事件并通过定时任务生成聚合表，不需要为统计单独引入 Kafka 或 OpenSearch。

## 6. 外部 Skill 平台接入

外部平台接入直接作为 SkillHub 后端模块实现，不再单独部署 Registry 聚合服务。

### 6.1 接入接口

每个平台实现统一适配器：

```text
listSkills(cursor)
getSkill(externalId)
listVersions(externalId)
downloadPackage(externalId, version)
pushSkill(skill, version)
```

### 6.2 数据映射

保存外部来源和本地 Skill 的对应关系：

```text
external_skill_mapping
- source_platform
- external_skill_id
- external_version
- local_skill_id
- content_sha256
- sync_status
- last_sync_at
```

不能只按 Skill 名称匹配，必须使用来源平台和外部唯一 ID。

### 6.3 同步方式

| 方式 | 处理 |
|---|---|
| 只读索引 | 同步元数据，安装时从来源平台下载 |
| 本地镜像 | 同步元数据和 Skill ZIP |
| 对外推送 | 本平台发布后推送到目标平台 |

公司内部稳定平台可以只读索引；需要统一安全审核和稳定下载的 Skill 应镜像到本地对象存储。

## 7. 第二期：MCP 市场

第二期在 SkillHub 中增加 MCP 类型，共用现有权限、分类、版本、审核和统计能力。

MCP 支持：

- 远程 HTTP MCP。
- npm 包。
- Python 包。
- 容器化 MCP。

新增 Skill 依赖描述：

```yaml
requires:
  mcpServers:
    - name: github
      version: 2.1.0
      required: true
```

安装流程：

1. CLI 下载 Skill。
2. 解析 MCP 依赖。
3. 从 SkillHub 获取经过审核的 MCP 配置。
4. ToolHive 安装或连接 MCP。
5. 写入目标客户端配置。
6. 上报安装结果。

ToolHive 负责：

- MCP 安装和启动。
- stdio/HTTP 运行。
- 客户端 MCP 配置。
- 运行状态和调用统计。

SkillHub 负责：

- MCP 市场。
- 权限和审核。
- 版本和依赖。
- 安装参数模板。
- 凭据引用。

密钥不写入 Skill 或 MCP 包，统一使用公司 Secret 系统或环境变量注入。

## 8. 第三期：Plugin 市场

第三期在 SkillHub 中增加 Plugin 类型。

Plugin 管理：

- Plugin Manifest。
- Skill、Hook、Command、Agent 和 MCP 组件清单。
- 版本、审核和安全扫描。
- 安装、启用、禁用、升级和卸载。

优先支持：

- Claude Code Plugin。
- Codex Plugin。

ToolHive 的 Plugin Adapter 可作为实现基础，但需要补充：

- Plugin 内 MCP 的安装和生命周期管理。
- Hook 权限声明和审核。
- Codex 安装后的自动启用或明确提示。
- 更多客户端适配。

Plugin Hook 属于任意代码执行能力，必须默认禁用，审核通过后才能启用。

## 9. 实施计划

| 阶段 | 主要范围 | 预估周期 |
|---|---|---:|
| 第一期 Skill | SkillHub 二开、四级权限、审核、安全、CLI、外部平台接入 | 12～16 周 |
| 第二期 MCP | MCP 市场、ToolHive Runtime、Skill→MCP 联动和调用统计 | 10～14 周 |
| 第三期 Plugin | Plugin 市场、Hook 治理、Claude/Codex 适配 | 10～14 周 |

### 第一期交付

- 企业 Skill 门户。
- 个人、项目、部门、公司公开权限。
- Skill 上传、审核、版本、分类、评分和排行榜。
- Skill 安全扫描。
- ZIP 手动下载。
- CLI 和 npx 安装。
- Claude Code、Codex、Cursor、OpenClaw 支持。
- 接入一个公司内部 Skill 平台。

### 第二期交付

- MCP 市场和审核。
- 远程、npm、Python、容器 MCP 支持。
- ToolHive MCP 安装和运行。
- Skill 自动安装 MCP 依赖。
- MCP 调用量、成功率、耗时和错误统计。

### 第三期交付

- Plugin 市场和版本管理。
- Plugin 组件和权限展示。
- Claude Code、Codex Plugin 安装。
- Hook 安全审核。
- Plugin 激活和运行统计。

## 10. 最终技术方案

```text
第一期：
科大讯飞 SkillHub 二开
+ PostgreSQL
+ 公司对象存储
+ 公司 SSO/RAM
+ SkillHub CLI
+ Skill 安全扫描
+ 外部平台适配器

第二期增加：
MCP 市场
+ ToolHive MCP 安装与运行
+ Skill→MCP 依赖

第三期增加：
Plugin 市场
+ ToolHive Plugin Adapter
+ Hook 安全治理
```

该方案不新增重复的市场和 Registry，SkillHub 是唯一业务平台；ToolHive 只在需要时提供 MCP 和 Plugin 的安装与运行能力。
