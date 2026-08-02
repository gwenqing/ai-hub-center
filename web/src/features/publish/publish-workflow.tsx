import { FileUp, Orbit, Rocket, ShieldCheck } from 'lucide-react'
import { useTranslation } from 'react-i18next'

const STEPS = [
  { key: 'upload', icon: FileUp },
  { key: 'understand', icon: Orbit },
  { key: 'govern', icon: ShieldCheck },
  { key: 'deliver', icon: Rocket },
] as const

/** Shows the single resource publication journey without exposing implementation categories. */
export function PublishWorkflow() {
  const { t } = useTranslation()

  return (
    <section className="overflow-hidden rounded-2xl border border-border/70 bg-card shadow-sm">
      <div className="border-b border-border/60 bg-gradient-to-r from-primary/10 via-primary/5 to-transparent px-5 py-4">
        <h2 className="font-semibold text-foreground">{t('publish.workflow.title')}</h2>
        <p className="mt-1 text-sm text-muted-foreground">{t('publish.workflow.description')}</p>
      </div>
      <ol className="grid gap-px bg-border/60 sm:grid-cols-2 lg:grid-cols-4">
        {STEPS.map(({ key, icon: Icon }, index) => (
          <li key={key} className="relative bg-card px-5 py-5">
            <div className="flex items-center gap-3">
              <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-primary/10 text-primary">
                <Icon className="h-4 w-4" aria-hidden="true" />
              </div>
              <div>
                <div className="text-[11px] font-semibold uppercase tracking-[0.14em] text-muted-foreground">
                  {t('publish.workflow.step', { number: index + 1 })}
                </div>
                <div className="mt-0.5 text-sm font-semibold text-foreground">
                  {t(`publish.workflow.steps.${key}.title`)}
                </div>
              </div>
            </div>
            <p className="mt-3 text-xs leading-relaxed text-muted-foreground">
              {t(`publish.workflow.steps.${key}.description`)}
            </p>
          </li>
        ))}
      </ol>
    </section>
  )
}
