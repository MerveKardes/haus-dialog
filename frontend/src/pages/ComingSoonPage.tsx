import type { ParseKeys } from 'i18next'
import { useTranslation } from 'react-i18next'

type ComingSoonPageProps = {
  title: ParseKeys
}

function ComingSoonPage({ title }: ComingSoonPageProps) {
  const { t } = useTranslation()

  return (
    <section className="card">
      <h1>{t(title)}</h1>
      <p className="muted">{t('comingSoon.text')}</p>
    </section>
  )
}

export default ComingSoonPage
