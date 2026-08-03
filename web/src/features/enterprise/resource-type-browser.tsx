import type { ComponentType } from 'react'
import { useNavigate } from '@tanstack/react-router'
import { useTranslation } from 'react-i18next'
import { Blocks, Braces, Network } from 'lucide-react'
import { cn } from '@/shared/lib/utils'

interface ResourceTypeDefinition {
  key: 'skill' | 'mcp' | 'plugin'
  icon: ComponentType<{ className?: string; strokeWidth?: number }>
  available: boolean
  accentClassName: string
}

const RESOURCE_TYPES: ResourceTypeDefinition[] = [
  {
    key: 'skill',
    icon: Braces,
    available: true,
    accentClassName: 'bg-violet-100 text-violet-700',
  },
  {
    key: 'mcp',
    icon: Network,
    available: false,
    accentClassName: 'bg-cyan-100 text-cyan-700',
  },
  {
    key: 'plugin',
    icon: Blocks,
    available: false,
    accentClassName: 'bg-amber-100 text-amber-700',
  },
]

interface ResourceTypeBrowserProps {
  skillCount?: number
}

/** First-level entry points for the resource protocols supported by the catalog. */
export function ResourceTypeBrowser({ skillCount }: ResourceTypeBrowserProps) {
  const { t } = useTranslation()
  const navigate = useNavigate()

  return (
    <div className="grid gap-4 md:grid-cols-3">
      {RESOURCE_TYPES.map(({ key, icon: Icon, available, accentClassName }) => {
        const content = (
          <>
            <div className={cn('flex h-11 w-11 items-center justify-center rounded-2xl', accentClassName)}>
              <Icon className="h-5 w-5" strokeWidth={1.8} aria-hidden="true" />
            </div>
            <div className="min-w-0 flex-1">
              <div className="flex flex-wrap items-center gap-2">
                <h3 className="font-heading text-lg font-semibold text-slate-950">
                  {t(`landing.resourceTypes.${key}.title`)}
                </h3>
                <span className={cn(
                  'rounded-full px-2 py-0.5 text-[11px] font-semibold',
                  available ? 'bg-emerald-100 text-emerald-700' : 'bg-slate-100 text-slate-500',
                )}>
                  {available
                    ? t('landing.resourceTypes.available', { count: skillCount ?? 0 })
                    : t('landing.resourceTypes.planned')}
                </span>
              </div>
              <p className="mt-1 text-sm leading-6 text-slate-500">
                {t(`landing.resourceTypes.${key}.description`)}
              </p>
            </div>
          </>
        )

        if (!available) {
          return (
            <div key={key} className="flex items-start gap-4 rounded-2xl border border-slate-200/80 bg-white/65 p-5 opacity-80">
              {content}
            </div>
          )
        }

        return (
          <button
            key={key}
            type="button"
            onClick={() => navigate({ to: '/search', search: { q: '', sort: 'relevance', page: 0, starredOnly: false } })}
            className="flex items-start gap-4 rounded-2xl border border-slate-200/80 bg-white p-5 text-left shadow-sm transition-all hover:-translate-y-0.5 hover:border-violet-300 hover:shadow-md focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary/70"
          >
            {content}
          </button>
        )
      })}
    </div>
  )
}
