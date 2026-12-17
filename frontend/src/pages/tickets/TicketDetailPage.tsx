import { useEffect, useState } from 'react'
import { isAxiosError } from 'axios'
import { useTranslation } from 'react-i18next'
import { MapPin } from 'lucide-react'
import { Link, useLocation, useParams } from 'react-router-dom'
import { toast } from 'sonner'
import { getTicket, updateTicketStatus } from '../../api/tickets'
import type { Ticket, TicketStatus } from '../../types/ticket'
import CommentThread from '../../components/CommentThread'
import StatusBadge from '../../components/StatusBadge'
import { useAuth } from '../../context/useAuth'
import { errorMessage } from '../../utils/errorMessage'
import { ticketMeta } from '../../utils/ticketMeta'
import AssignCraftsmanForm from './AssignCraftsmanForm'
import './TicketDetailPage.css'

function TicketDetailPage() {
  const { t, i18n } = useTranslation()
  const { id } = useParams<{ id: string }>()
  const listSearch = (useLocation().state as { listSearch?: string } | null)?.listSearch
  const { role } = useAuth()
  const isManager = role === 'MANAGER'

  const [ticket, setTicket] = useState<Ticket | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(false)
  const [notFound, setNotFound] = useState(false)

  const [saving, setSaving] = useState(false)
  const [saveError, setSaveError] = useState<string | null>(null)

  useEffect(() => {
    let ignore = false

    async function fetchTicket() {
      setLoading(true)
      setError(false)
      setNotFound(false)

      if (!id || Number.isNaN(Number(id))) {
        setNotFound(true)
        setLoading(false)
        return
      }

      try {
        const data = await getTicket(Number(id))

        if (!ignore) {
          setTicket(data)
        }
      } catch (err) {
        if (!ignore) {
          if (isAxiosError(err) && err.response?.status === 404) {
            setNotFound(true)
          } else {
            setError(true)
          }
        }
      } finally {
        if (!ignore) {
          setLoading(false)
        }
      }
    }

    void fetchTicket()

    return () => {
      ignore = true
    }
  }, [id])

  async function changeStatus(status: TicketStatus) {
    if (!ticket) return

    setSaving(true)
    setSaveError(null)

    try {
      const updated = await updateTicketStatus(ticket.id, status)
      setTicket(updated)
      toast.success(status === 'DONE' ? t('ticketDetail.markedDone') : t('ticketDetail.reopened'))
    } catch (err) {
      setSaveError(errorMessage(err, t))
    } finally {
      setSaving(false)
    }
  }

  const backLink = (
    <Link to={listSearch ? `/meldungen?${listSearch}` : '/meldungen'} className="ticket-detail-back">
      {t('ticketDetail.back')}
    </Link>
  )

  if (loading || notFound || error || !ticket) {
    let message = t('common.error')
    if (loading) message = t('common.loading')
    else if (notFound) message = t('ticketDetail.notFound')

    return (
      <section className="card">
        {backLink}
        <p>{message}</p>
      </section>
    )
  }

  const isPayment = ticket.category === 'PAYMENT'
  const canMarkDone =
    ticket.status === 'IN_PROGRESS' || (isPayment && ticket.status === 'OPEN')
  const canReopen = ticket.status === 'DONE'

  return (
    <section className="card">
      {backLink}

      <div className="ticket-detail-header">
        <h1>{ticket.title}</h1>
        <StatusBadge status={ticket.status} />
      </div>

      <p className="ticket-detail-meta">
        <MapPin size={14} aria-hidden="true" />
        {ticketMeta(ticket, t, i18n.resolvedLanguage ?? 'de', isManager)}
      </p>

      <div className="ticket-detail-section">
        <h2>{t('ticketDetail.description')}</h2>
        <p className="ticket-detail-description">{ticket.description}</p>
      </div>

      {!isPayment && (
        <div className="ticket-detail-section">
          <h2>{t('ticketDetail.craftsman')}</h2>
          <p>
            {ticket.assignee
              ? `${ticket.assignee.companyName} · ${t(`trade.${ticket.assignee.trade}`)}`
              : t('ticketDetail.noCraftsman')}
          </p>
        </div>
      )}

      {isManager && !isPayment && ticket.status !== 'DONE' && (
        <AssignCraftsmanForm
          key={ticket.assignee?.id ?? 'unassigned'}
          ticket={ticket}
          onAssigned={setTicket}
        />
      )}

      {isManager && (canMarkDone || canReopen) && (
        <div className="ticket-detail-section">
          <h2>{t('ticketDetail.actionsTitle')}</h2>
          <div className="ticket-detail-actions">
            {canMarkDone && (
              <button
                type="button"
                className="button"
                disabled={saving}
                onClick={() => {
                  void changeStatus('DONE')
                }}
              >
                {saving ? t('ticketDetail.saving') : t('ticketDetail.markDone')}
              </button>
            )}
            {canReopen && (
              <button
                type="button"
                className="button button-secondary"
                disabled={saving}
                onClick={() => {
                  void changeStatus('OPEN')
                }}
              >
                {saving ? t('ticketDetail.saving') : t('ticketDetail.reopen')}
              </button>
            )}
          </div>
          {saveError && <p className="ticket-detail-error">{saveError}</p>}
        </div>
      )}

      <div className="ticket-detail-section">
        <h2>{t('comments.title')}</h2>
        <CommentThread ticketId={ticket.id} />
      </div>
    </section>
  )
}

export default TicketDetailPage
