import { renderToStaticMarkup } from 'react-dom/server'
import { describe, expect, it, vi } from 'vitest'

vi.mock('react-i18next', () => ({
  useTranslation: () => ({
    t: (key: string, values?: { number?: number }) => (
      values?.number ? `${key}:${values.number}` : key
    ),
  }),
}))

import { PublishWorkflow } from './publish-workflow'

describe('PublishWorkflow', () => {
  it('shows one technology-neutral resource delivery journey', () => {
    const html = renderToStaticMarkup(<PublishWorkflow />)

    expect(html).toContain('publish.workflow.steps.upload.title')
    expect(html).toContain('publish.workflow.steps.understand.title')
    expect(html).toContain('publish.workflow.steps.govern.title')
    expect(html).toContain('publish.workflow.steps.deliver.title')
    expect(html).not.toContain('MCP')
    expect(html).not.toContain('Plugin')
  })
})
