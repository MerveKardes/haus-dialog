import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { useNavigate } from 'react-router-dom'
import { toast } from 'sonner'
import { createTicket } from '../../api/tickets'
import type { CreateTicketRequest } from '../../types/ticket'
import TicketForm from './TicketForm'

function TicketCreatePage() {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const [error, setError] = useState<string | null>(null)

  async function handleSubmit(values: CreateTicketRequest) {
    setError(null)
    try {
      const ticket = await createTicket(values)
      toast.success(t('ticketForm.sent'))
      void navigate(`/meldungen/${ticket.id}`)
    } catch {
      setError(t('common.error'))
    }
  }

  return (
    <section className="card">
      <h1>{t('ticketForm.title')}</h1>
      <TicketForm
        submitLabel={t('ticketForm.submit')}
        submittingLabel={t('ticketForm.submitting')}
        cancelTo="/meldungen"
        error={error}
        onSubmit={handleSubmit}
      />
    </section>
  )
}

export default TicketCreatePage
