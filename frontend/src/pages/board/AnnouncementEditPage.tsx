import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { toast } from 'sonner'
import { getAnnouncements, updateAnnouncement } from '../../api/announcements'
import type { Announcement, AnnouncementRequest } from '../../types/announcement'
import { errorMessage } from '../../utils/errorMessage'
import AnnouncementForm from './AnnouncementForm'
import '../tickets/TicketDetailPage.css'

function AnnouncementEditPage() {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const { id } = useParams<{ id: string }>()

  const [announcement, setAnnouncement] = useState<Announcement | null>(null)
  const [loadError, setLoadError] = useState<string | null>(null)
  const [saveError, setSaveError] = useState<string | null>(null)

  useEffect(() => {
    let ignore = false

    async function fetchAnnouncement() {
      setLoadError(null)
      try {
        const data = await getAnnouncements()
        if (ignore) return
        const found = data.find((item) => item.id === Number(id))
        if (found) {
          setAnnouncement(found)
        } else {
          setLoadError(t('errors.ANNOUNCEMENT_NOT_FOUND'))
        }
      } catch (err) {
        if (!ignore) setLoadError(errorMessage(err, t))
      }
    }

    void fetchAnnouncement()

    return () => {
      ignore = true
    }
  }, [id, t])

  async function handleSubmit(values: AnnouncementRequest) {
    if (!announcement) return

    setSaveError(null)
    try {
      await updateAnnouncement(announcement.id, values)
      toast.success(t('announcementForm.saved'))
      void navigate('/aushang')
    } catch (err) {
      setSaveError(errorMessage(err, t))
    }
  }

  return (
    <section className="card">
      <Link to="/aushang" className="ticket-detail-back">
        {t('announcementForm.back')}
      </Link>
      <h1>{t('announcementForm.editTitle')}</h1>

      {loadError && <p>{loadError}</p>}
      {!loadError && !announcement && <p>{t('common.loading')}</p>}
      {!loadError && announcement && (
        <AnnouncementForm
          key={announcement.id}
          initial={announcement}
          submitLabel={t('announcementForm.save')}
          submittingLabel={t('announcementForm.saving')}
          error={saveError}
          onSubmit={handleSubmit}
        />
      )}
    </section>
  )
}

export default AnnouncementEditPage
