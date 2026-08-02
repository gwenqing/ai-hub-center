import type { ResourceType } from '@/api/types'
import { cn } from '@/shared/lib/utils'

const RESOURCE_TYPE_STYLES: Record<ResourceType, string> = {
  SKILL: 'border-violet-200 bg-violet-50 text-violet-700 dark:border-violet-800 dark:bg-violet-950/50 dark:text-violet-300',
  MCP: 'border-cyan-200 bg-cyan-50 text-cyan-700 dark:border-cyan-800 dark:bg-cyan-950/50 dark:text-cyan-300',
  PLUGIN: 'border-amber-200 bg-amber-50 text-amber-700 dark:border-amber-800 dark:bg-amber-950/50 dark:text-amber-300',
}

const RESOURCE_TYPE_LABELS: Record<ResourceType, string> = {
  SKILL: 'Skill',
  MCP: 'MCP',
  PLUGIN: 'Plugin',
}

interface ResourceTypeBadgeProps {
  type?: ResourceType
  className?: string
}

/** Identifies the package protocol represented by a resource. */
export function ResourceTypeBadge({ type = 'SKILL', className }: ResourceTypeBadgeProps) {
  return (
    <span
      className={cn(
        'inline-flex shrink-0 items-center rounded-md border px-2 py-0.5 text-[11px] font-semibold leading-4 tracking-wide',
        RESOURCE_TYPE_STYLES[type],
        className,
      )}
    >
      {RESOURCE_TYPE_LABELS[type]}
    </span>
  )
}
