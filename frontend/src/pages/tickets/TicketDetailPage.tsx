import { useEffect, useState } from 'react'
import { isAxiosError } from 'axios'
import { useTranslation } from 'react-i18next'
import { CalendarClock, CalendarPlus, MapPin, Pencil } from 'lucide-react'
import { Link, useLocation, useParams } from 'react-router-dom'
import { toast } from 'sonner'
import { getTicket, updateTicketStatus } from '../../api/tickets'
import type { Ticket, TicketStatus } from '../../types/ticket'
import CommentThread from '../../components/CommentThread'
import { HighlightItem, HighlightStrip } from '../../components/HighlightStrip'
import StatusBadge from '../../components/StatusBadge'
import TicketProgress from '../../components/TicketProgress'
import { useAuth } from '../../context/useAuth'
import { errorMessage } from '../../utils/errorMessage'
import { formatAppointmentWindow } from '../../utils/format'
import { ticketMeta } from '../../utils/ticketMeta'
import AssignCraftsmanForm from './AssignCraftsmanForm'
import CloseTicketForm from './CloseTicketForm'
import PickAppointmentForm from './PickAppointmentForm'
import './TicketDetailPage.css'

function TicketDetailPage() {
  const { t, i18n } = useTranslation()
  const { id } = useParams<{ id: string }>()
  const listSearch = (useLocation().state as { listSearch?: string } | null)?.listSearch
  const { role } = useAuth()
  const isManager = role === 'MANAGER'
  const isTenant = role === 'TENANT'

  const [ticket, setTicket] = useState<Ticket | null>(null)
  const [loadedAt, setLoadedAt] = useState(0)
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
          setLoadedAt(Date.now())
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
  const canMarkDone = ticket.status === 'IN_PROGRESS'
  const canReopen = ticket.status === 'DONE'

  return (
    <section className="card">
      {backLink}

      <div className="ticket-detail-header">
        <h1>{ticket.title}</h1>
        <div className="ticket-detail-header-side">
          <StatusBadge status={ticket.status} />
          {isTenant && ticket.status === 'OPEN' && (
            <Link to={`/meldungen/${ticket.id}/bearbeiten`} className="button button-secondary ticket-edit-link">
              <Pencil size={16} aria-hidden="true" />
              {t('ticketDetail.edit')}
            </Link>
          )}
        </div>
      </div>

      <p className="ticket-detail-meta">
        <MapPin size={14} aria-hidden="true" />
        {ticketMeta(ticket, t, i18n.resolvedLanguage ?? 'de', isManager)}
      </p>

      <TicketProgress ticket={ticket} />

      {isTenant && <TenantHighlight ticket={ticket} now={loadedAt} />}

      <div className="ticket-detail-section">
        <h2>{t('ticketDetail.description')}</h2>
        <p className="ticket-detail-description">{ticket.description}</p>
      </div>

      {!isPayment && (
        <div className="ticket-detail-section">
          <h2>{t('ticketDetail.craftsman')}</h2>
          <CraftsmanInfo ticket={ticket} isTenant={isTenant} now={loadedAt} onChange={setTicket} />
        </div>
      )}

      {isManager && !isPayment && ticket.status !== 'DONE' && (
        <AssignCraftsmanForm
          key={ticket.assignee?.id ?? 'unassigned'}
          ticket={ticket}
          onAssigned={setTicket}
        />
      )}

      {isManager && ticket.status === 'OPEN' && <CloseTicketForm ticket={ticket} onClosed={setTicket} />}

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
        <CommentThread key={ticket.status} ticketId={ticket.id} />
      </div>
    </section>
  )
}

type TenantHighlightProps = {
  ticket: Ticket
  now: number
}

function TenantHighlight({ ticket, now }: TenantHighlightProps) {
  const { t, i18n } = useTranslation()
  const language = i18n.resolvedLanguage ?? 'de'

  if (ticket.status !== 'IN_PROGRESS' || !ticket.assignee) return null
  const company = ticket.assignee.companyName

  let item = null
  if (ticket.appointmentFrom && ticket.appointmentTo) {
    if (Date.parse(ticket.appointmentTo) > now) {
      item = (
        <HighlightItem
          icon={<CalendarClock size={22} aria-hidden="true" />}
          title={t('ticketDetail.stripComes', {
            company,
            window: formatAppointmentWindow(ticket.appointmentFrom, ticket.appointmentTo, language),
          })}
          text={t('ticketDetail.stripBeHome')}
        />
      )
    }
  } else if (ticket.proposals.length > 0) {
    item = (
      <HighlightItem
        icon={<CalendarPlus size={22} aria-hidden="true" />}
        title={t('ticketDetail.stripChoose')}
        text={t('ticketDetail.stripProposals', { company, count: ticket.proposals.length })}
      />
    )
  }

  if (!item) return null

  return (
    <div className="ticket-detail-highlight">
      <HighlightStrip>{item}</HighlightStrip>
    </div>
  )
}

type CraftsmanInfoProps = {
  ticket: Ticket
  isTenant: boolean
  now: number
  onChange: (ticket: Ticket) => void
}

function CraftsmanInfo({ ticket, isTenant, now, onChange }: CraftsmanInfoProps) {
  const { t, i18n } = useTranslation()
  const language = i18n.resolvedLanguage ?? 'de'

  if (!ticket.assignee) {
    return <p>{t('ticketDetail.noCraftsman')}</p>
  }

  const company = ticket.assignee.companyName
  const active = ticket.status === 'IN_PROGRESS'

  if (active && ticket.appointmentFrom && ticket.appointmentTo) {
    return (
      <>
        <p className="ticket-appointment-line">
          <CalendarClock size={18} aria-hidden="true" />
          {t('ticketDetail.appointmentLine', {
            company,
            window: formatAppointmentWindow(ticket.appointmentFrom, ticket.appointmentTo, language),
          })}
        </p>
        {isTenant && <p className="ticket-detail-hint">{t('ticketDetail.changeAppointmentHint')}</p>}
      </>
    )
  }

  return (
    <>
      <p>{`${company} · ${t(`trade.${ticket.assignee.trade}`)}`}</p>

      {active && ticket.proposals.length > 0 && isTenant && (
        <PickAppointmentForm ticket={ticket} now={now} onPicked={onChange} />
      )}

      {active && ticket.proposals.length > 0 && !isTenant && (
        <div className="appointment-box waiting ticket-proposals">
          <p className="appointment-box-label">{t('ticketDetail.proposalsWaiting')}</p>
          <ul className="appointment-proposals">
            {ticket.proposals.map((proposal) => (
              <li key={proposal.id}>
                {formatAppointmentWindow(proposal.appointmentFrom, proposal.appointmentTo, language)}
              </li>
            ))}
          </ul>
        </div>
      )}

      {active && ticket.proposals.length === 0 && (
        <p className="ticket-detail-hint">
          {isTenant ? t('ticketDetail.noAppointmentTenant') : t('ticketDetail.noAppointmentManager')}
        </p>
      )}
    </>
  )
}

export default TicketDetailPage
