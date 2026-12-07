import { BrowserRouter, Route, Routes } from 'react-router-dom'
import AppLayout from './components/AppLayout'
import DashboardPage from './pages/DashboardPage'
import NotFoundPage from './pages/NotFoundPage'
import TicketListPage from './pages/tickets/TicketListPage'
import TicketCreatePage from './pages/tickets/TicketCreatePage'
import TicketDetailPage from './pages/tickets/TicketDetailPage'

function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route element={<AppLayout />}>
          <Route index element={<DashboardPage />} />
          <Route path="meldungen" element={<TicketListPage />} />
          <Route path="meldungen/neu" element={<TicketCreatePage />} />
          <Route path="meldungen/:id" element={<TicketDetailPage />} />
          <Route path="*" element={<NotFoundPage />} />
        </Route>
      </Routes>
    </BrowserRouter>
  )
}

export default App
