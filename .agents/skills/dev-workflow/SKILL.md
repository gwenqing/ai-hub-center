---
name: dev-workflow
description: The complete development workflow for SkillHub contributors including local dev, staging validation, testing, and PR creation. Ensures agents follow the correct sequence of steps.
license: Apache-2.0
---

# Development Workflow Skill

## Trigger

Use this skill when:
- Starting local development
- Running tests or validation
- Preparing a pull request
- Setting up the development environment
- Working with parallel agent worktrees

## Prerequisites

- Java 21+ (`java -version`)
- Maven wrapper (`./mvnw` in `server/`)
- Node.js + pnpm
- Docker + docker compose
- `gh` CLI (for PR creation)
- `curl` (for smoke tests and health checks)

## Workflow Stages

### Stage 1: Local Development (fast iteration)

**Local start:**

```bash
pnpm mw:up
pnpm dev          # Start backend and frontend in the foreground
pnpm mw:down     # Stop PostgreSQL and Redis after dev exits
pnpm db:reset    # Reset and migrate the database (destructive)
pnpm mw:status       # Check service status
```

**Access points:**
- Web UI: `http://localhost:3000`
- Backend API: `http://localhost:8080`
- Scanner: `http://localhost:8000`

**Individual components:**

```bash
pnpm mw:up          # Start PostgreSQL and Redis
pnpm dev:server       # Start backend in foreground (blocking)
pnpm dev:web          # Start Vite dev server (HMR enabled)
pnpm dev:server       # Start or restart backend in the foreground
pnpm mw:down         # Stop dependency services
```

**Backend development**: After editing Java code, run `pnpm dev:server`.

**Frontend development**: Vite HMR enabled — save a file for instant browser updates.

**Scanner**: Disabled by default. Start it separately with `pnpm dev:scanner` when scan integration is needed.

### Stage 2: Testing

| Command | Scope | Notes |
|---------|-------|-------|
| `pnpm test:server` | Backend unit tests | skillhub-app + dependencies (`-am`) |
| `pnpm test:server` | All backend modules | All modules via `./mvnw test` |
| `pnpm test:web` | Frontend unit tests | Vitest (pnpm run test) |
| `pnpm test:e2e` | Frontend E2E tests | Playwright |
| `pnpm test:e2e:smoke` | Frontend E2E smoke | Playwright subset |
| `pnpm typecheck` | TypeScript type check | `tsc --noEmit` |
| `pnpm lint` | ESLint check | Frontend linting |

**Important**: Never run `./mvnw -pl skillhub-app clean test` directly under `server/`.
Use `-am` or root pnpm scripts to include dependent modules.

### Stage 3: Staging Regression (pre-PR validation)

```bash
pnpm staging          # Build backend image + frontend static and start staging
pnpm staging:down     # Tear down
pnpm staging:logs     # View backend logs
SERVICE=web pnpm staging:logs  # View Nginx logs
```

Staging validates the containerized deployment path:
- Backend: built as Docker image from local source (`Dockerfile.dev`)
- Frontend: built as static files (`pnpm build`), served by Nginx
- Dependencies: same Postgres/Redis/MinIO as local dev
- Run `./scripts/smoke-test.sh` explicitly after staging is healthy

**Staging URLs:**
- Web UI: `http://localhost`
- Backend API: `http://localhost:8080`

**Staging credentials** (for bootstrap admin):
- Username: `admin`
- Password: `Admin@staging2026`

### Stage 4: Pull Request

```bash
gh pr create               # Create PR after committing and pushing the branch
```

Requirements:
- `gh` CLI installed and authenticated
- Not on main/master branch
- All changes committed (will prompt if uncommitted changes exist)

### Useful Commands

| Command | Description |
|---------|-------------|
| `pnpm generate-api` | Regenerate OpenAPI types from running backend |
| `./scripts/namespace-smoke-test.sh` | Namespace workflow smoke test |
| `pnpm db:reset` | Reset database only (Flyway migrate) |
| `./scripts/validate-release-config.sh` | Validate release env vars (.env.release) |
| `./scripts/smoke-test.sh` | Basic API smoke test (health, auth, labels) |
| `./scripts/namespace-smoke-test.sh` | Namespace CRUD + membership smoke test |
| `./scripts/check-openapi-generated.sh` | Verify OpenAPI types are not stale |
| `pnpm parallel:init -- name` | Create parallel worktree for agent |

### Mock Auth Users

| User ID | Role | Header |
|---------|------|--------|
| `local-user` | Regular user | `X-Mock-User-Id: local-user` |
| `local-admin` | Super admin | `X-Mock-User-Id: local-admin` |

Bootstrap admin (local profile):
- Username: `admin`
- Password: `ChangeMe!2026`

### Smoke Test Coverage

`scripts/smoke-test.sh` validates:
1. Health endpoint (`/actuator/health` → 200)
2. Prometheus metrics (`/actuator/prometheus` → 200)
3. Namespaces API (`/api/v1/namespaces` → 200)
4. Auth required (`/api/v1/auth/me` → 401 without session)
5. User registration flow (with CSRF)
6. Auth me with session
7. Password change
8. Logout + verify 401 after
9. Admin login
10. Label CRUD (admin only)

Additional smoke tests:
- `scripts/namespace-smoke-test.sh` — Namespace creation, membership, publishing
- `scripts/governance-smoke-test.sh` — Governance and moderation
- `scripts/promotion-smoke-test.sh` — Skill promotion between scopes

### Parallel Agent Workflow

For parallel agent development with isolated worktrees:

```bash
pnpm parallel:init -- feature-name           # Create worktree
SOURCES="feat1 feat2" pnpm parallel:sync       # Merge feature branches
SOURCES="feat1 feat2" pnpm parallel:up         # Merge + start dev environment
pnpm parallel:down                             # Stop parallel environment
```

See `docs/13-parallel-workflow.md` for full details.

### Commit Style

Use conventional commit format:

```
<type>(<scope>): <description>
```

Examples:
```
feat(auth): add local account login
fix(publish): resolve null pointer when skill metadata is missing name
docs(deploy): clarify runtime image usage
test(namespace): add membership service edge case tests
refactor(review): extract query repository for governance list
chore(ci): add parallel workflow scripts
```

### Common Issues

| Issue | Solution |
|-------|----------|
| Backend won't start | Check Java version (`java -version`), must be 21+ |
| Port 8080 in use | `lsof -i :8080` to find and kill the process |
| Maven download timeout | Configure mirror in `~/.m2/settings.xml` |
| Frontend won't start | Run `pnpm install` to ensure node_modules exist |
| Staging build fails | Check `Dockerfile.dev` and ensure Maven build succeeds first |
| CSRF errors in tests | Ensure cookie jar is shared and CSRF token refreshed after login |
