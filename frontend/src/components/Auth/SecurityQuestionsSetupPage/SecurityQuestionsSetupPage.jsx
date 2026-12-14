import { useNavigate } from 'react-router'
import { LogOut } from 'lucide-react'
import { useAuth } from '@/auth/AuthContext'
import { landingPath } from '@/auth/roles'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import Brand from '@/components/Layout/Brand/Brand'
import SecurityQuestionsForm from '@/components/Profile/SecurityQuestionsForm/SecurityQuestionsForm'

/**
 * Shown instead of every page while the admin has no security questions: at the first login,
 * and again after the command-line reset. The rest of the app opens once they are saved.
 */
export default function SecurityQuestionsSetupPage() {
  const { user, refresh, logout } = useAuth()
  const navigate = useNavigate()

  // Reloads the user, whose questions are now set, so the app opens on the start page.
  const handleSaved = () => {
    navigate(landingPath(user), { replace: true })
    return refresh()
  }

  const handleLogout = async () => {
    await logout()
    navigate('/login', { replace: true })
  }

  return (
    <main className="grid min-h-svh place-items-center px-4 py-10">
      <div className="w-full max-w-lg">
        <div className="mb-6 flex items-center justify-between gap-3">
          <Brand />
          <Button variant="ghost" size="sm" onClick={handleLogout}>
            <LogOut aria-hidden="true" />
            Одјава
          </Button>
        </div>
        <Card>
          <CardHeader>
            <CardTitle className="text-xl font-semibold">Безбедносни прашања</CardTitle>
            <CardDescription>
              Пред да продолжите, изберете две различни прашања и внесете ги одговорите. Ако ја заборавите
              лозинката, ќе ја обновите со нив на страницата за најава. Подоцна може да ги промените во Мој профил.
            </CardDescription>
          </CardHeader>
          <CardContent>
            <SecurityQuestionsForm submitLabel="Зачувај и продолжи" onSaved={handleSaved} />
          </CardContent>
        </Card>
      </div>
    </main>
  )
}
