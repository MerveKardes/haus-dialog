import { useEffect, useState, type ReactNode } from 'react'
import { useTranslation } from 'react-i18next'
import { CalendarClock, CalendarPlus, ChevronRight, CircleCheck, Clock } from 'lucide-react'
import { Link } from 'react-router-dom'
import { getTickets } from '../../api/tickets'
import StatusBadge from '../../components/StatusBadge'
import type { Ticket } from '../../types/ticket'
import { formatAppointmentWindow, formatDate } from '../../utils/format'
import { appointmentState, jobPlace, sortDoneJobs, sortOpenJobs } from './jobUtils'
import './JobListPage.css'

type JobListPageProps = {
  done?: boolean
}

function JobListPage({ done = false }: JobListPageProps) {
  const { t } = useTranslation()

  const [tickets, setTickets] = useState<Ticket[]>([])
  const [loadedAt, setLoadedAt] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(false)

  useEffect(() => {
    let ignore = false

    async function fetchJobs() {
      setLoading(true)
      setError(false)

      try {
        const data = await getTickets({ status: done ? 'DONE' : 'IN_PROGRESS' })
        if (!ignore) {
          setTickets(done ? sortDoneJobs(data) : sortOpenJobs(data))
          setLoadedAt(Date.now())
        }
      } catch {
        if (!ignore) {
          setError(true)
        }
      } finally {
        if (!ignore) {
          setLoading(false)
        }
      }
    }

    void fetchJobs()

    return () => {
      ignore = true
    }
  }, [done])

  const missingCount = tickets.filter((ticket) => appointmentState(ticket) === 'missing').length

  let summary = ''
  if (!loading && !error) {
    summary = done
      ? t('jobs.doneCount', { count: tickets.length })
      : t('jobs.openCount', { count: tickets.length })
    if (!done && missingCount > 0) {
      summary += ` · ${t('jobs.withoutAppointment', { count: missingCount })}`
    }
  }

  return (
    <section className="jobs-page">
      <div>
        <h1>{done ? t('jobs.doneTitle') : t('jobs.title')}</h1>
        {summary && <p className="jobs-summary">{summary}</p>}
      </div>

      {loading && <p className="page-loading">{t('common.loading')}</p>}

      {error && <p className="card">{t('common.error')}</p>}

      {!loading && !error && !done && tickets.length > 0 && <JobHighlight tickets={tickets} now={loadedAt} />}

      {!loading && !error && tickets.length === 0 && (
        <p className="card muted">{done ? t('jobs.emptyDone') : t('jobs.empty')}</p>
      )}

      {!loading && !error && tickets.length > 0 && (
        <div className="job-list">
          {tickets.map((ticket) => (
            <JobCard key={ticket.id} ticket={ticket} />
          ))}
        </div>
      )}
    </section>
  )
}

function JobHighlight({ tickets, now }: { tickets: Ticket[]; now: number }) {
  const { t, i18n } = useTranslation()
  const language = i18n.resolvedLanguage ?? 'de'

  const next = tickets
    .filter((ticket) => ticket.appointmentTo && Date.parse(ticket.appointmentTo) > now)
    .sort((a, b) => Date.parse(a.appointmentFrom ?? '') - Date.parse(b.appointmentFrom ?? ''))[0]
  const missing = tickets.filter((ticket) => appointmentState(ticket) === 'missing')

  return (
    <div className="job-highlight">
      <HighlightItem
        to={next ? `/auftraege/${next.id}` : undefined}
        icon={<CalendarClock size={22} aria-hidden="true" />}
        title={
          next?.appointmentFrom && next.appointmentTo
            ? t('jobs.nextAppointment', {
                window: formatAppointmentWindow(next.appointmentFrom, next.appointmentTo, language),
              })
            : t('jobs.noUpcomingAppointment')
        }
        text={next ? `${next.title} · ${jobPlace(next, t)}` : t('jobs.noUpcomingAppointmentHint')}
      />
      <HighlightItem
        to={missing.length > 0 ? `/auftraege/${missing[0].id}` : undefined}
        icon={<CalendarPlus size={22} aria-hidden="true" />}
        title={
          missing.length > 0
            ? t('jobs.jobsWithoutAppointment', { count: missing.length })
            : t('jobs.allScheduled')
        }
        text={
          missing.length > 0
            ? `${missing[0].title} · ${jobPlace(missing[0], t)}`
            : t('jobs.allScheduledHint')
        }
      />
    </div>
  )
}

type HighlightItemProps = {
  to?: string
  icon: ReactNode
  title: string
  text: string
}

function HighlightItem({ to, icon, title, text }: HighlightItemProps) {
  const content = (
    <>
      <span className="job-highlight-icon">{icon}</span>
      <span className="job-highlight-text">
        <span className="job-highlight-title">{title}</span>
        <span className="job-highlight-sub">{text}</span>
      </span>
      {to && <ChevronRight size={20} aria-hidden="true" />}
    </>
  )

  return to ? (
    <Link to={to} className="job-highlight-item">
      {content}
    </Link>
  ) : (
    <div className="job-highlight-item">{content}</div>
  )
}

function JobCard({ ticket }: { ticket: Ticket }) {
  const { t, i18n } = useTranslation()
  const language = i18n.resolvedLanguage ?? 'de'
  const state = appointmentState(ticket)
  const isDone = ticket.status === 'DONE'

  let badge
  let line
  if (isDone) {
    badge = <StatusBadge status="DONE" />
    line = (
      <span className="job-card-line done">
        <CircleCheck size={16} aria-hidden="true" />
        {t('jobs.doneOn', { date: formatDate(ticket.doneAt ?? ticket.updatedAt, language) })}
      </span>
    )
  } else if (state === 'confirmed' && ticket.appointmentFrom && ticket.appointmentTo) {
    badge = <StatusBadge status={ticket.status} />
    line = (
      <span className="job-card-line confirmed">
        <CalendarClock size={16} aria-hidden="true" />
        {formatAppointmentWindow(ticket.appointmentFrom, ticket.appointmentTo, language)}
      </span>
    )
  } else if (state === 'waiting') {
    badge = <span className="status-badge waiting">{t('jobs.waitingBadge')}</span>
    line = (
      <span className="job-card-line waiting">
        <Clock size={16} aria-hidden="true" />
        {t('jobs.proposalsSent', { count: ticket.proposals.length })}
      </span>
    )
  } else {
    badge = <span className="status-badge open">{t('jobs.missingBadge')}</span>
    line = (
      <span className="job-card-line missing">
        <CalendarPlus size={16} aria-hidden="true" />
        {t('jobs.noAppointment')}
      </span>
    )
  }

  return (
    <Link to={`/auftraege/${ticket.id}`} className="job-card">
      <span className="job-card-top">
        <span className="job-card-title">{ticket.title}</span>
        {badge}
      </span>
      <span className="job-card-place">{jobPlace(ticket, t)}</span>
      {line}
    </Link>
  )
}

export default JobListPage
