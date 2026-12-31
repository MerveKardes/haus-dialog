import { useEffect, useState } from 'react'
import { isAxiosError } from 'axios'
import { useTranslation } from 'react-i18next'
import { CalendarClock, CircleCheck } from 'lucide-react'
import { Link, useParams } from 'react-router-dom'
import { toast } from 'sonner'
import { getTicket, updateTicketStatus } from '../../api/tickets'
import CommentThread from '../../components/CommentThread'
import StatusBadge from '../../components/StatusBadge'
import type { Ticket } from '../../types/ticket'
import { errorMessage } from '../../utils/errorMessage'
import { formatAppointmentWindow, formatDate } from '../../utils/format'
import { appointmentState, jobPlace } from './jobUtils'
import ProposeAppointmentsForm from './ProposeAppointmentsForm'
import '../tickets/TicketDetailPage.css'
import './JobDetailPage.css'

type LoadState = 'loading' | 'ready' | 'notFound' | 'forbidden' | 'error'

function JobDetailPage() {
  const { t, i18n } = useTranslation()
  const language = i18n.resolvedLanguage ?? 'de'
  const { id } = useParams<{ id: string }>()

  const [ticket, setTicket] = useState<Ticket | null>(null)
  const [loadState, setLoadState] = useState<LoadState>('loading')

  const [saving, setSaving] = useState(false)
  const [saveError, setSaveError] = useState<string | null>(null)

  useEffect(() => {
    let ignore = false

    async function fetchJob() {
      setLoadState('loading')

      if (!id || Number.isNaN(Number(id))) {
        setLoadState('notFound')
        return
      }

      try {
        const data = await getTicket(Number(id))
        if (!ignore) {
          setTicket(data)
          setLoadState('ready')
        }
      } catch (err) {
        if (!ignore) {
          const status = isAxiosError(err) ? err.response?.status : undefined
          if (status === 404) setLoadState('notFound')
          else if (status === 403) setLoadState('forbidden')
          else setLoadState('error')
        }
      }
    }

    void fetchJob()

    return () => {
      ignore = true
    }
  }, [id])

  async function markDone() {
    if (!ticket) return

    setSaving(true)
    setSaveError(null)

    try {
      const updated = await updateTicketStatus(ticket.id, 'DONE')
      setTicket(updated)
      toast.success(t('jobDetail.markedDone'))
    } catch (err) {
      setSaveError(errorMessage(err, t))
    } finally {
      setSaving(false)
    }
  }

  const isDone = ticket?.status === 'DONE'
  const backLink = (
    <Link to={isDone ? '/auftraege/erledigt' : '/auftraege'} className="ticket-detail-back">
      {isDone ? t('jobDetail.backDone') : t('jobDetail.back')}
    </Link>
  )

  if (loadState !== 'ready' || !ticket) {
    const messages: Record<LoadState, string> = {
      loading: t('common.loading'),
      ready: t('common.loading'),
      notFound: t('jobDetail.notFound'),
      forbidden: t('jobDetail.accessDenied'),
      error: t('common.error'),
    }

    return (
      <section className="card">
        {backLink}
        <p>{messages[loadState]}</p>
      </section>
    )
  }

  return (
    <section className="card job-detail">
      {backLink}

      <div className="ticket-detail-header">
        <div>
          <p className="job-detail-number">{t('jobDetail.number', { id: ticket.id })}</p>
          <h1>{ticket.title}</h1>
        </div>
        <StatusBadge status={ticket.status} />
      </div>

      <dl className="job-facts">
        <div>
          <dt>{t('jobDetail.place')}</dt>
          <dd>{jobPlace(ticket, t)}</dd>
        </div>
        <div>
          <dt>{t('jobDetail.category')}</dt>
          <dd>{t(`ticketCategory.${ticket.category}`)}</dd>
        </div>
        <div>
          <dt>{t('jobDetail.reported')}</dt>
          <dd>{formatDate(ticket.createdAt, language)}</dd>
        </div>
        {ticket.assignedAt && (
          <div>
            <dt>{t('jobDetail.assigned')}</dt>
            <dd>{formatDate(ticket.assignedAt, language)}</dd>
          </div>
        )}
        {ticket.doneAt && (
          <div>
            <dt>{t('jobDetail.done')}</dt>
            <dd>{formatDate(ticket.doneAt, language)}</dd>
          </div>
        )}
      </dl>

      <div className="job-description">
        <h2>{t('jobDetail.description')}</h2>
        <p className="ticket-detail-description">{ticket.description}</p>
      </div>

      <div className="ticket-detail-section">
        <h2>{t('jobDetail.appointmentTitle')}</h2>
        <JobAppointment ticket={ticket} onChange={setTicket} />
      </div>

      <div className="ticket-detail-section">
        <h2>{t('comments.title')}</h2>
        <p className="ticket-detail-hint">{t('jobDetail.commentsHint')}</p>
        <CommentThread ticketId={ticket.id} />
      </div>

      {ticket.status === 'IN_PROGRESS' && (
        <div className="ticket-detail-section job-done-action">
          <button
            type="button"
            className="button"
            disabled={saving}
            onClick={() => {
              void markDone()
            }}
          >
            <CircleCheck size={18} aria-hidden="true" />
            {saving ? t('jobDetail.saving') : t('jobDetail.markDone')}
          </button>
          {saveError && <p className="ticket-detail-error">{saveError}</p>}
        </div>
      )}
    </section>
  )
}

type JobAppointmentProps = {
  ticket: Ticket
  onChange: (ticket: Ticket) => void
}

function JobAppointment({ ticket, onChange }: JobAppointmentProps) {
  const { t, i18n } = useTranslation()
  const language = i18n.resolvedLanguage ?? 'de'
  const [replacing, setReplacing] = useState(false)

  const state = appointmentState(ticket)
  const editable = ticket.status === 'IN_PROGRESS'

  function handleProposed(updated: Ticket) {
    setReplacing(false)
    onChange(updated)
  }

  return (
    <div className="job-appointment">
      {state === 'confirmed' && ticket.appointmentFrom && ticket.appointmentTo && (
        <div className="appointment-box confirmed">
          <CalendarClock size={20} aria-hidden="true" />
          <div>
            <p className="appointment-box-label">{t('jobDetail.confirmedLabel')}</p>
            <p className="appointment-box-value">
              {formatAppointmentWindow(ticket.appointmentFrom, ticket.appointmentTo, language)}
            </p>
          </div>
        </div>
      )}

      {state === 'waiting' && (
        <div className="appointment-box waiting">
          <p className="appointment-box-label">{t('jobDetail.proposalsLabel')}</p>
          <ul className="appointment-proposals">
            {ticket.proposals.map((proposal) => (
              <li key={proposal.id}>
                {formatAppointmentWindow(proposal.appointmentFrom, proposal.appointmentTo, language)}
              </li>
            ))}
          </ul>
        </div>
      )}

      {state === 'missing' && <p>{t('jobDetail.noAppointment')}</p>}

      {editable && state === 'missing' && (
        <>
          <p className="ticket-detail-hint">{t('jobDetail.proposeHint')}</p>
          <ProposeAppointmentsForm ticketId={ticket.id} onProposed={handleProposed} />
        </>
      )}

      {editable && state !== 'missing' && !replacing && (
        <button
          type="button"
          className="button button-secondary"
          onClick={() => setReplacing(true)}
        >
          {t('jobDetail.newProposals')}
        </button>
      )}

      {editable && state !== 'missing' && replacing && (
        <>
          <p className="ticket-detail-hint">
            {state === 'confirmed'
              ? t('jobDetail.replaceConfirmedHint')
              : t('jobDetail.replaceProposalsHint')}
          </p>
          <ProposeAppointmentsForm
            ticketId={ticket.id}
            onProposed={handleProposed}
            onCancel={() => setReplacing(false)}
          />
        </>
      )}
    </div>
  )
}

export default JobDetailPage
