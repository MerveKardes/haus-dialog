import { useTranslation } from 'react-i18next'
import type { TicketStatus } from '../types/ticket'
import './StatusBadge.css'

type StatusBadgeProps = {
  status: TicketStatus
}

const STATUS_CLASS: Record<TicketStatus, string> = {
  OPEN: 'open',
  IN_PROGRESS: 'in-progress',
  DONE: 'done',
}

function StatusBadge({ status }: StatusBadgeProps) {
  const { t } = useTranslation()

  return (
    <span className={`status-badge ${STATUS_CLASS[status]}`}>
      {t(`ticketStatus.${status}`)}
    </span>
  )
}

export default StatusBadge
