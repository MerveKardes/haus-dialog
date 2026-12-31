import { useState, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { Plus, X } from 'lucide-react'
import { toast } from 'sonner'
import { proposeAppointments } from '../../api/tickets'
import type { AppointmentWindow, Ticket } from '../../types/ticket'
import { errorMessage } from '../../utils/errorMessage'
import { formatTimeRange } from '../../utils/format'

const SLOTS = [
  { id: '8-10', from: 8, to: 10 },
  { id: '9-12', from: 9, to: 12 },
  { id: '12-15', from: 12, to: 15 },
  { id: '15-18', from: 15, to: 18 },
] as const

const MAX_WINDOWS = 3

type Row = {
  key: number
  date: string
  slotId: string
}

type ProposeAppointmentsFormProps = {
  ticketId: number
  onProposed: (ticket: Ticket) => void
  onCancel?: () => void
}

function pad(value: number): string {
  return String(value).padStart(2, '0')
}

function todayIso(): string {
  const now = new Date()
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`
}

function toWindow(row: Row): AppointmentWindow {
  const slot = SLOTS.find((item) => item.id === row.slotId) ?? SLOTS[0]
  return {
    appointmentFrom: new Date(`${row.date}T${pad(slot.from)}:00`).toISOString(),
    appointmentTo: new Date(`${row.date}T${pad(slot.to)}:00`).toISOString(),
  }
}

function ProposeAppointmentsForm({ ticketId, onProposed, onCancel }: ProposeAppointmentsFormProps) {
  const { t, i18n } = useTranslation()
  const language = i18n.resolvedLanguage ?? 'de'

  const [rows, setRows] = useState<Row[]>([{ key: 0, date: '', slotId: SLOTS[1].id }])
  const [nextKey, setNextKey] = useState(1)
  const [sending, setSending] = useState(false)
  const [error, setError] = useState<string | null>(null)

  function updateRow(key: number, change: Partial<Row>) {
    setRows((current) => current.map((row) => (row.key === key ? { ...row, ...change } : row)))
  }

  function addRow() {
    setRows((current) => [...current, { key: nextKey, date: '', slotId: SLOTS[1].id }])
    setNextKey((key) => key + 1)
  }

  function removeRow(key: number) {
    setRows((current) => current.filter((row) => row.key !== key))
  }

  function validate(): string | null {
    if (rows.some((row) => !row.date)) {
      return t('jobDetail.dateRequired')
    }
    const unique = new Set(rows.map((row) => `${row.date} ${row.slotId}`))
    if (unique.size !== rows.length) {
      return t('jobDetail.duplicateWindow')
    }
    if (rows.some((row) => Date.parse(toWindow(row).appointmentFrom) < Date.now())) {
      return t('errors.APPOINTMENT_IN_PAST')
    }
    return null
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()

    const validationError = validate()
    setError(validationError)
    if (validationError) return

    setSending(true)

    try {
      const updated = await proposeAppointments(ticketId, rows.map(toWindow))
      toast.success(t('jobDetail.sent'))
      onProposed(updated)
    } catch (err) {
      setError(errorMessage(err, t))
    } finally {
      setSending(false)
    }
  }

  return (
    <form className="propose-form" onSubmit={(event) => void handleSubmit(event)} noValidate>
      {rows.map((row, index) => {
        const number = index + 1
        return (
          <fieldset key={row.key} className="propose-row">
            <legend>{t('jobDetail.windowLabel', { number })}</legend>

            <div className="ticket-field">
              <label htmlFor={`proposal-date-${row.key}`}>{t('jobDetail.dateLabel')}</label>
              <input
                id={`proposal-date-${row.key}`}
                type="date"
                min={todayIso()}
                value={row.date}
                onChange={(event) => updateRow(row.key, { date: event.target.value })}
              />
            </div>

            <div className="ticket-field">
              <label htmlFor={`proposal-slot-${row.key}`}>{t('jobDetail.slotLabel')}</label>
              <select
                id={`proposal-slot-${row.key}`}
                value={row.slotId}
                onChange={(event) => updateRow(row.key, { slotId: event.target.value })}
              >
                {SLOTS.map((slot) => (
                  <option key={slot.id} value={slot.id}>
                    {formatTimeRange(
                      new Date(2000, 0, 1, slot.from),
                      new Date(2000, 0, 1, slot.to),
                      language,
                    )}
                  </option>
                ))}
              </select>
            </div>

            {rows.length > 1 && (
              <button
                type="button"
                className="button button-secondary propose-remove"
                aria-label={t('jobDetail.removeWindow', { number })}
                title={t('jobDetail.removeWindow', { number })}
                onClick={() => removeRow(row.key)}
              >
                <X size={18} aria-hidden="true" />
              </button>
            )}
          </fieldset>
        )
      })}

      {rows.length < MAX_WINDOWS && (
        <button type="button" className="button button-secondary propose-add" onClick={addRow}>
          <Plus size={18} aria-hidden="true" />
          {t('jobDetail.addWindow')}
        </button>
      )}

      {error && <p className="ticket-detail-error">{error}</p>}

      <div className="ticket-detail-actions">
        <button type="submit" className="button" disabled={sending}>
          {sending ? t('jobDetail.sending') : t('jobDetail.send')}
        </button>
        {onCancel && (
          <button
            type="button"
            className="button button-secondary"
            disabled={sending}
            onClick={onCancel}
          >
            {t('jobDetail.cancel')}
          </button>
        )}
      </div>
    </form>
  )
}

export default ProposeAppointmentsForm
