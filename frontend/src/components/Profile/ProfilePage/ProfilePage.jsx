import { useAuth } from '@/auth/AuthContext'
import { ROLES } from '@/auth/roles'
import { ROLE_LABELS } from '@/constants/labels'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import PasswordChangeForm from '@/components/Profile/PasswordChangeForm/PasswordChangeForm'
import SecurityQuestionsForm from '@/components/Profile/SecurityQuestionsForm/SecurityQuestionsForm'

/**
 * My profile: every user changes their own password; the admin also changes the security questions. The cards are in two
 * columns when the page itself is wide enough, which also depends on whether the menu is collapsed.
 */
export default function ProfilePage() {
  const { user } = useAuth()

  return (
    <section className="@container mx-auto grid max-w-page gap-6">
      <h1 className="text-2xl font-semibold tracking-tight">Мој профил</h1>

      <div className="grid grid-cols-[minmax(0,1fr)] items-start gap-6 @3xl:grid-cols-2">
        {user.role === ROLES.ADMIN ? (
          <>
            <div className="grid grid-cols-[minmax(0,1fr)] gap-6">
              <DetailsCard user={user} />
              <PasswordCard />
            </div>
            <SecurityQuestionsCard />
          </>
        ) : (
          <>
            <DetailsCard user={user} />
            <PasswordCard />
          </>
        )}
      </div>
    </section>
  )
}

function DetailsCard({ user }) {
  return (
    <Card>
      <CardHeader>
        <CardTitle className="text-lg font-semibold">Мои податоци</CardTitle>
      </CardHeader>
      <CardContent>
        <dl className="grid gap-x-8 gap-y-1 text-sm sm:flex sm:flex-wrap">
          <Detail label="Име">{user.name}</Detail>
          <Detail label="Корисничко име">{user.username}</Detail>
          <Detail label="Улога">{ROLE_LABELS[user.role]}</Detail>
        </dl>
      </CardContent>
    </Card>
  )
}

function Detail({ label, children }) {
  return (
    <div className="flex gap-2">
      <dt className="shrink-0 text-muted-foreground">{label}:</dt>
      <dd className="min-w-0 font-medium wrap-anywhere">{children}</dd>
    </div>
  )
}

function PasswordCard() {
  return (
    <Card>
      <CardHeader>
        <CardTitle className="text-lg font-semibold">Лозинка</CardTitle>
        <CardDescription>По промената, следната најава е со новата лозинка.</CardDescription>
      </CardHeader>
      <CardContent>
        <PasswordChangeForm />
      </CardContent>
    </Card>
  )
}

function SecurityQuestionsCard() {
  return (
    <Card>
      <CardHeader>
        <CardTitle className="text-lg font-semibold">Безбедносни прашања</CardTitle>
        <CardDescription>
          Со одговорите на овие прашања ја обновувате лозинката ако ја заборавите. Внесете ги одговорите повторно и кога
          го менувате само едното прашање.
        </CardDescription>
      </CardHeader>
      <CardContent>
        <SecurityQuestionsForm requireCurrentPassword submitLabel="Зачувај ги прашањата" />
      </CardContent>
    </Card>
  )
}
