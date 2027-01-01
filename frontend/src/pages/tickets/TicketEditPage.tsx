import { useEffect, useState } from 'react'
import { isAxiosError } from 'axios'
import { useTranslation } from 'react-i18next'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { toast } from 'sonner'
import { getTicket, updateTicket } from '../../api/tickets'
import type { CreateTicketRequest, Ticket } from '../../types/ticket'
import { errorMessage } from '../../utils/errorMessage'
import TicketForm from './TicketForm'
import './TicketDetailPage.css'

function TicketEditPage() {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const { id } = useParams<{ id: string }>()

  const [ticket, setTicket] = useState<Ticket | null>(null)
  const [loadError, setLoadError] = useState<string | null>(null)
  const [saveError, setSaveError] = useState<string | null>(null)

  useEffect(() => {
    let ignore = false

    async function fetchTicket() {
      setLoadError(null)

      if (!id || Number.isNaN(Number(id))) {
        setLoadError(t('ticketDetail.notFound'))
        return
      }

      try {
        const data = await getTicket(Number(id))
        if (!ignore) setTicket(data)
      } catch (err) {
        if (!ignore) {
          setLoadError(
            isAxiosError(err) && err.response?.status === 404
              ? t('ticketDetail.notFound')
              : errorMessage(err, t),
          )
        }
      }
    }

    void fetchTicket()

    return () => {
      ignore = true
    }
  }, [id, t])

  async function handleSubmit(values: CreateTicketRequest) {
    if (!ticket) return

    setSaveError(null)
    try {
      await updateTicket(ticket.id, values)
      toast.success(t('ticketEdit.saved'))
      void navigate(`/meldungen/${ticket.id}`)
    } catch (err) {
      setSaveError(errorMessage(err, t))
    }
  }

  const backLink = (
    <Link to={`/meldungen/${id}`} className="ticket-detail-back">
      {t('ticketEdit.back')}
    </Link>
  )

  if (loadError || !ticket) {
    return (
      <section className="card">
        {backLink}
        <p>{loadError ?? t('common.loading')}</p>
      </section>
    )
  }

  if (ticket.status !== 'OPEN') {
    return (
      <section className="card">
        {backLink}
        <h1>{t('ticketEdit.title')}</h1>
        <p>{t('errors.TICKET_NOT_EDITABLE')}</p>
      </section>
    )
  }

  return (
    <section className="card">
      {backLink}
      <h1>{t('ticketEdit.title')}</h1>
      <TicketForm
        initial={{
          title: ticket.title,
          description: ticket.description,
          category: ticket.category,
          location: ticket.location,
        }}
        submitLabel={t('ticketEdit.submit')}
        submittingLabel={t('ticketEdit.submitting')}
        cancelTo={`/meldungen/${ticket.id}`}
        error={saveError}
        onSubmit={handleSubmit}
      />
    </section>
  )
}

export default TicketEditPage
