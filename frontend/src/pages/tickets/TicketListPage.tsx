import { useTranslation } from 'react-i18next'

function TicketListPage() {
  const { t } = useTranslation()

  return (
    <section className="card">
      <h1>{t('tickets.title')}</h1>
    </section>
  )
}

export default TicketListPage
