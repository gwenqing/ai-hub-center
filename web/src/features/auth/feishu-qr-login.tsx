import { useEffect, useId, useMemo, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { useFeishuQrConfig } from './use-feishu-auth'

const FEISHU_QR_SDK_URL = 'https://lf-package-cn.feishucdn.com/obj/feishu-static/lark/passport/qrcode/LarkSSOSDKWebQRCode-1.0.3.js'
const FEISHU_MESSAGE_ORIGINS = new Set([
  'https://passport.feishu.cn',
  'https://accounts.feishu.cn',
  'https://open.feishu.cn',
])

type FeishuQrOptions = {
  id: string
  goto: string
  width: string
  height: string
  style: string
}

type FeishuQrWindow = Window & {
  QRLogin?: (options: FeishuQrOptions) => unknown
}

type FeishuMessage = {
  tmp_code?: string
  data?: { tmp_code?: string }
}

export function FeishuQrLogin() {
  const { t } = useTranslation()
  const rawId = useId()
  const containerId = useMemo(() => `feishu-qr-${rawId.replace(/[^a-zA-Z0-9_-]/g, '')}`, [rawId])
  const { data: config, isLoading, error } = useFeishuQrConfig()
  const [sdkError, setSdkError] = useState(false)

  useEffect(() => {
    if (!config) return

    const authorizationUrl = new URL('https://passport.feishu.cn/suite/passport/oauth/authorize')
    authorizationUrl.searchParams.set('client_id', config.appId)
    authorizationUrl.searchParams.set('response_type', 'code')
    authorizationUrl.searchParams.set('redirect_uri', config.redirectUri)
    authorizationUrl.searchParams.set('state', config.state)

    const renderQrCode = () => {
      const qrLogin = (window as FeishuQrWindow).QRLogin
      if (!qrLogin) {
        setSdkError(true)
        return
      }
      qrLogin({
        id: containerId,
        goto: authorizationUrl.toString(),
        width: '320',
        height: '320',
        style: 'border: 0;',
      })
    }

    const handleMessage = (event: MessageEvent<FeishuMessage>) => {
      if (!FEISHU_MESSAGE_ORIGINS.has(event.origin)) return
      const tmpCode = event.data?.tmp_code ?? event.data?.data?.tmp_code
      if (!tmpCode) return
      authorizationUrl.searchParams.set('tmp_code', tmpCode)
      window.location.assign(authorizationUrl.toString())
    }

    window.addEventListener('message', handleMessage)
    const existingScript = document.querySelector<HTMLScriptElement>(`script[src="${FEISHU_QR_SDK_URL}"]`)
    if (existingScript) {
      if ((window as FeishuQrWindow).QRLogin) renderQrCode()
      else existingScript.addEventListener('load', renderQrCode, { once: true })
    } else {
      const script = document.createElement('script')
      script.src = FEISHU_QR_SDK_URL
      script.async = true
      script.addEventListener('load', renderQrCode, { once: true })
      script.addEventListener('error', () => setSdkError(true), { once: true })
      document.head.appendChild(script)
    }

    return () => window.removeEventListener('message', handleMessage)
  }, [config, containerId])

  if (isLoading) return <p className="py-10 text-center text-sm text-muted-foreground">{t('login.feishuLoading')}</p>
  if (error || sdkError) return <p className="py-10 text-center text-sm text-red-600">{t('login.feishuLoadFailed')}</p>

  return (
    <div className="space-y-3 text-center">
      <div id={containerId} className="mx-auto flex min-h-80 justify-center" />
      <p className="text-sm text-muted-foreground">{t('login.feishuHint')}</p>
    </div>
  )
}
