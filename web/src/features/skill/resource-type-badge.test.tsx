import { renderToStaticMarkup } from 'react-dom/server'
import { describe, expect, it } from 'vitest'
import { ResourceTypeBadge } from './resource-type-badge'

describe('ResourceTypeBadge', () => {
  it.each([
    ['SKILL', 'Skill'],
    ['MCP', 'MCP'],
    ['PLUGIN', 'Plugin'],
  ] as const)('renders the %s resource type', (type, label) => {
    expect(renderToStaticMarkup(<ResourceTypeBadge type={type} />)).toContain(`>${label}</span>`)
  })

  it('defaults existing resources to Skill', () => {
    expect(renderToStaticMarkup(<ResourceTypeBadge />)).toContain('>Skill</span>')
  })
})
