# CLI 发布指南

> 适用仓库：`gwenqing/ai-hub-center`（iFLYTEK SkillHub 的 fork）

## 概述

CLI 发布是一个 **三阶段流程**：

```
本地运行 publish-cli.sh  →  合并 PR  →  手动打 tag（触发 CI 自动发布到 npm）
```

CI 工作流（`.github/workflows/release-cli.yml`）在收到 `cli-v*` 格式的 tag 后自动执行：
1. 构建 & 测试（lint / typecheck / test / build，并校验版本号）
2. 发布到 npm（`@astron-team/skillhub`）
3. 创建 GitHub Release（上传 tar.gz / zip 产物）

---

## ⚠️ Fork 注意事项（首次发布前必读）

### 1. 包名与 npm scope

当前 `cli/package.json` 的包名是：

```json
"name": "@astron-team/skillhub"
```

`@astron-team` 是上游 iFLYTEK 的 npm 组织。**你（gwenqing）没有该 scope 的发布权限**，直接运行 CI 会在 publish-npm 阶段报 `403 Forbidden`。

**选择一种方式处理：**

| 方式 | 操作 | 适用场景 |
|------|------|----------|
| A. 改包名（推荐） | 改为 `@gwenqing/ai-hub-cli` 或 `ai-resource-hub-cli` | 作为独立产品发布 |
| B. 跳过 npm 发布 | CI 手动触发时勾选 `skip_npm=true` | 只要 GitHub Release，不上 npm |
| C. 用上游 npm 包 | 不改包名，本地 `npm link` 测试，不走 CI 发布 | 纯本地调试 |

改包名的操作（选方式 A）：

```bash
# 修改 cli/package.json 中的 name 字段
cd cli
# 将 "@astron-team/skillhub" 改为你的包名，例如 "@gwenqing/skillhub"
# 同时 publishConfig.access 保持 "public"

# pkg-info.ts 会在下次构建时自动重新生成，无需手动修改
```

### 2. publish-cli.sh 中的硬编码链接

`scripts/publish-cli.sh` 第 273 行 PR body 里有一个写死的上游链接：

```
Watch the release: https://github.com/iflytek/skillhub/actions/workflows/release-cli.yml
```

不影响功能，但链接会指向错误的仓库。可按需修改：

```bash
# scripts/publish-cli.sh 第 273 行，替换为你的仓库地址
Watch the release: https://github.com/gwenqing/ai-hub-center/actions/workflows/release-cli.yml
```

### 3. 仓库当前无 commits

仓库目前处于空状态（无 commits、无 tags）。**必须先提交初始代码**，`publish-cli.sh` 才能运行（它要求在干净的 `main` 分支上）：

```bash
git add .
git commit -m "chore: initial commit"
git push origin main
```

---

## 前置条件

| 工具 | 版本要求 | 安装 |
|------|----------|------|
| Node.js | >= 18.0.0 | 已装 (v22.22.2) ✓ |
| Bun | 1.3.13+ | `curl -fsSL https://bun.sh/install \| bash` |
| gh CLI | 任意 | 已装 (2.96.0) ✓，已认证 ✓ |
| npm token | 有目标 scope 发布权限 | npm 控制台生成 |

> Bun 当前未在 PATH 中，每次新开终端需要执行 `source ~/.zshrc` 或重启终端。

### GitHub Actions Secrets 配置

进入 `https://github.com/gwenqing/ai-hub-center/settings/secrets/actions` 添加：

| Secret | 说明 |
|--------|------|
| `NPM_TOKEN` | npm Automation Token（Classic 类型，可绕过 2FA） |

可选 Variable（不配置则用 `https://registry.npmjs.org`）：

| Variable | 示例 |
|----------|------|
| `NPM_REGISTRY` | `https://registry.npmjs.org` |

---

## 发布流程

### 第一步：本地运行 publish-cli.sh

```bash
# 在仓库根目录执行（需在 main 分支，工作区干净）
bash scripts/publish-cli.sh          # patch: 0.1.9 → 0.1.10
bash scripts/publish-cli.sh minor    # minor: 0.1.9 → 0.2.0
bash scripts/publish-cli.sh major    # major: 0.1.9 → 1.0.0
```

脚本会自动：
1. 检查工作区是否干净、是否在 `main` 分支
2. 从 origin 读取最新 `cli-v*` tag，计算新版本号
3. 运行全套本地检查（lint → typecheck → test → build）
4. 创建 `release/cli-vX.Y.Z` 分支，提交版本号变更
5. 推送分支，用 `gh` 自动开 PR

### 第二步：合并 PR

在 GitHub 上 review 并合并 PR。

### 第三步：打 tag 触发 CI

PR 合并后手动执行：

```bash
git fetch origin main
git checkout main
git merge --ff-only origin/main
git tag cli-vX.Y.Z origin/main    # 替换为实际版本号，如 cli-v0.1.10
git push origin cli-vX.Y.Z
```

tag 推送后，CI 自动运行：
- 构建并校验版本号一致性
- 发布到 npm（`npm install -g @astron-team/skillhub@X.Y.Z`）
- 创建 GitHub Release 并上传产物

查看 CI 进度：`https://github.com/gwenqing/ai-hub-center/actions/workflows/release-cli.yml`

---

## 本地构建验证（不走发布流程）

```bash
# 安装依赖
cd cli
bun install

# 完整检查（与 CI 相同）
bun run lint
bun run typecheck
bun test
bun run build

# 验证产物
node dist/index.js version    # 应输出 "SkillHub CLI X.Y.Z"
node dist/index.js --help
```

### 本地安装测试

```bash
# 方式 1：npm link（推荐，改代码后只需重新 build）
cd cli && bun run build
npm link
skillhub --help
npm unlink -g @astron-team/skillhub    # 用完取消

# 方式 2：pack 后安装（模拟真实 npm install -g）
npm pack                               # 生成 astron-team-skillhub-X.Y.Z.tgz
npm install -g ./astron-team-skillhub-*.tgz
skillhub version
```

---

## 故障排查

### `releases must be cut from 'main'`

切换到 main 分支再重试：

```bash
git checkout main && git pull
```

### `git working tree is not clean`

提交或暂存改动：

```bash
git stash  # 或 git commit
```

### `tag cli-vX.Y.Z already exists`

查看已有 tag，换一个更高的版本：

```bash
git tag --list 'cli-v*'
git ls-remote --tags origin 'cli-v*'
```

### CI publish-npm 阶段报 `403 Forbidden`

- 检查 `NPM_TOKEN` secret 是否配置
- 确认 token 对目标包名（scope）有发布权限
- 如果用的是 fork 且没有 `@astron-team` 权限，需先[改包名](#1-包名与-npm-scope)

### `bun: command not found`

```bash
source ~/.zshrc    # 激活 bun 安装时写入的 PATH
# 或重启终端
```

---

## 验证发布结果

```bash
# 查看 npm 上最新版本
npm view @astron-team/skillhub

# 用 npx 临时运行（不安装）
npx @astron-team/skillhub --help

# 全局安装
npm install -g @astron-team/skillhub
skillhub version
```
