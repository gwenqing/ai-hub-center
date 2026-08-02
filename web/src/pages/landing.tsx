import { useNavigate } from '@tanstack/react-router'
import { useTranslation } from 'react-i18next'
import type { Ref } from 'react'
import { ArrowRight, BadgeCheck, PackageOpen, ShieldCheck, Sparkles, UsersRound } from 'lucide-react'
import { SearchBar } from '@/features/search/search-bar'
import { SkillCard } from '@/features/skill/skill-card'
import { SkeletonList } from '@/shared/components/skeleton-loader'
import { LandingQuickStartSection } from '@/shared/components/landing-quick-start'
import { CategoryBrowser } from '@/features/enterprise/category-browser'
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
 * 公司内部 AI 资源中心首页。
 * 目标：同事打开就能找到资源、装上用起来。
 * 没有推销内容。
 */
export function LandingPage() {
  const { t } = useTranslation()
  const navigate = useNavigate()

  const { data: popularSkills, isLoading: isLoadingPopular } = useSearchSkills({ sort: 'downloads', size: 6 })
  const { data: latestSkills, isLoading: isLoadingLatest } = useSearchSkills({ sort: 'newest', size: 6 })
  const { data: stats } = usePortalStats()

  const heroView = useInView()
  const categoryView = useInView()
  const popularView = useInView()
  const latestView = useInView()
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
        <div className="relative mx-auto flex max-w-6xl flex-col items-center px-6 pb-16 pt-20 text-center md:px-12 md:pb-20 md:pt-28">
          <div className="mb-6 inline-flex items-center gap-2 rounded-full border border-white/70 bg-white/60 px-4 py-2 text-sm font-medium text-slate-600 shadow-sm backdrop-blur-xl">
            <Sparkles className="h-4 w-4 text-indigo-500" aria-hidden="true" />
            {t('landing.badge')}
          </div>

          <h1 className="max-w-4xl text-5xl font-semibold tracking-[-0.05em] text-slate-950 sm:text-6xl md:text-7xl">
            {BRAND.name}
          </h1>
          <p className="mt-5 max-w-2xl text-lg font-medium leading-relaxed text-slate-600 md:text-xl">
            {t('home.subtitle')}
          </p>
          <p className="mt-2 max-w-xl text-sm leading-relaxed text-slate-500 md:text-base">
            {t('home.description')}
          </p>

          <div className="landing-search-panel mt-10 w-full max-w-3xl rounded-[28px] border border-white/80 bg-white/55 p-3 shadow-[0_28px_70px_-30px_rgba(79,70,229,0.4)] backdrop-blur-2xl md:p-5">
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

          <div className="mt-7 flex flex-wrap items-center justify-center gap-3">
            <Button onClick={() => browseAll('downloads')} className="h-11 rounded-full px-6 shadow-lg shadow-indigo-500/20">
              {t('home.browseSkills')}
              <ArrowRight className="ml-2 h-4 w-4" aria-hidden="true" />
            </Button>
            <Button variant="outline" onClick={() => navigate({ to: '/dashboard/publish' })} className="h-11 rounded-full border-white/80 bg-white/65 px-6 backdrop-blur-xl">
              {t('home.publishSkill')}
            </Button>
          </div>
        </div>
      </section>

      <section className="border-y border-slate-200/70 bg-white/70 backdrop-blur-xl">
        <div className="mx-auto grid max-w-6xl grid-cols-2 gap-y-8 px-6 py-8 md:grid-cols-4 md:px-12 md:py-10">
          <div className="flex items-center gap-3 border-r border-slate-200 pr-4">
            <PackageOpen className="hidden h-6 w-6 text-indigo-500 sm:block" strokeWidth={1.7} aria-hidden="true" />
            <div>
              <div className="text-2xl font-semibold tabular-nums text-slate-950 md:text-3xl">
                {stats ? formatCompactCount(stats.skillCount) : '—'}
              </div>
              <div className="mt-1 text-xs text-slate-500 md:text-sm">{t('enterprise.stats.skills')}</div>
            </div>
          </div>
          <div className="flex items-center gap-3 md:border-r md:border-slate-200 md:px-6">
            <BadgeCheck className="hidden h-6 w-6 text-cyan-500 sm:block" strokeWidth={1.7} aria-hidden="true" />
            <div>
              <div className="text-2xl font-semibold tabular-nums text-slate-950 md:text-3xl">
                {stats ? formatCompactCount(stats.publishedVersionCount) : '—'}
              </div>
              <div className="mt-1 text-xs text-slate-500 md:text-sm">{t('enterprise.stats.versions')}</div>
            </div>
          </div>
          <div className="flex items-center gap-3 border-r border-slate-200 pr-4 md:px-6">
            <UsersRound className="hidden h-6 w-6 text-violet-500 sm:block" strokeWidth={1.7} aria-hidden="true" />
            <div>
              <div className="text-2xl font-semibold tabular-nums text-slate-950 md:text-3xl">
                {stats ? formatCompactCount(stats.contributorCount) : '—'}
              </div>
              <div className="mt-1 text-xs text-slate-500 md:text-sm">{t('enterprise.stats.contributors')}</div>
            </div>
          </div>
          <div className="flex items-center gap-3 pl-4 md:pl-6">
            <ShieldCheck className="hidden h-6 w-6 text-emerald-500 sm:block" strokeWidth={1.7} aria-hidden="true" />
            <div>
              <div className="text-base font-semibold text-slate-950 md:text-lg">{t('landing.securityValue')}</div>
              <div className="mt-1 text-xs text-slate-500 md:text-sm">{t('landing.securityLabel')}</div>
            </div>
          </div>
        </div>
      </section>

      <div className="mx-auto max-w-6xl space-y-20 px-6 pt-20 md:px-12">
        <section
          ref={categoryView.ref}
          className={`rounded-[32px] border border-slate-200/80 bg-white/80 p-6 shadow-[0_24px_70px_-48px_rgba(15,23,42,0.35)] transition-all duration-500 md:p-9 ${categoryView.inView ? 'translate-y-0 opacity-100' : 'translate-y-4 opacity-0'}`}
        >
          <SectionHeading title={t('landing.categoryTitle')} description={t('landing.categoryDescription')} />
          <div className="mt-7">
            <CategoryBrowser />
          </div>
        </section>

        <SkillSection
          sectionRef={popularView.ref}
          isVisible={popularView.inView}
          eyebrow={t('landing.curated')}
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
