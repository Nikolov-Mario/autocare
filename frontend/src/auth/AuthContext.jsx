import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { setSecurityQuestionsRequiredHandler, setUnauthorizedHandler } from '@/custom-axios/axios'
import authRepository from '@/repository/authRepository'

const AuthContext = createContext(null)

function sameUser(a, b) {
  return (
    a?.id === b?.id &&
    a?.username === b?.username &&
    a?.name === b?.name &&
    a?.role === b?.role &&
    a?.securityQuestionsRequired === b?.securityQuestionsRequired
  )
}

/**
 * Knows who is logged in. The login itself lives in the server's session cookie, which scripts
 * can't read, so the user is asked from the server on start and after each page change.
 * For the admin, `user.securityQuestionsRequired` says the setup screen must come first.
 */
export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [loading, setLoading] = useState(true)

  const keepUser = useCallback((next) => setUser((current) => (sameUser(current, next) ? current : next)), [])

  useEffect(() => {
    setUnauthorizedHandler(() => setUser(null))
    setSecurityQuestionsRequiredHandler(() =>
      setUser((current) => (current ? { ...current, securityQuestionsRequired: true } : current)),
    )
    authRepository
      .me()
      .then((response) => keepUser(response.data))
      .catch(() => setUser(null))
      .finally(() => setLoading(false))
    return () => {
      setUnauthorizedHandler(null)
      setSecurityQuestionsRequiredHandler(null)
    }
  }, [keepUser])

  const login = useCallback(
    async (username, password) => {
      const response = await authRepository.login(username, password)
      keepUser(response.data)
      return response.data
    },
    [keepUser],
  )

  const logout = useCallback(async () => {
    try {
      await authRepository.logout()
    } catch {
      // The session has already ended or the server is down: the user is logged out here either way.
    }
    setUser(null)
    // Logging out removes the CSRF cookie; this request gets a fresh one for the next login.
    authRepository.me().catch(() => {})
  }, [])

  // A 401 here is handled by the axios handler above; a network error keeps the user as they are.
  const refresh = useCallback(
    () =>
      authRepository
        .me()
        .then((response) => keepUser(response.data))
        .catch(() => {}),
    [keepUser],
  )

  const value = useMemo(() => ({ user, loading, login, logout, refresh }), [user, loading, login, logout, refresh])

  return <AuthContext value={value}>{children}</AuthContext>
}

// oxlint-disable-next-line react/only-export-components -- the hook belongs with its provider
export function useAuth() {
  return useContext(AuthContext)
}
