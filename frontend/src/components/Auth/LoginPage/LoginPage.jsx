import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { CircleAlert } from 'lucide-react'
import { useAuth } from '@/auth/AuthContext'
import { landingPath } from '@/auth/roles'
import { Alert, AlertDescription } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import Brand from '@/components/Layout/Brand/Brand'

const EMPTY_FORM = { username: '', password: '' }

export default function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const [form, setForm] = useState(EMPTY_FORM)
  const [fieldErrors, setFieldErrors] = useState({})
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  const handleChange = (event) => {
    const { name, value } = event.target
    setForm((current) => ({ ...current, [name]: value }))
    setFieldErrors((current) => ({ ...current, [name]: undefined }))
  }

  const handleSubmit = async (event) => {
    event.preventDefault()
    const errors = {}
    if (!form.username.trim()) errors.username = 'Внесете корисничко име.'
    if (!form.password) errors.password = 'Внесете лозинка.'
    setFieldErrors(errors)
    setError('')
    if (Object.keys(errors).length > 0) return

    setSubmitting(true)
    try {
      const user = await login(form.username, form.password)
      navigate(landingPath(user), { replace: true })
    } catch (apiError) {
      const serverFieldErrors = apiError.fieldErrors ?? {}
      setFieldErrors(serverFieldErrors)
      setError(Object.keys(serverFieldErrors).length > 0 ? '' : apiError.message)
      setForm((current) => ({ ...current, password: '' }))
      setSubmitting(false)
    }
  }

  return (
    <main className="grid min-h-svh place-items-center px-4 py-10">
      <div className="w-full max-w-sm">
        <Brand className="mb-6 justify-center" />
        <Card>
          <CardHeader>
            <CardTitle className="text-xl font-semibold">Најава</CardTitle>
            <CardDescription>Најавете се со корисничкото име и лозинката што ви ги дал администраторот.</CardDescription>
          </CardHeader>
          <CardContent>
            <form onSubmit={handleSubmit} noValidate className="grid gap-5">
              {error && (
                <Alert variant="destructive">
                  <CircleAlert aria-hidden="true" />
                  <AlertDescription>{error}</AlertDescription>
                </Alert>
              )}

              <div className="grid gap-2">
                <Label htmlFor="username">Корисничко име</Label>
                <Input
                  id="username"
                  name="username"
                  autoComplete="username"
                  autoCapitalize="none"
                  spellCheck={false}
                  autoFocus
                  value={form.username}
                  onChange={handleChange}
                  aria-invalid={Boolean(fieldErrors.username)}
                  aria-describedby={fieldErrors.username ? 'username-error' : undefined}
                />
                {fieldErrors.username && (
                  <p id="username-error" className="text-sm text-destructive">
                    {fieldErrors.username}
                  </p>
                )}
              </div>

              <div className="grid gap-2">
                <div className="flex items-baseline justify-between gap-3">
                  <Label htmlFor="password">Лозинка</Label>
                  <Link
                    to="/forgot-password"
                    className="text-sm text-muted-foreground underline-offset-4 hover:text-foreground hover:underline"
                  >
                    Заборавена лозинка?
                  </Link>
                </div>
                <Input
                  id="password"
                  name="password"
                  type="password"
                  autoComplete="current-password"
                  value={form.password}
                  onChange={handleChange}
                  aria-invalid={Boolean(fieldErrors.password)}
                  aria-describedby={fieldErrors.password ? 'password-error' : undefined}
                />
                {fieldErrors.password && (
                  <p id="password-error" className="text-sm text-destructive">
                    {fieldErrors.password}
                  </p>
                )}
              </div>

              <Button type="submit" size="lg" className="w-full" disabled={submitting}>
                {submitting ? 'Се најавува…' : 'Најави се'}
              </Button>
            </form>
          </CardContent>
        </Card>
      </div>
    </main>
  )
}
