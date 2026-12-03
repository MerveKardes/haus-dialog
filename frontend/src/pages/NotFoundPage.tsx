import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'

function NotFoundPage() {
  const { t } = useTranslation()

  return (
    <section className="card">
      <h1>{t('notFound.title')}</h1>
      <p>
        <Link to="/">{t('notFound.backHome')}</Link>
      </p>
    </section>
  )
}

export default NotFoundPage
