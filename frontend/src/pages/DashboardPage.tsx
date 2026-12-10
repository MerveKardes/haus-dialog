import { useTranslation } from 'react-i18next'
import { Navigate } from 'react-router-dom'
import { useAuth } from '../context/useAuth'

function DashboardPage() {
  const { t } = useTranslation()
  const { role } = useAuth()

  if (role === 'CRAFTSMAN') {
    return <Navigate to="/auftraege" replace />
  }

  return (
    <section className="card">
      <h1>{t('dashboard.title')}</h1>
      <p className="muted">{t('dashboard.welcome')}</p>
    </section>
  )
}

export default DashboardPage
