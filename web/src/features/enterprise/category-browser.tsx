import { useState } from 'react'
import type { ComponentType } from 'react'
import { useNavigate } from '@tanstack/react-router'
import { useTranslation } from 'react-i18next'
import { UserRound, GitCommitHorizontal, Wrench, Shapes } from 'lucide-react'
import { useEnterpriseCategories } from '@/shared/hooks/use-enterprise-queries'
import { normalizeSearchQuery } from '@/shared/lib/search-query'
import { formatCompactCount } from '@/shared/lib/number-format'

/** 维度图标。用 lucide 而非 emoji，跨平台渲染一致且更贴合企业风格。 */
const DIM_ICONS: Record<string, ComponentType<{ className?: string; strokeWidth?: number }>> = {
  role: UserRound,
  sdlc: GitCommitHorizontal,
  'tech-stack': Wrench,
}

interface CategoryBrowserProps {
  /** 默认展开的维度 slug；不传则展示第一个 */
  defaultDimension?: string
}

/**
 * 多维分类浏览器。
 *
 * 顶部维度标签栏切换，下方显示选中维度的分类项网格。
 * 点击任意分类项跳转到关键词搜索。
 */
export function CategoryBrowser({ defaultDimension }: CategoryBrowserProps) {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const { data: dimensions, isLoading } = useEnterpriseCategories()

  const [activeDimSlug, setActiveDimSlug] = useState<string | undefined>(defaultDimension)
  const resolvedDim =
    dimensions?.find((d) => d.slug === (activeDimSlug ?? defaultDimension)) ?? dimensions?.[0]

  const handleItemClick = (_itemSlug: string, displayName: string) => {
    navigate({
      to: '/search',
      search: {
        q: normalizeSearchQuery(displayName),
        sort: 'relevance',
        page: 0,
        starredOnly: false,
      },
    })
  }

  if (isLoading) {
    return (
      <div className="space-y-4">
        {/* dimension tabs skeleton */}
        <div className="flex gap-2 flex-wrap">
          {[1, 2, 3].map((i) => (
            <div
              key={i}
              className="h-8 w-28 animate-pulse rounded-full"
              style={{ background: 'hsl(var(--muted))' }}
            />
          ))}
        </div>
        {/* items skeleton */}
        <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5 gap-3">
          {Array.from({ length: 10 }).map((_, i) => (
            <div
              key={i}
              className="h-16 animate-pulse rounded-xl"
              style={{ background: 'hsl(var(--muted))' }}
            />
          ))}
        </div>
      </div>
    )
  }

  if (!dimensions || dimensions.length === 0) return null

  return (
    <div className="space-y-5">
      {/* 维度切换标签 */}
      <div className="flex gap-2 flex-wrap" role="tablist" aria-label={t('enterprise.categories.dimensionTabs')}>
        {dimensions.map((dim) => {
          const isActive = (activeDimSlug ?? dimensions[0]?.slug) === dim.slug
          return (
            <button
              key={dim.slug}
              role="tab"
              aria-selected={isActive}
              onClick={() => setActiveDimSlug(dim.slug)}
              className={`
                flex items-center gap-1.5 px-4 py-1.5 rounded-full text-sm font-medium
                border transition-all duration-150 focus-visible:outline-none
                focus-visible:ring-2 focus-visible:ring-primary/70
                ${isActive ? 'text-white border-transparent' : 'border-transparent hover:border-primary/30'}
              `}
              style={
                isActive
                  ? { background: 'var(--brand-gradient)', boxShadow: '0 2px 8px hsl(var(--primary)/0.25)' }
                  : { background: 'hsl(var(--secondary))', color: 'hsl(var(--muted-foreground))' }
              }
            >
              {(() => {
                const Icon = DIM_ICONS[dim.slug] ?? Shapes
                return <Icon className="w-3.5 h-3.5" strokeWidth={2} aria-hidden="true" />
              })()}
              {dim.displayName}
            </button>
          )
        })}
      </div>

      {/* 分类项：横排 chip，比网格更紧凑，也不需要占位图标 */}
      {resolvedDim && (
        <div className="flex flex-wrap gap-2" role="tabpanel">
          {resolvedDim.items.map((item) => (
            <button
              key={item.slug}
              onClick={() => handleItemClick(item.slug, item.displayName)}
              className="
                inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg border text-sm
                cursor-pointer transition-colors duration-150
                hover:border-primary/40 hover:text-primary
                focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary/70
              "
              style={{
                background: 'hsl(var(--card))',
                borderColor: 'hsl(var(--border-card))',
                color: 'hsl(var(--foreground))',
              }}
            >
              {item.displayName}
              {item.skillCount > 0 && (
                <span
                  className="text-xs tabular-nums px-1.5 py-0.5 rounded"
                  style={{ background: 'hsl(var(--secondary))', color: 'hsl(var(--text-muted))' }}
                >
                  {formatCompactCount(item.skillCount)}
                </span>
              )}
            </button>
          ))}
        </div>
      )}
    </div>
  )
}
