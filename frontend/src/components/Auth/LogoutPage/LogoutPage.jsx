import { useEffect } from 'react'
import { useAuth } from '@/auth/AuthContext'

/**
 * Logs out as soon as it opens; the login page follows. Logging out has an address of its own, so that a page with
 * unsaved changes can ask first, as for any other page.
 */
export default function LogoutPage() {
  const { logout } = useAuth()

  useEffect(() => {
    logout()
  }, [logout])

  return <div className="grid min-h-svh place-items-center text-sm text-muted-foreground">Се одјавувате…</div>
}
