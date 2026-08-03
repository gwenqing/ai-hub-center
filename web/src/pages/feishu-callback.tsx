import { useEffect, useRef } from 'react'
import { useNavigate, useSearch } from '@tanstack/react-router'
import { useTranslation } from 'react-i18next'
import { useFeishuLogin } from '@/features/auth/use-feishu-auth'

export function FeishuCallbackPage() {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const search = useSearch({ from: '/auth/feishu/callback' })
  const login = useFeishuLogin()
  const started = useRef(false)
  const { mutateAsync } = login

  useEffect(() => {
    if (!search.code || !search.state || started.current) return
    started.current = true
    void mutateAsync({ code: search.code, state: search.state })
      .then(() => navigate({ to: '/dashboard' }))
      .catch(() => undefined)
  }, [mutateAsync, navigate, search.code, search.state])

  const missingParameters = !search.code || !search.state
  return (
    <div className="flex min-h-[60vh] items-center justify-center">
      <div className="glass-strong w-full max-w-md rounded-2xl p-8 text-center">
        <h1 className="text-2xl font-bold">{t('login.feishuCallbackTitle')}</h1>
        <p className={`mt-3 text-sm ${missingParameters || login.error ? 'text-red-600' : 'text-muted-foreground'}`}>
          {missingParameters
            ? t('login.feishuCallbackInvalid')
            : login.error
              ? login.error.message
              : t('login.feishuCallbackWorking')}
        </p>
      </div>
    </div>
  )
}
