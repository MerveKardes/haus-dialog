import { useEffect, useState, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { addComment, getComments } from '../api/comments'
import { useAuth } from '../context/useAuth'
import type { TicketComment } from '../types/comment'
import { errorMessage } from '../utils/errorMessage'
import { formatDateTime } from '../utils/format'
import './CommentThread.css'

const MAX_LENGTH = 1000

type CommentThreadProps = {
  ticketId: number
}

function CommentThread({ ticketId }: CommentThreadProps) {
  const { t, i18n } = useTranslation()
  const { user } = useAuth()
  const language = i18n.resolvedLanguage ?? 'de'

  const [comments, setComments] = useState<TicketComment[]>([])
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState(false)

  const [body, setBody] = useState('')
  const [sending, setSending] = useState(false)
  const [sendError, setSendError] = useState<string | null>(null)

  useEffect(() => {
    let ignore = false

    async function fetchComments() {
      setLoading(true)
      setLoadError(false)

      try {
        const data = await getComments(ticketId)
        if (!ignore) {
          setComments(data)
        }
      } catch {
        if (!ignore) {
          setLoadError(true)
        }
      } finally {
        if (!ignore) {
          setLoading(false)
        }
      }
    }

    void fetchComments()

    return () => {
      ignore = true
    }
  }, [ticketId])

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const text = body.trim()
    if (!text) return

    setSending(true)
    setSendError(null)

    try {
      const created = await addComment(ticketId, text)
      setComments((current) => [...current, created])
      setBody('')
    } catch (err) {
      setSendError(errorMessage(err, t))
    } finally {
      setSending(false)
    }
  }

  let content
  if (loading) {
    content = <p className="comment-state">{t('common.loading')}</p>
  } else if (loadError) {
    content = <p className="comment-state comment-error">{t('comments.loadError')}</p>
  } else if (comments.length === 0) {
    content = <p className="comment-state">{t('comments.empty')}</p>
  } else {
    content = (
      <ol className="comment-list">
        {comments.map((comment) => (
          <li
            key={comment.id}
            className={comment.authorId === user?.id ? 'comment comment-own' : 'comment'}
          >
            <div className="comment-header">
              <span className="comment-author">{comment.authorName}</span>
              <span className="comment-role">{t(`role.${comment.authorRole}`)}</span>
              <time className="comment-time" dateTime={comment.createdAt}>
                {formatDateTime(comment.createdAt, language)}
              </time>
            </div>
            <p className="comment-body">{comment.body}</p>
          </li>
        ))}
      </ol>
    )
  }

  return (
    <div className="comment-thread">
      {content}

      <form className="comment-form" onSubmit={(event) => void handleSubmit(event)}>
        <label htmlFor={`comment-${ticketId}`}>{t('comments.label')}</label>
        <textarea
          id={`comment-${ticketId}`}
          value={body}
          maxLength={MAX_LENGTH}
          placeholder={t('comments.placeholder')}
          onChange={(event) => setBody(event.target.value)}
        />
        {sendError && <p className="comment-error">{sendError}</p>}
        <button type="submit" className="button" disabled={sending || !body.trim()}>
          {sending ? t('comments.sending') : t('comments.send')}
        </button>
      </form>
    </div>
  )
}

export default CommentThread
