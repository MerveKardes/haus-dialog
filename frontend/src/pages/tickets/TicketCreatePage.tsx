import { useState, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { Link, useNavigate } from 'react-router-dom'
import { toast } from 'sonner'
import { createTicket } from '../../api/tickets'
import {
  TICKET_CATEGORIES,
  TICKET_LOCATIONS,
  type TicketCategory,
  type TicketLocation,
} from '../../types/ticket'
import './TicketCreatePage.css'

function TicketCreatePage() {
  const { t } = useTranslation()
  const navigate = useNavigate()

  const [title, setTitle] = useState('')
  const [description, setDescription] = useState('')
  const [category, setCategory] = useState<TicketCategory | ''>('')
  const [location, setLocation] = useState<TicketLocation | ''>('')
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState(false)

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()

    if (category === '' || location === '') return

    setSubmitting(true)
    setError(false)

    try {
      const ticket = await createTicket({
        title,
        description,
        category,
        location,
      })

      toast.success(t('ticketForm.sent'))
      void navigate(`/meldungen/${ticket.id}`)
    } catch {
      setError(true)
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <section className="card">
      <h1>{t('ticketForm.title')}</h1>

      <form
        className="ticket-form"
        onSubmit={(event) => {
          void handleSubmit(event)
        }}
      >
        <div className="ticket-form-field">
          <label htmlFor="title">
            {t('ticketForm.titleLabel')}
          </label>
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
          <label htmlFor="description">
            {t('ticketForm.descriptionLabel')}
          </label>
          <textarea
            id="description"
            value={description}
            maxLength={500}
            required
            onChange={(event) => setDescription(event.target.value)}
          />
        </div>

        <div className="ticket-form-field">
          <label htmlFor="category">
            {t('ticketForm.categoryLabel')}
          </label>
          <select
            id="category"
            value={category}
            required
            onChange={(event) =>
              setCategory(event.target.value as TicketCategory)
            }
          >
            <option value="" disabled>
              {t('ticketForm.choose')}
            </option>

            {TICKET_CATEGORIES.filter((c) => c !== 'PAYMENT').map(
              (ticketCategory) => (
                <option key={ticketCategory} value={ticketCategory}>
                  {t(`ticketCategory.${ticketCategory}`)}
                </option>
              ),
            )}
          </select>
        </div>

        <div className="ticket-form-field">
          <label htmlFor="location">
            {t('ticketForm.locationLabel')}
          </label>
          <select
            id="location"
            value={location}
            required
            onChange={(event) =>
              setLocation(event.target.value as TicketLocation)
            }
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

        {error && <p className="ticket-form-error">{t('common.error')}</p>}

        <div className="ticket-form-actions">
          <button type="submit" className="button" disabled={submitting}>
            {submitting
              ? t('ticketForm.submitting')
              : t('ticketForm.submit')}
          </button>

          <Link to="/meldungen" className="button button-secondary">
            {t('ticketForm.cancel')}
          </Link>
        </div>
      </form>
    </section>
  )
}

export default TicketCreatePage
