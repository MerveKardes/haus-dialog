import { useState, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import {
  TICKET_CATEGORIES,
  TICKET_LOCATIONS,
  type CreateTicketRequest,
  type TicketCategory,
  type TicketLocation,
} from '../../types/ticket'
import './TicketForm.css'

type TicketFormProps = {
  initial?: CreateTicketRequest
  submitLabel: string
  submittingLabel: string
  cancelTo: string
  error: string | null
  onSubmit: (values: CreateTicketRequest) => Promise<void>
}

function TicketForm({ initial, submitLabel, submittingLabel, cancelTo, error, onSubmit }: TicketFormProps) {
  const { t } = useTranslation()

  const [title, setTitle] = useState(initial?.title ?? '')
  const [description, setDescription] = useState(initial?.description ?? '')
  const [category, setCategory] = useState<TicketCategory | ''>(initial?.category ?? '')
  const [location, setLocation] = useState<TicketLocation | ''>(initial?.location ?? '')
  const [submitting, setSubmitting] = useState(false)

  const categories = TICKET_CATEGORIES.filter((c) => c !== 'PAYMENT' || c === initial?.category)

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()

    if (category === '' || location === '') return

    setSubmitting(true)
    try {
      await onSubmit({ title, description, category, location })
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <form
      className="ticket-form"
      onSubmit={(event) => {
        void handleSubmit(event)
      }}
    >
      <div className="ticket-form-field">
        <label htmlFor="title">{t('ticketForm.titleLabel')}</label>
        <input
          id="title"
          type="text"
          value={title}
          placeholder={t('ticketForm.titlePlaceholder')}
          maxLength={255}
          required
          onChange={(event) => setTitle(event.target.value)}
        />
      </div>

      <div className="ticket-form-field">
        <label htmlFor="description">{t('ticketForm.descriptionLabel')}</label>
        <textarea
          id="description"
          value={description}
          maxLength={500}
          required
          onChange={(event) => setDescription(event.target.value)}
        />
      </div>

      <div className="ticket-form-field">
        <label htmlFor="category">{t('ticketForm.categoryLabel')}</label>
        <select
          id="category"
          value={category}
          required
          onChange={(event) => setCategory(event.target.value as TicketCategory)}
        >
          <option value="" disabled>
            {t('ticketForm.choose')}
          </option>
          {categories.map((ticketCategory) => (
            <option key={ticketCategory} value={ticketCategory}>
              {t(`ticketCategory.${ticketCategory}`)}
            </option>
          ))}
        </select>
      </div>

      <div className="ticket-form-field">
        <label htmlFor="location">{t('ticketForm.locationLabel')}</label>
        <select
          id="location"
          value={location}
          required
          onChange={(event) => setLocation(event.target.value as TicketLocation)}
        >
          <option value="" disabled>
            {t('ticketForm.choose')}
          </option>
          {TICKET_LOCATIONS.map((ticketLocation) => (
            <option key={ticketLocation} value={ticketLocation}>
              {t(`ticketLocation.${ticketLocation}`)}
            </option>
          ))}
        </select>
      </div>

      {error && <p className="ticket-form-error">{error}</p>}

      <div className="ticket-form-actions">
        <button type="submit" className="button" disabled={submitting}>
          {submitting ? submittingLabel : submitLabel}
        </button>
        <Link to={cancelTo} className="button button-secondary">
          {t('ticketForm.cancel')}
        </Link>
      </div>
    </form>
  )
}

export default TicketForm
