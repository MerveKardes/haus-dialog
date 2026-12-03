import { Link } from 'react-router-dom'

function NotFoundPage() {
  return (
    <section className="card">
      <h1>Seite nicht gefunden</h1>
      <p>
        <Link to="/">Zur Übersicht</Link>
      </p>
    </section>
  )
}

export default NotFoundPage
