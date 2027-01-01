import { useEffect, useState, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { toast } from 'sonner'
import { getCraftsmen } from '../../api/craftsmen'
import { assignCraftsman } from '../../api/tickets'
import { TRADES, type Trade } from '../../types/auth'
import type { Craftsman } from '../../types/craftsman'
import type { Ticket, TicketCategory } from '../../types/ticket'
import { errorMessage } from '../../utils/errorMessage'

const TRADE_FOR_CATEGORY: Record<TicketCategory, Trade> = {
  WINDOWS_DOORS: 'GLAZIER',
  PLUMBING: 'PLUMBER',
  HEATING: 'HEATING',
  ELECTRICAL: 'ELECTRICIAN',
  PAYMENT: 'OTHER',
  OTHER: 'CARETAKER',
}

type AssignCraftsmanFormProps = {
  ticket: Ticket
  onAssigned: (ticket: Ticket) => void
}

function AssignCraftsmanForm({ ticket, onAssigned }: AssignCraftsmanFormProps) {
  const { t } = useTranslation()

  const [trade, setTrade] = useState<Trade>(
    ticket.assignee?.trade ?? TRADE_FOR_CATEGORY[ticket.category],
  )
  const [craftsmen, setCraftsmen] = useState<Craftsman[] | null>(null)
  const [loadError, setLoadError] = useState(false)
  const [craftsmanId, setCraftsmanId] = useState('')
  const [saving, setSaving] = useState(false)
  const [saveError, setSaveError] = useState<string | null>(null)

  useEffect(() => {
    let ignore = false

    getCraftsmen(trade)
      .then((data) => {
        if (!ignore) setCraftsmen(data)
      })
      .catch(() => {
        if (!ignore) setLoadError(true)
      })

    return () => {
      ignore = true
    }
  }, [trade])

  const options = (craftsmen ?? []).filter((craftsman) => craftsman.id !== ticket.assignee?.id)

  function handleTradeChange(newTrade: Trade) {
    setTrade(newTrade)
    setCraftsmen(null)
    setLoadError(false)
    setCraftsmanId('')
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!craftsmanId) return

    setSaving(true)
    setSaveError(null)

    try {
      const updated = await assignCraftsman(ticket.id, Number(craftsmanId))
      toast.success(t('ticketDetail.assigned'))
      onAssigned(updated)
    } catch (error) {
      setSaveError(errorMessage(error, t))
    } finally {
      setSaving(false)
    }
  }

  return (
    <form
      className="ticket-detail-section"
      onSubmit={(event) => {
        void handleSubmit(event)
      }}
    >
      <h2>{ticket.assignee ? t('ticketDetail.reassignTitle') : t('ticketDetail.assignTitle')}</h2>

      {(ticket.appointmentFrom || ticket.proposals.length > 0) && (
        <p className="ticket-detail-hint">{t('ticketDetail.reassignHint')}</p>
      )}

      <div className="ticket-assign-fields">
        <div className="ticket-field">
          <label htmlFor="assign-trade">{t('ticketDetail.tradeLabel')}</label>
          <select
            id="assign-trade"
            value={trade}
            onChange={(event) => handleTradeChange(event.target.value as Trade)}
          >
            {TRADES.map((option) => (
              <option key={option} value={option}>
                {t(`trade.${option}`)}
              </option>
            ))}
          </select>
        </div>

        <div className="ticket-field">
          <label htmlFor="assign-craftsman">{t('ticketDetail.craftsmanLabel')}</label>
          <select
            id="assign-craftsman"
            value={craftsmanId}
            disabled={options.length === 0}
            onChange={(event) => setCraftsmanId(event.target.value)}
          >
            <option value="">{t('ticketDetail.chooseCraftsman')}</option>
            {options.map((craftsman) => (
              <option key={craftsman.id} value={craftsman.id}>
                {craftsman.companyName} · {craftsman.fullName}
              </option>
            ))}
          </select>
        </div>

        <button type="submit" className="button" disabled={saving || !craftsmanId}>
          {saving ? t('ticketDetail.assigning') : t('ticketDetail.assign')}
        </button>
      </div>

      {craftsmen !== null && options.length === 0 && (
        <p className="ticket-detail-hint">
          {ticket.assignee
            ? t('ticketDetail.noOtherCraftsmenForTrade')
            : t('ticketDetail.noCraftsmenForTrade')}
        </p>
      )}
      {loadError && <p className="ticket-detail-error">{t('common.error')}</p>}
      {saveError && <p className="ticket-detail-error">{saveError}</p>}
    </form>
  )
}

export default AssignCraftsmanForm
