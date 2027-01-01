import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { useSearchParams } from 'react-router-dom'
import { getCraftsmen } from '../../api/craftsmen'
import { TRADES } from '../../types/auth'
import type { CraftsmanSummary } from '../../types/craftsman'
import '../tickets/TicketListPage.css'
import './CraftsmenPage.css'

function CraftsmenPage() {
  const { t } = useTranslation()
  const [searchParams, setSearchParams] = useSearchParams()
  const trade = TRADES.find((item) => item === searchParams.get('trade'))

  const [craftsmen, setCraftsmen] = useState<CraftsmanSummary[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(false)

  useEffect(() => {
    let ignore = false

    async function fetchCraftsmen() {
      try {
        setLoading(true)
        setError(false)
        const data = await getCraftsmen(trade)
        if (!ignore) setCraftsmen(data)
      } catch {
        if (!ignore) setError(true)
      } finally {
        if (!ignore) setLoading(false)
      }
    }

    void fetchCraftsmen()

    return () => {
      ignore = true
    }
  }, [trade])

  function changeTrade(value: string) {
    setSearchParams(value ? { trade: value } : {}, { replace: true })
  }

  return (
    <section className="card">
      <h1>{t('craftsmen.title')}</h1>
      <p className="muted craftsmen-intro">{t('craftsmen.intro')}</p>

      <div className="ticket-filters">
        <div className="ticket-filter">
          <label htmlFor="trade-filter">{t('craftsmen.tradeFilter')}</label>
          <select id="trade-filter" value={trade ?? ''} onChange={(event) => changeTrade(event.target.value)}>
            <option value="">{t('tickets.all')}</option>
            {TRADES.map((item) => (
              <option key={item} value={item}>
                {t(`trade.${item}`)}
              </option>
            ))}
          </select>
        </div>
      </div>

      {loading && <p>{t('common.loading')}</p>}
      {!loading && error && <p>{t('common.error')}</p>}
      {!loading && !error && craftsmen.length === 0 && <p>{t('craftsmen.empty')}</p>}

      {!loading && !error && craftsmen.length > 0 && (
        <ul className="craftsmen-list">
          {craftsmen.map((craftsman) => (
            <li key={craftsman.id} className="craftsmen-item">
              <div>
                <p className="craftsmen-company">{craftsman.companyName}</p>
                <p className="craftsmen-meta">
                  {`${t(`trade.${craftsman.trade}`)} · ${craftsman.fullName}`}
                </p>
              </div>
              <span className={craftsman.openJobs > 0 ? 'craftsmen-jobs busy' : 'craftsmen-jobs'}>
                {craftsman.openJobs > 0
                  ? t('craftsmen.openJobs', { count: craftsman.openJobs })
                  : t('craftsmen.noOpenJobs')}
              </span>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}

export default CraftsmenPage
