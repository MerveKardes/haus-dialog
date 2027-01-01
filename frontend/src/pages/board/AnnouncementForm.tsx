import { useEffect, useState, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { getBuildings } from '../../api/buildings'
import {
  ANNOUNCEMENT_CATEGORIES,
  type AnnouncementCategory,
  type AnnouncementRequest,
} from '../../types/announcement'
import type { Building } from '../../types/building'
import '../tickets/TicketForm.css'
import './BoardPage.css'

type AnnouncementFormProps = {
  initial?: AnnouncementRequest
  submitLabel: string
  submittingLabel: string
  error: string | null
  onSubmit: (values: AnnouncementRequest) => Promise<void>
}

function AnnouncementForm({ initial, submitLabel, submittingLabel, error, onSubmit }: AnnouncementFormProps) {
  const { t } = useTranslation()

  const [title, setTitle] = useState(initial?.title ?? '')
  const [body, setBody] = useState(initial?.body ?? '')
  const [category, setCategory] = useState<AnnouncementCategory | ''>(initial?.category ?? '')
  const [eventDate, setEventDate] = useState(initial?.eventDate ?? '')
  const [buildingId, setBuildingId] = useState<number | null>(initial?.buildingId ?? null)
  const [buildings, setBuildings] = useState<Building[] | null>(null)
  const [buildingsError, setBuildingsError] = useState(false)
  const [submitting, setSubmitting] = useState(false)

  useEffect(() => {
    let ignore = false

    getBuildings()
      .then((data) => {
        if (!ignore) setBuildings(data)
      })
      .catch(() => {
        if (!ignore) setBuildingsError(true)
      })

    return () => {
      ignore = true
    }
  }, [])

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()

    if (category === '') return

    setSubmitting(true)
    try {
      await onSubmit({ title, body, category, eventDate: eventDate || null, buildingId })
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
        <label htmlFor="title">{t('announcementForm.titleLabel')}</label>
        <input
          id="title"
          type="text"
          value={title}
          placeholder={t('announcementForm.titlePlaceholder')}
          maxLength={255}
          required
          onChange={(event) => setTitle(event.target.value)}
        />
      </div>

      <div className="ticket-form-field">
        <label htmlFor="body">{t('announcementForm.bodyLabel')}</label>
        <textarea
          id="body"
          value={body}
          maxLength={2000}
          required
          onChange={(event) => setBody(event.target.value)}
        />
      </div>

      <div className="ticket-form-field">
        <label htmlFor="category">{t('announcementForm.categoryLabel')}</label>
        <select
          id="category"
          value={category}
          required
          onChange={(event) => setCategory(event.target.value as AnnouncementCategory)}
        >
          <option value="" disabled>
            {t('announcementForm.choose')}
          </option>
          {ANNOUNCEMENT_CATEGORIES.map((item) => (
            <option key={item} value={item}>
              {t(`announcementCategory.${item}`)}
            </option>
          ))}
        </select>
      </div>

      <div className="ticket-form-field">
        <label htmlFor="building">{t('announcementForm.buildingLabel')}</label>
        <select
          id="building"
          value={buildingId ?? ''}
          disabled={!buildings}
          onChange={(event) => setBuildingId(event.target.value ? Number(event.target.value) : null)}
        >
          {buildings ? (
            <option value="">{t('board.wholeComplex')}</option>
          ) : (
            <option value={buildingId ?? ''}>{buildingsError ? '–' : t('common.loading')}</option>
          )}
          {buildings?.map((building) => (
            <option key={building.id} value={building.id}>
              {building.name}
            </option>
          ))}
        </select>
      </div>

      <div className="ticket-form-field">
        <label htmlFor="eventDate">{t('announcementForm.eventDateLabel')}</label>
        <input
          id="eventDate"
          type="date"
          value={eventDate}
          aria-describedby="eventDate-hint"
          onChange={(event) => setEventDate(event.target.value)}
        />
        <p id="eventDate-hint" className="announcement-hint">
          {t('announcementForm.eventDateHint')}
        </p>
      </div>

      {buildingsError && <p className="ticket-form-error">{t('announcementForm.buildingsError')}</p>}
      {error && <p className="ticket-form-error">{error}</p>}

      <div className="ticket-form-actions">
        <button type="submit" className="button" disabled={submitting || !buildings}>
          {submitting ? submittingLabel : submitLabel}
        </button>
        <Link to="/aushang" className="button button-secondary">
          {t('announcementForm.cancel')}
        </Link>
      </div>
    </form>
  )
}

export default AnnouncementForm
