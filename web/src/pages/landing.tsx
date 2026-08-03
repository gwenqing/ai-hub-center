import { useNavigate } from '@tanstack/react-router'
import { useTranslation } from 'react-i18next'
import type { ComponentType, Ref } from 'react'
import { Activity, ArrowRight, Building2, Download, PackageOpen, ShieldCheck } from 'lucide-react'
import { SearchBar } from '@/features/search/search-bar'
import { SkillCard } from '@/features/skill/skill-card'
import { SkeletonList } from '@/shared/components/skeleton-loader'
import { LandingQuickStartSection } from '@/shared/components/landing-quick-start'
import { ResourceTypeBrowser } from '@/features/enterprise/resource-type-browser'
import { useSearchSkills } from '@/shared/hooks/use-skill-queries'
import { usePortalStats } from '@/shared/hooks/use-enterprise-queries'
import { normalizeSearchQuery } from '@/shared/lib/search-query'
import { formatCompactCount } from '@/shared/lib/number-format'
import { useInView } from '@/shared/hooks/use-in-view'
import { Button } from '@/shared/ui/button'
import { BRAND } from '@/shared/brand'
import type { SkillSummary } from '@/api/types'

const SEARCH_SUGGESTIONS = ['development', 'automation', 'documents', 'research'] as const

/**
 * AI 资源中心首页。
 * 目标：同事打开就能找到资源、装上用起来。
 * 没有推销内容。
 */
export function LandingPage() {
  const { t } = useTranslation()
  const navigate = useNavigate()

  const { data: featuredSkills, isLoading: isLoadingFeatured } = useSearchSkills({ label: 'official', sort: 'downloads', size: 6 })
  const { data: popularSkills, isLoading: isLoadingPopular } = useSearchSkills({ sort: 'downloads', size: 6 })
  const { data: latestSkills, isLoading: isLoadingLatest } = useSearchSkills({ sort: 'newest', size: 6 })
  const { data: stats } = usePortalStats()

  const heroView = useInView()
  const typeView = useInView()
  const featuredView = useInView()
  const popularView = useInView()
  const latestView = useInView()
  const statsView = useInView()
  const qsView = useInView()

  const handleSearch = (query: string) =>
    navigate({ to: '/search', search: { q: normalizeSearchQuery(query), sort: 'relevance', page: 0, starredOnly: false } })

  const handleSkillClick = (namespace: string, slug: string) =>
    navigate({ to: `/space/${namespace}/${encodeURIComponent(slug)}` })

  const browseAll = (sort: 'downloads' | 'newest' | 'relevance') =>
    navigate({ to: '/search', search: { q: '', sort, page: 0, starredOnly: false } })

  return (
    <div className="overflow-hidden pb-20">
      <section
        ref={heroView.ref}
        className={`landing-hero relative isolate transition-all duration-700 ${heroView.inView ? 'translate-y-0 opacity-100' : 'translate-y-4 opacity-0'}`}
      >
        <div className="landing-hero-grid" aria-hidden="true" />
        <div className="relative mx-auto flex max-w-6xl flex-col items-center px-6 pb-14 pt-16 text-center md:px-12 md:pb-16 md:pt-20">
          <div className="mb-5 inline-flex items-center gap-2 rounded-full border border-white/70 bg-white/65 px-4 py-2 text-sm font-medium text-slate-600 shadow-sm backdrop-blur-xl">
            <Building2 className="h-4 w-4 text-indigo-500" aria-hidden="true" />
            {BRAND.name} · {t('landing.badge')}
          </div>

          <h1 className="max-w-5xl text-balance text-4xl font-semibold tracking-[-0.045em] text-slate-950 sm:text-5xl md:text-6xl">
            {t('landing.hero.title')}
          </h1>
          <p className="mt-5 max-w-3xl text-balance text-base leading-relaxed text-slate-600 md:text-lg">
            {t('landing.hero.subtitle')}
          </p>

          <div className="landing-search-panel mt-8 w-full max-w-3xl rounded-[28px] border border-white/80 bg-white/60 p-3 shadow-[0_28px_70px_-30px_rgba(79,70,229,0.4)] backdrop-blur-2xl md:p-5">
            <SearchBar placeholder={t('landing.hero.searchPlaceholder')} onSearch={handleSearch} />
            <div className="mt-3 flex flex-wrap items-center justify-center gap-2 px-2">
              <span className="text-xs text-slate-400">{t('landing.searchSuggestions')}</span>
              {SEARCH_SUGGESTIONS.map((suggestion) => {
                const label = t(`landing.suggestions.${suggestion}`)
                return (
                  <button
                    key={suggestion}
                    type="button"
                    onClick={() => handleSearch(label)}
                    className="rounded-full bg-slate-900/[0.05] px-3 py-1.5 text-xs text-slate-500 transition-colors hover:bg-white hover:text-indigo-600 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500/60"
                  >
                    {label}
                  </button>
                )
              })}
            </div>
          </div>

          <div className="mt-5 flex flex-wrap items-center justify-center gap-4 text-sm text-slate-500">
            <span className="inline-flex items-center gap-1.5">
              <ShieldCheck className="h-4 w-4 text-emerald-600" aria-hidden="true" />
              {t('landing.permissionNote')}
            </span>
            <Button onClick={() => browseAll('relevance')} variant="ghost" className="h-9 rounded-full px-4 text-indigo-600">
              {t('home.browseSkills')}
              <ArrowRight className="ml-2 h-4 w-4" aria-hidden="true" />
            </Button>
          </div>
        </div>
      </section>

      <div className="mx-auto max-w-6xl space-y-16 px-6 pt-14 md:px-12 md:pt-16">
        <section
          ref={typeView.ref}
          className={`transition-all duration-500 ${typeView.inView ? 'translate-y-0 opacity-100' : 'translate-y-4 opacity-0'}`}
        >
          <SectionHeading title={t('landing.resourceTypes.title')} description={t('landing.resourceTypes.description')} />
          <div className="mt-6">
            <ResourceTypeBrowser skillCount={stats?.skillCount} />
          </div>
        </section>

        <SkillSection
          sectionRef={featuredView.ref}
          isVisible={featuredView.inView}
          eyebrow={t('landing.official.eyebrow')}
          title={t('landing.official.title')}
          description={t('landing.official.description')}
          emptyMessage={t('landing.official.empty')}
          isLoading={isLoadingFeatured}
          skills={featuredSkills?.items ?? []}
          onViewAll={() => navigate({ to: '/search', search: { q: '', label: 'official', sort: 'downloads', page: 0, starredOnly: false } })}
          onSkillClick={handleSkillClick}
        />

        <SkillSection
          sectionRef={popularView.ref}
          isVisible={popularView.inView}
          eyebrow={t('landing.popular.eyebrow')}
          title={t('home.popularTitle')}
          description={t('home.popularDescription')}
          isLoading={isLoadingPopular}
          skills={popularSkills?.items ?? []}
          onViewAll={() => browseAll('downloads')}
          onSkillClick={handleSkillClick}
        />

        <SkillSection
          sectionRef={latestView.ref}
          isVisible={latestView.inView}
          eyebrow={t('landing.fresh')}
          title={t('home.latestTitle')}
          description={t('home.latestDescription')}
          isLoading={isLoadingLatest}
          skills={latestSkills?.items ?? []}
          onViewAll={() => browseAll('newest')}
          onSkillClick={handleSkillClick}
        />
      </div>

      <section
        ref={statsView.ref}
        className={`mx-auto mt-16 max-w-6xl px-6 transition-all duration-500 md:px-12 ${statsView.inView ? 'translate-y-0 opacity-100' : 'translate-y-4 opacity-0'}`}
      >
        <div className="rounded-[28px] border border-slate-200/80 bg-slate-950 px-6 py-7 text-white md:px-9">
          <div className="mb-6">
            <div className="text-xs font-semibold uppercase tracking-[0.2em] text-cyan-300">{t('landing.stats.eyebrow')}</div>
            <h2 className="mt-2 text-xl font-semibold md:text-2xl">{t('landing.stats.title')}</h2>
          </div>
          <div className="grid grid-cols-2 gap-6 md:grid-cols-4">
            <StatItem icon={PackageOpen} value={stats?.skillCount} label={t('enterprise.stats.skills')} />
            <StatItem icon={Activity} value={stats?.installCount} label={t('enterprise.stats.installs')} />
            <StatItem icon={Download} value={stats?.downloadCount} label={t('enterprise.stats.downloads')} />
            <StatItem icon={Building2} value={stats?.namespaceCount} label={t('enterprise.stats.namespaces')} />
          </div>
        </div>
      </section>

      <section
        ref={qsView.ref}
        className={`mt-20 border-t border-slate-200/70 bg-white/50 transition-all duration-500 ${qsView.inView ? 'translate-y-0 opacity-100' : 'translate-y-4 opacity-0'}`}
      >
        <LandingQuickStartSection />
      </section>
    </div>
  )
}

interface SectionHeadingProps {
  title: string
  description: string
}

function SectionHeading({ title, description }: SectionHeadingProps) {
  return (
    <div className="max-w-2xl">
      <h2 className="text-2xl font-semibold tracking-tight text-slate-950 md:text-3xl">{title}</h2>
      <p className="mt-2 text-sm leading-relaxed text-slate-500 md:text-base">{description}</p>
    </div>
  )
}

interface SkillSectionProps {
  sectionRef: Ref<HTMLElement>
  isVisible: boolean
  eyebrow: string
  title: string
  description: string
  emptyMessage?: string
  isLoading: boolean
  skills: SkillSummary[]
  onViewAll: () => void
  onSkillClick: (namespace: string, slug: string) => void
}

function SkillSection({
  sectionRef,
  isVisible,
  eyebrow,
  title,
  description,
  emptyMessage,
  isLoading,
  skills,
  onViewAll,
  onSkillClick,
}: SkillSectionProps) {
  const { t } = useTranslation()

  return (
    <section
      ref={sectionRef}
      className={`transition-all duration-500 ${isVisible ? 'translate-y-0 opacity-100' : 'translate-y-4 opacity-0'}`}
    >
      <div className="mb-7 flex items-end justify-between gap-5">
        <div>
          <div className="mb-3 text-xs font-semibold uppercase tracking-[0.2em] text-indigo-500">{eyebrow}</div>
          <SectionHeading title={title} description={description} />
        </div>
        <Button variant="ghost" onClick={onViewAll} className="hidden shrink-0 rounded-full sm:inline-flex">
          {t('home.viewAll')}
        </Button>
      </div>
      {isLoading ? (
        <SkeletonList count={6} />
      ) : skills.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-slate-50/70 px-6 py-10 text-center text-sm text-slate-500">
          {emptyMessage ?? t('search.noResults')}
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {skills.map((skill) => (
            <SkillCard key={skill.id} skill={skill} onClick={() => onSkillClick(skill.namespace, skill.slug)} />
          ))}
        </div>
      )}
      <Button variant="ghost" onClick={onViewAll} className="mt-5 w-full rounded-full sm:hidden">
        {t('home.viewAll')}
      </Button>
    </section>
  )
}

interface StatItemProps {
  icon: ComponentType<{ className?: string; strokeWidth?: number }>
  value?: number
  label: string
}

function StatItem({ icon: Icon, value, label }: StatItemProps) {
  return (
    <div className="flex items-center gap-3">
      <Icon className="hidden h-5 w-5 text-cyan-300 sm:block" strokeWidth={1.8} aria-hidden="true" />
      <div>
        <div className="text-2xl font-semibold tabular-nums md:text-3xl">
          {value === undefined ? '—' : formatCompactCount(value)}
        </div>
        <div className="mt-1 text-xs text-slate-400 md:text-sm">{label}</div>
      </div>
    </div>
  )
}
