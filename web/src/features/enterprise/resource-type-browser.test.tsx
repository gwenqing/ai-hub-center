import { renderToStaticMarkup } from 'react-dom/server'
import { describe, expect, it, vi } from 'vitest'

vi.mock('@tanstack/react-router', () => ({
  useNavigate: () => vi.fn(),
}))

vi.mock('react-i18next', () => ({
  useTranslation: () => ({
    t: (key: string) => key,
  }),
}))

import { ResourceTypeBrowser } from './resource-type-browser'

describe('ResourceTypeBrowser', () => {
  it('shows Skill, MCP, and Plugin as first-level resource types', () => {
    const html = renderToStaticMarkup(<ResourceTypeBrowser skillCount={17} />)

    expect(html).toContain('landing.resourceTypes.skill.title')
    expect(html).toContain('landing.resourceTypes.mcp.title')
    expect(html).toContain('landing.resourceTypes.plugin.title')
    expect(html).toContain('landing.resourceTypes.available')
    expect(html).toContain('landing.resourceTypes.planned')
  })
})
