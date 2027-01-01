import { useState, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { toast } from 'sonner'
import { updateTicketStatus } from '../../api/tickets'
import type { Ticket } from '../../types/ticket'
import { errorMessage } from '../../utils/errorMessage'

type CloseTicketFormProps = {
  ticket: Ticket
  onClosed: (ticket: Ticket) => void
}

function CloseTicketForm({ ticket, onClosed }: CloseTicketFormProps) {
  const { t } = useTranslation()
  const isPayment = ticket.category === 'PAYMENT'

  const [reason, setReason] = useState('')
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<string | null>(null)

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!reason.trim()) return

    setSaving(true)
    setError(null)

    try {
      const updated = await updateTicketStatus(ticket.id, 'DONE', reason.trim())
      toast.success(t('ticketDetail.markedDone'))
      onClosed(updated)
    } catch (err) {
      setError(errorMessage(err, t))
    } finally {
      setSaving(false)
    }
  }

  return (
    <form
      className="ticket-detail-section close-ticket"
      onSubmit={(event) => {
        void handleSubmit(event)
      }}
    >
      <h2>{isPayment ? t('closeTicket.titlePayment') : t('closeTicket.title')}</h2>
      <p className="ticket-detail-hint">{t('closeTicket.hint')}</p>

      <div className="ticket-field">
        <label htmlFor="close-reason">{t('closeTicket.reasonLabel')}</label>
        <textarea
          id="close-reason"
          value={reason}
          maxLength={1000}
          placeholder={isPayment ? t('closeTicket.placeholderPayment') : t('closeTicket.placeholder')}
          onChange={(event) => setReason(event.target.value)}
        />
      </div>

      <button
        type="submit"
        className={isPayment ? 'button' : 'button button-secondary'}
        disabled={saving || !reason.trim()}
      >
        {saving ? t('ticketDetail.saving') : t('closeTicket.submit')}
      </button>

      {error && <p className="ticket-detail-error">{error}</p>}
    </form>
  )
}

export default CloseTicketForm
