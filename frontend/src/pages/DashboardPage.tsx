import { useTranslation } from 'react-i18next'

function DashboardPage() {
  const { t } = useTranslation()

  return (
    <section className="card">
      <h1>{t('dashboard.title')}</h1>
      <p className="muted">{t('dashboard.welcome')}</p>
    </section>
  )
}

export default DashboardPage
