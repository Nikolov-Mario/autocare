import { Navigate, Outlet } from 'react-router'
import { useAuth } from '@/auth/AuthContext'
import { landingPath } from '@/auth/roles'

/**
 * Shows its content only to a logged-in user with one of the given roles (any role when none are given).
 * Without a login it goes to the login page; with the wrong role, back to the user's own start page.
 * The server checks every request as well; this only keeps the screens tidy.
 */
export default function RequireRole({ roles, children }) {
  const { user } = useAuth()

  if (!user) {
    return <Navigate to="/login" replace />
  }
  if (roles && !roles.includes(user.role)) {
    return <Navigate to={landingPath(user)} replace />
  }
  return children ?? <Outlet />
}
