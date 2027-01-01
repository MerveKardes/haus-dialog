import { useTranslation } from 'react-i18next'
import type { Ticket, TicketStatus } from '../types/ticket'
import { formatShortDate } from '../utils/format'
import './TicketProgress.css'

type Step = {
  status: TicketStatus
  label: string
  date: string | null
}

type TicketProgressProps = {
  ticket: Ticket
}

const STATUS_ORDER: Record<TicketStatus, number> = { OPEN: 0, IN_PROGRESS: 1, DONE: 2 }

function TicketProgress({ ticket }: TicketProgressProps) {
  const { t, i18n } = useTranslation()
  const language = i18n.resolvedLanguage ?? 'de'

  const steps: Step[] = [
    { status: 'OPEN', label: t('progress.reported'), date: ticket.createdAt },
    { status: 'IN_PROGRESS', label: t('progress.inProgress'), date: ticket.assignedAt },
    { status: 'DONE', label: t('progress.done'), date: ticket.doneAt },
  ]
  const closedWithoutCraftsman = ticket.status === 'DONE' && !ticket.assignedAt
  const visibleSteps =
    ticket.category === 'PAYMENT' || closedWithoutCraftsman
      ? steps.filter((step) => step.status !== 'IN_PROGRESS')
      : steps
  const current = STATUS_ORDER[ticket.status]

  return (
    <ol className="ticket-progress" aria-label={t('progress.label')}>
      {visibleSteps.map((step) => {
        const order = STATUS_ORDER[step.status]
        let state = 'upcoming'
        if (order === current) state = 'current'
        else if (order < current) state = 'complete'

        return (
          <li
            key={step.status}
            className={`ticket-progress-step ${state} ${step.status.toLowerCase()}`}
            aria-current={state === 'current' ? 'step' : undefined}
          >
            <span className="ticket-progress-bar" aria-hidden="true" />
            <span className="ticket-progress-label">
              {step.date && state !== 'upcoming'
                ? `${step.label} · ${formatShortDate(step.date, language)}`
                : step.label}
            </span>
          </li>
        )
      })}
    </ol>
  )
}

export default TicketProgress
