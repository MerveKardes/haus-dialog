import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { useNavigate } from 'react-router-dom'
import { toast } from 'sonner'
import { createAnnouncement } from '../../api/announcements'
import type { AnnouncementRequest } from '../../types/announcement'
import { errorMessage } from '../../utils/errorMessage'
import AnnouncementForm from './AnnouncementForm'

function AnnouncementCreatePage() {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const [error, setError] = useState<string | null>(null)

  async function handleSubmit(values: AnnouncementRequest) {
    setError(null)
    try {
      await createAnnouncement(values)
      toast.success(t('announcementForm.created'))
      void navigate('/aushang')
    } catch (err) {
      setError(errorMessage(err, t))
    }
  }

  return (
    <section className="card">
      <h1>{t('announcementForm.createTitle')}</h1>
      <AnnouncementForm
        submitLabel={t('announcementForm.create')}
        submittingLabel={t('announcementForm.creating')}
        error={error}
        onSubmit={handleSubmit}
      />
    </section>
  )
}

export default AnnouncementCreatePage
