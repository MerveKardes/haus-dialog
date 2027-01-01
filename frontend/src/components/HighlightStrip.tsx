import type { ReactNode } from 'react'
import { ChevronRight } from 'lucide-react'
import { Link } from 'react-router-dom'
import './HighlightStrip.css'

type HighlightStripProps = {
  children: ReactNode
}

export function HighlightStrip({ children }: HighlightStripProps) {
  return <div className="highlight-strip">{children}</div>
}

type HighlightItemProps = {
  to?: string
  icon: ReactNode
  title: string
  text: string
}

export function HighlightItem({ to, icon, title, text }: HighlightItemProps) {
  const content = (
    <>
      <span className="highlight-icon">{icon}</span>
      <span className="highlight-text">
        <span className="highlight-title">{title}</span>
        <span className="highlight-sub">{text}</span>
      </span>
      {to && <ChevronRight size={20} aria-hidden="true" />}
    </>
  )

  return to ? (
    <Link to={to} className="highlight-item">
      {content}
    </Link>
  ) : (
    <div className="highlight-item">{content}</div>
  )
}
