import { useState, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { toast } from 'sonner'
import { getErrorCode } from '../../api/client'
import { pickAppointment } from '../../api/tickets'
import type { Ticket } from '../../types/ticket'
import { errorMessage } from '../../utils/errorMessage'
import { formatAppointmentWindow } from '../../utils/format'

type PickAppointmentFormProps = {
  ticket: Ticket
  now: number
  onPicked: (ticket: Ticket) => void
}

function PickAppointmentForm({ ticket, now, onPicked }: PickAppointmentFormProps) {
  const { t, i18n } = useTranslation()
  const language = i18n.resolvedLanguage ?? 'de'

  const [proposalId, setProposalId] = useState<number | null>(null)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<string | null>(null)

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (proposalId === null) return

    setSaving(true)
    setError(null)

    try {
      const updated = await pickAppointment(ticket.id, proposalId)
      toast.success(t('pickAppointment.picked'))
      onPicked(updated)
    } catch (err) {
      setError(
        getErrorCode(err) === 'APPOINTMENT_SLOT_TAKEN'
          ? t('pickAppointment.slotTaken')
          : errorMessage(err, t),
      )
    } finally {
      setSaving(false)
    }
  }

  return (
    <form className="pick-appointment" onSubmit={(event) => void handleSubmit(event)}>
      <fieldset>
        <legend>{t('pickAppointment.title')}</legend>
        <div className="pick-appointment-options">
          {ticket.proposals.map((proposal) => {
            const past = Date.parse(proposal.appointmentFrom) <= now
            return (
              <label
                key={proposal.id}
                className={past ? 'pick-appointment-option past' : 'pick-appointment-option'}
              >
                <input
                  type="radio"
                  name={`proposal-${ticket.id}`}
                  value={proposal.id}
                  disabled={past}
                  checked={proposalId === proposal.id}
                  onChange={() => setProposalId(proposal.id)}
                />
                <span>
                  {formatAppointmentWindow(proposal.appointmentFrom, proposal.appointmentTo, language)}
                  {past && ` · ${t('pickAppointment.past')}`}
                </span>
              </label>
            )
          })}
        </div>
      </fieldset>

      <p className="ticket-detail-hint">{t('pickAppointment.hint')}</p>

      {error && <p className="ticket-detail-error">{error}</p>}

      <button type="submit" className="button" disabled={saving || proposalId === null}>
        {saving ? t('pickAppointment.saving') : t('pickAppointment.submit')}
      </button>
    </form>
  )
}

export default PickAppointmentForm
