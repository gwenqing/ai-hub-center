import { describe, expect, it, vi } from 'vitest'

vi.mock('@tanstack/react-router', () => ({
  Link: ({ children }: { children: unknown }) => children,
  useNavigate: () => vi.fn(),
}))

vi.mock('react-i18next', async () => {
  const actual = await vi.importActual<typeof import('react-i18next')>('react-i18next')
  return {
    ...actual,
    useTranslation: () => ({
      t: (key: string) => key,
    }),
  }
})

vi.mock('@/shared/brand', () => ({
  BRAND: { name: 'AI 资源中心', initial: 'AI' },
}))

vi.mock('@/shared/components/landing-quick-start', () => ({
  LandingQuickStartSection: () => null,
}))

vi.mock('@/features/skill/skill-card', () => ({
  SkillCard: () => null,
}))

vi.mock('@/shared/components/skeleton-loader', () => ({
  SkeletonList: () => null,
}))

vi.mock('@/shared/hooks/use-skill-queries', () => ({
  useSearchSkills: () => ({
    data: { items: [] },
    isLoading: false,
  }),
}))

vi.mock('@/shared/hooks/use-enterprise-queries', () => ({
  usePortalStats: () => ({
    data: { skillCount: 17, publishedVersionCount: 17, downloadCount: 42, installCount: 12, contributorCount: 3, namespaceCount: 5 },
    isLoading: false,
  }),
}))

vi.mock('@/shared/hooks/use-in-view', () => ({
  useInView: () => ({ ref: vi.fn(), inView: true }),
}))

vi.mock('@/shared/lib/search-query', () => ({
  normalizeSearchQuery: (q: string) => q.trim(),
  MAX_SEARCH_INPUT_LENGTH: 200,
}))

vi.mock('@/features/search/search-bar', () => ({
  SearchBar: () => null,
}))

vi.mock('@/shared/ui/button', () => ({
  Button: ({ children }: { children: unknown }) => children,
}))

import { renderToStaticMarkup } from 'react-dom/server'
import { LandingPage } from './landing'

describe('LandingPage', () => {
  it('exports a named component function', () => {
    expect(typeof LandingPage).toBe('function')
  })

  it('renders the brand name and subtitle', () => {
    const html = renderToStaticMarkup(<LandingPage />)

    expect(html).toContain('资源中心')
    expect(html).toContain('landing.hero.title')
    expect(html).toContain('landing.hero.subtitle')
  })

  it('renders the group resource discovery sections', () => {
    const html = renderToStaticMarkup(<LandingPage />)

    expect(html).toContain('landing.resourceTypes.title')
    expect(html).toContain('landing.official.title')
    expect(html).toContain('home.popularTitle')
    expect(html).toContain('home.latestTitle')
  })

  it('presents all planned resource protocols without pretending they are already available', () => {
    const html = renderToStaticMarkup(<LandingPage />)

    expect(html).toContain('landing.searchSuggestions')
    expect(html).toContain('landing.resourceTypes.skill.title')
    expect(html).toContain('landing.resourceTypes.mcp.title')
    expect(html).toContain('landing.resourceTypes.plugin.title')
    expect(html).toContain('landing.resourceTypes.planned')
  })

  it('renders live stats from the portal stats endpoint', () => {
    const html = renderToStaticMarkup(<LandingPage />)

    // 17 resources / 12 installs / 42 downloads / 5 organization spaces from the mocked hook
    expect(html).toContain('17')
    expect(html).toContain('enterprise.stats.skills')
    expect(html).toContain('enterprise.stats.installs')
    expect(html).toContain('enterprise.stats.namespaces')
  })

  it('does not render removed marketing sections', () => {
    const html = renderToStaticMarkup(<LandingPage />)

    expect(html).not.toContain('roadmap')
    expect(html).not.toContain('permissions')
    expect(html).not.toContain('enterprise.features')
  })
})
