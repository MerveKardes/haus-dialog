import { useEffect, useState } from 'react'
import { CalendarDays, Megaphone, Pencil, Plus, Trash2 } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Link, useSearchParams } from 'react-router-dom'
import { toast } from 'sonner'
import { deleteAnnouncement, getAnnouncements } from '../../api/announcements'
import { HighlightItem, HighlightStrip } from '../../components/HighlightStrip'
import { useAuth } from '../../context/useAuth'
import { ANNOUNCEMENT_CATEGORIES, type Announcement } from '../../types/announcement'
import { errorMessage } from '../../utils/errorMessage'
import { formatDate, formatEventDate, formatEventMonth } from '../../utils/format'
import './BoardPage.css'

const UPCOMING_LIMIT = 2

function BoardPage() {
  const { t, i18n } = useTranslation()
  const language = i18n.resolvedLanguage ?? 'de'
  const { role } = useAuth()
  const isManager = role === 'MANAGER'

  const [searchParams, setSearchParams] = useSearchParams()
  const category = ANNOUNCEMENT_CATEGORIES.find((item) => item === searchParams.get('category'))

  const [announcements, setAnnouncements] = useState<Announcement[]>([])
  const [upcoming, setUpcoming] = useState<Announcement[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(false)

  useEffect(() => {
    let ignore = false

    async function fetchAnnouncements() {
      try {
        setLoading(true)
        setError(false)
        const data = await getAnnouncements({ category })
        if (!ignore) setAnnouncements(data)
      } catch {
        if (!ignore) setError(true)
      } finally {
        if (!ignore) setLoading(false)
      }
    }

    void fetchAnnouncements()

    return () => {
      ignore = true
    }
  }, [category])

  useEffect(() => {
    let ignore = false

    getAnnouncements({ upcoming: true })
      .then((data) => {
        if (!ignore) setUpcoming(data)
      })
      .catch(() => {
        if (!ignore) setUpcoming([])
      })

    return () => {
      ignore = true
    }
  }, [])

  function handleDeleted(id: number) {
    setAnnouncements((items) => items.filter((item) => item.id !== id))
    setUpcoming((items) => items.filter((item) => item.id !== id))
  }

  return (
    <div className="board-page">
      <div className="board-header">
        <h1>{isManager ? t('nav.announcements') : t('nav.board')}</h1>
        {isManager && (
          <Link to="/aushang/neu" className="button">
            <Plus size={18} aria-hidden="true" />
            {t('board.new')}
          </Link>
        )}
      </div>

      {upcoming.length > 0 && (
        <section className="board-upcoming" aria-labelledby="board-upcoming-title">
          <h2 id="board-upcoming-title">{t('board.upcoming')}</h2>
          <HighlightStrip>
            {upcoming.slice(0, UPCOMING_LIMIT).map((item) => (
              <HighlightItem
                key={item.id}
                icon={<CalendarDays size={22} aria-hidden="true" />}
                title={item.title}
                text={[
                  item.eventDate && formatEventDate(item.eventDate, language),
                  item.buildingName ?? t('board.wholeComplex'),
                ]
                  .filter(Boolean)
                  .join(' · ')}
              />
            ))}
          </HighlightStrip>
        </section>
      )}

      <section className="card">
        <div className="board-filter" role="group" aria-label={t('board.categoryFilter')}>
          <button
            type="button"
            aria-pressed={!category}
            onClick={() => setSearchParams({}, { replace: true })}
          >
            {t('board.all')}
          </button>
          {ANNOUNCEMENT_CATEGORIES.map((item) => (
            <button
              key={item}
              type="button"
              aria-pressed={category === item}
              onClick={() => setSearchParams({ category: item }, { replace: true })}
            >
              {t(`announcementCategory.${item}`)}
            </button>
          ))}
        </div>

        {loading && <p>{t('common.loading')}</p>}
        {!loading && error && <p>{t('common.error')}</p>}
        {!loading && !error && announcements.length === 0 && <p>{t('board.empty')}</p>}

        {!loading &&
          !error &&
          announcements.map((announcement) => (
            <AnnouncementItem
              key={announcement.id}
              announcement={announcement}
              isManager={isManager}
              onDeleted={handleDeleted}
            />
          ))}
      </section>
    </div>
  )
}

type AnnouncementItemProps = {
  announcement: Announcement
  isManager: boolean
  onDeleted: (id: number) => void
}

function AnnouncementItem({ announcement, isManager, onDeleted }: AnnouncementItemProps) {
  const { t, i18n } = useTranslation()
  const language = i18n.resolvedLanguage ?? 'de'
  const { id, title, body, category, eventDate, buildingName, createdAt } = announcement

  return (
    <article className="board-item">
      <span className="board-date" aria-hidden="true">
        {eventDate ? (
          <>
            <span className="board-date-day">{eventDate.slice(8, 10)}</span>
            <span className="board-date-month">{formatEventMonth(eventDate, language)}</span>
          </>
        ) : (
          <Megaphone size={22} />
        )}
      </span>

      <div className="board-item-body">
        <p className="board-item-tags">
          <span className="category-chip">{t(`announcementCategory.${category}`)}</span>
          <span>{buildingName ?? t('board.wholeComplex')}</span>
        </p>
        <h2>{title}</h2>
        {eventDate && <p className="board-item-date">{formatEventDate(eventDate, language)}</p>}
        <p className="board-item-text">{body}</p>
        <p className="board-item-meta">{t('board.postedOn', { date: formatDate(createdAt, language) })}</p>
        {isManager && <ManagerActions id={id} title={title} onDeleted={onDeleted} />}
      </div>
    </article>
  )
}

type ManagerActionsProps = {
  id: number
  title: string
  onDeleted: (id: number) => void
}

function ManagerActions({ id, title, onDeleted }: ManagerActionsProps) {
  const { t } = useTranslation()
  const [confirming, setConfirming] = useState(false)
  const [deleting, setDeleting] = useState(false)

  async function handleDelete() {
    setDeleting(true)
    try {
      await deleteAnnouncement(id)
      toast.success(t('board.deleted'))
      onDeleted(id)
    } catch (err) {
      toast.error(errorMessage(err, t))
      setDeleting(false)
    }
  }

  if (confirming) {
    return (
      <div className="board-actions">
        <p role="alert">{t('board.deleteConfirm')}</p>
        <button
          type="button"
          className="button button-secondary"
          autoFocus
          disabled={deleting}
          onClick={() => setConfirming(false)}
        >
          {t('board.cancel')}
        </button>
        <button
          type="button"
          className="button button-danger"
          disabled={deleting}
          onClick={() => {
            void handleDelete()
          }}
        >
          {deleting ? t('board.deleting') : t('board.delete')}
        </button>
      </div>
    )
  }

  return (
    <div className="board-actions">
      <Link
        to={`/aushang/${id}/bearbeiten`}
        className="button button-secondary"
        aria-label={t('board.editLabel', { title })}
      >
        <Pencil size={16} aria-hidden="true" />
        {t('board.edit')}
      </Link>
      <button
        type="button"
        className="button button-secondary"
        aria-label={t('board.deleteLabel', { title })}
        onClick={() => setConfirming(true)}
      >
        <Trash2 size={16} aria-hidden="true" />
        {t('board.delete')}
      </button>
    </div>
  )
}

export default BoardPage
