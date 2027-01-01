import { BrowserRouter, Route, Routes } from 'react-router-dom'
import AppLayout from './components/AppLayout'
import ProtectedRoute from './components/ProtectedRoute'
import AuthProvider from './context/AuthProvider'
import AnnouncementCreatePage from './pages/board/AnnouncementCreatePage'
import AnnouncementEditPage from './pages/board/AnnouncementEditPage'
import BoardPage from './pages/board/BoardPage'
import ComingSoonPage from './pages/ComingSoonPage'
import CraftsmenPage from './pages/craftsmen/CraftsmenPage'
import DashboardPage from './pages/DashboardPage'
import JobDetailPage from './pages/jobs/JobDetailPage'
import JobListPage from './pages/jobs/JobListPage'
import LoginPage from './pages/LoginPage'
import NotFoundPage from './pages/NotFoundPage'
import TicketListPage from './pages/tickets/TicketListPage'
import TicketCreatePage from './pages/tickets/TicketCreatePage'
import TicketEditPage from './pages/tickets/TicketEditPage'
import TicketDetailPage from './pages/tickets/TicketDetailPage'

function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="login" element={<LoginPage />} />
          <Route element={<ProtectedRoute />}>
            <Route element={<AppLayout />}>
              <Route index element={<DashboardPage />} />

              <Route element={<ProtectedRoute roles={['TENANT', 'MANAGER']} />}>
                <Route path="meldungen" element={<TicketListPage />} />
                <Route path="meldungen/:id" element={<TicketDetailPage />} />
                <Route path="aushang" element={<BoardPage />} />
                <Route path="hinweise" element={<ComingSoonPage title="nav.neighborhood" />} />
              </Route>

              <Route element={<ProtectedRoute roles={['TENANT']} />}>
                <Route path="meldungen/neu" element={<TicketCreatePage />} />
                <Route path="meldungen/:id/bearbeiten" element={<TicketEditPage />} />
                <Route path="mietkonto" element={<ComingSoonPage title="nav.rentAccount" />} />
              </Route>

              <Route element={<ProtectedRoute roles={['MANAGER']} />}>
                <Route path="aushang/neu" element={<AnnouncementCreatePage />} />
                <Route path="aushang/:id/bearbeiten" element={<AnnouncementEditPage />} />
                <Route path="verwaltung/handwerker" element={<CraftsmenPage />} />
                <Route path="verwaltung/zahlungen" element={<ComingSoonPage title="nav.payments" />} />
                <Route path="verwaltung/haeuser" element={<ComingSoonPage title="nav.buildings" />} />
              </Route>

              <Route element={<ProtectedRoute roles={['CRAFTSMAN']} />}>
                <Route path="auftraege" element={<JobListPage />} />
                <Route path="auftraege/erledigt" element={<JobListPage key="done" done />} />
                <Route path="auftraege/:id" element={<JobDetailPage />} />
              </Route>

              <Route path="*" element={<NotFoundPage />} />
            </Route>
          </Route>
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  )
}

export default App
