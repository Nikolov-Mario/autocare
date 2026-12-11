import { Navigate, Route, Routes } from 'react-router'
import { useAuth } from '@/auth/AuthContext'
import RequireRole from '@/auth/RequireRole'
import { landingPath } from '@/auth/roles'
import LoginPage from '@/components/Auth/LoginPage/LoginPage'
import PlaceholderPage from '@/components/Common/PlaceholderPage/PlaceholderPage'
import AppLayout from '@/components/Layout/AppLayout/AppLayout'
import { PAGES } from '@/components/Layout/menu'

export default function App() {
  const { user, loading } = useAuth()

  if (loading) {
    return <div className="grid min-h-svh place-items-center text-sm text-muted-foreground">Се вчитува…</div>
  }

  return (
    <Routes>
      <Route path="/login" element={user ? <Navigate to={landingPath(user)} replace /> : <LoginPage />} />

      <Route
        element={
          <RequireRole>
            <AppLayout />
          </RequireRole>
        }
      >
        {Object.values(PAGES).map((page) => (
          <Route
            key={page.path}
            path={page.path}
            element={
              <RequireRole roles={page.roles}>
                <PlaceholderPage title={page.label} phase={page.phase} />
              </RequireRole>
            }
          />
        ))}
      </Route>

      <Route path="*" element={<Navigate to={user ? landingPath(user) : '/login'} replace />} />
    </Routes>
  )
}
