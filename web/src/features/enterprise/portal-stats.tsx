import { useTranslation } from 'react-i18next'
import { formatCompactCount } from '@/shared/lib/number-format'
import { usePortalStats } from '@/shared/hooks/use-enterprise-queries'

/**
 * 门户首页真实统计条。
 *
 * 数据全部来自 /api/v1/enterprise/stats，不使用任何占位数字。
 * 加载中显示骨架，请求失败则整块隐藏，避免展示误导性的 0。
 */
export function PortalStats() {
  const { t } = useTranslation()
  const { data, isLoading, isError } = usePortalStats()

  if (isError) {
    return null
  }

  const metrics = [
    { key: 'skills', value: data?.skillCount },
    { key: 'versions', value: data?.publishedVersionCount },
    { key: 'downloads', value: data?.downloadCount },
    { key: 'contributors', value: data?.contributorCount },
    { key: 'categories', value: data?.categoryItemCount },
  ] as const

  return (
    <dl className="flex flex-wrap items-start justify-center gap-x-12 gap-y-6 sm:gap-x-16">
      {metrics.map((metric) => (
        <div key={metric.key} className="text-center">
          <dt className="order-2 mt-1 text-sm" style={{ color: 'hsl(var(--text-muted))' }}>
            {t(`enterprise.stats.${metric.key}`)}
          </dt>
          <dd className="order-1 text-3xl font-bold tabular-nums sm:text-4xl text-brand-gradient">
            {isLoading || metric.value === undefined ? (
              <span
                className="inline-block h-9 w-14 animate-pulse rounded-md align-middle sm:h-10"
                style={{ background: 'hsl(var(--muted))' }}
                aria-hidden="true"
              />
            ) : (
              formatCompactCount(metric.value)
            )}
          </dd>
        </div>
      ))}
    </dl>
  )
}
