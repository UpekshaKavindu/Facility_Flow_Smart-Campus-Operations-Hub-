import { BrowserRouter, Routes, Route, Navigate, useLocation } from 'react-router-dom';
import { Toaster } from 'react-hot-toast';
import { AuthProvider } from './context/AuthContext';
import { NotificationProvider } from './context/NotificationContext';
import ProtectedRoute from './components/common/ProtectedRoute';
import Navbar from './components/common/Navbar';
import ErrorBoundary from './components/common/ErrorBoundary';

import Login from './pages/Login';
import Register from './pages/Register';
import Dashboard from './pages/Dashboard';
import MyBookings from './pages/MyBookings';
import MyTickets from './pages/MyTickets';
import TicketDetail from './pages/TicketDetail';
import NewTicket from './pages/NewTicket';
import Resources from './pages/Resources';
import AdminResources from './pages/AdminResources';
import AdminBookings from './pages/AdminBookings';
import AdminTickets from './pages/AdminTickets';
import Notifications from './pages/Notifications';
import AiAssistant from './pages/AiAssistant';

const AppShell = ({ children }) => {
  const location = useLocation();
  const isAuthPage = ['/login', '/register'].includes(location.pathname);

  if (isAuthPage) {
    return <main className="min-h-screen">{children}</main>;
  }

  return (
    <div className="flex min-h-screen" style={{ background: 'var(--color-bg)' }}>
      <Navbar />
      <main className="min-w-0 flex-1 pb-20 md:pb-0">{children}</main>
    </div>
  );
};

function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <NotificationProvider>
          <Toaster
            position="top-right"
            toastOptions={{
              style: {
                background: 'var(--color-surface)',
                color: 'var(--color-ink)',
                border: '1px solid var(--color-border)',
                borderRadius: 'var(--radius-md)',
                boxShadow: 'var(--shadow-md)',
                fontSize: '0.875rem',
              },
            }}
          />
          <AppShell>
            <ErrorBoundary>
              <Routes>
                <Route path="/login" element={<Login />} />
                <Route path="/register" element={<Register />} />
                <Route path="/" element={<Navigate to="/dashboard" />} />

                <Route path="/dashboard" element={<ProtectedRoute><Dashboard /></ProtectedRoute>} />
                <Route path="/my-bookings" element={<ProtectedRoute><MyBookings /></ProtectedRoute>} />
                <Route path="/my-bookings/new" element={<ProtectedRoute><MyBookings createMode={true} /></ProtectedRoute>} />
                <Route path="/my-tickets" element={<ProtectedRoute><MyTickets /></ProtectedRoute>} />
                <Route path="/tickets/new" element={<ProtectedRoute><NewTicket /></ProtectedRoute>} />
                <Route path="/tickets/:id" element={<ProtectedRoute><TicketDetail /></ProtectedRoute>} />
                <Route path="/resources" element={<ProtectedRoute><Resources /></ProtectedRoute>} />
                <Route path="/notifications" element={<ProtectedRoute><Notifications /></ProtectedRoute>} />

                {/* Admin only */}
                <Route path="/admin/resources" element={<ProtectedRoute roles={['ROLE_ADMIN']}><AdminResources /></ProtectedRoute>} />
                <Route path="/admin/resources/new" element={<ProtectedRoute roles={['ROLE_ADMIN']}><AdminResources createMode={true} /></ProtectedRoute>} />
                <Route path="/admin/bookings" element={<ProtectedRoute roles={['ROLE_ADMIN']}><AdminBookings /></ProtectedRoute>} />

                {/* Admin + Technician */}
                <Route path="/admin/tickets" element={<ProtectedRoute roles={['ROLE_ADMIN', 'ROLE_TECHNICIAN']}><AdminTickets /></ProtectedRoute>} />
                <Route path="/ai" element={<ProtectedRoute><AiAssistant /></ProtectedRoute>} />
              </Routes>
            </ErrorBoundary>
          </AppShell>
        </NotificationProvider>
      </AuthProvider>
    </BrowserRouter>
  );
}

export default App;