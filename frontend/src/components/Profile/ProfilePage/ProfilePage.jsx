import { useAuth } from '@/auth/AuthContext'
import { ROLES } from '@/auth/roles'
import { ROLE_LABELS } from '@/constants/labels'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import PasswordChangeForm from '@/components/Profile/PasswordChangeForm/PasswordChangeForm'
import SecurityQuestionsForm from '@/components/Profile/SecurityQuestionsForm/SecurityQuestionsForm'

/** My profile: every user changes their own password; the admin also changes the security questions. */
export default function ProfilePage() {
  const { user } = useAuth()
  const isAdmin = user.role === ROLES.ADMIN

  return (
    <section className="grid max-w-2xl gap-6">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight">Мој профил</h1>
        <dl className="mt-3 grid gap-x-8 gap-y-1 text-sm sm:flex">
          <div className="flex gap-2">
            <dt className="text-muted-foreground">Име:</dt>
            <dd className="font-medium">{user.name}</dd>
          </div>
          <div className="flex gap-2">
            <dt className="text-muted-foreground">Корисничко име:</dt>
            <dd className="font-medium">{user.username}</dd>
          </div>
          <div className="flex gap-2">
            <dt className="text-muted-foreground">Улога:</dt>
            <dd className="font-medium">{ROLE_LABELS[user.role]}</dd>
          </div>
        </dl>
      </div>

      <Card>
        <CardHeader>
          <CardTitle className="text-lg font-semibold">Лозинка</CardTitle>
          <CardDescription>По промената, следната најава е со новата лозинка.</CardDescription>
        </CardHeader>
        <CardContent>
          <PasswordChangeForm />
        </CardContent>
      </Card>

      {isAdmin && (
        <Card>
          <CardHeader>
            <CardTitle className="text-lg font-semibold">Безбедносни прашања</CardTitle>
            <CardDescription>
              Со одговорите на овие прашања ја обновувате лозинката ако ја заборавите. Внесете ги одговорите
              повторно и кога го менувате само едното прашање.
            </CardDescription>
          </CardHeader>
          <CardContent>
            <SecurityQuestionsForm requireCurrentPassword submitLabel="Зачувај ги прашањата" />
          </CardContent>
        </Card>
      )}
    </section>
  )
}
