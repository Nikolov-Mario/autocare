import { useState } from 'react'
import { Link } from 'react-router'
import { ArrowLeft } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import FormField from '@/components/Common/FormField/FormField'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import Brand from '@/components/Layout/Brand/Brand'
import authRepository from '@/repository/authRepository'
import { onlyErrors, PASSWORD_HINT, PASSWORDS_DIFFER, toFormErrors } from '@/util/forms'

const EMPTY_ANSWERS = { answer1: '', answer2: '', newPassword: '', repeatPassword: '' }

/**
 * "Forgot password?": the admin answers the two security questions and sets a new password.
 * For any other username the server answers that the admin sets new passwords, and the page shows that
 * answer with a way back to the login, the same for every such username, so it never shows which exist.
 */
export default function PasswordRecoveryPage() {
  const [step, setStep] = useState('username')
  const [username, setUsername] = useState('')
  const [questions, setQuestions] = useState(null)
  const [form, setForm] = useState(EMPTY_ANSWERS)
  const [fieldErrors, setFieldErrors] = useState({})
  const [message, setMessage] = useState({ kind: 'error', text: '' })
  const [submitting, setSubmitting] = useState(false)

  const showError = (apiError) => {
    const formErrors = toFormErrors(apiError)
    setFieldErrors(formErrors.fieldErrors)
    setMessage({ kind: 'error', text: formErrors.error })
  }

  const handleUsernameSubmit = async (event) => {
    event.preventDefault()
    setMessage({ kind: 'error', text: '' })
    if (!username.trim()) {
      setFieldErrors({ username: 'Внесете корисничко име.' })
      return
    }
    setFieldErrors({})
    setSubmitting(true)
    try {
      const response = await authRepository.recoveryQuestions(username.trim())
      setQuestions(response.data)
      setForm(EMPTY_ANSWERS)
      setStep('answers')
    } catch (apiError) {
      if (apiError.code === 'RECOVERY_ASK_ADMIN') {
        // Being told to ask the admin is an answer, not a mistake: there is nothing more to fill in here.
        setStep('askAdmin')
        setMessage({ kind: 'info', text: apiError.message })
      } else {
        showError(apiError)
      }
    } finally {
      setSubmitting(false)
    }
  }

  const handleChange = (event) => {
    const { name, value } = event.target
    setForm((current) => ({ ...current, [name]: value }))
    setFieldErrors((current) => ({ ...current, [name]: undefined }))
  }

  const handleAnswersSubmit = async (event) => {
    event.preventDefault()
    const errors = onlyErrors({
      answer1: !form.answer1.trim() && 'Внесете одговор.',
      answer2: !form.answer2.trim() && 'Внесете одговор.',
      newPassword: !form.newPassword && 'Внесете лозинка.',
      repeatPassword: form.newPassword && form.repeatPassword !== form.newPassword && PASSWORDS_DIFFER,
    })
    setFieldErrors(errors)
    setMessage({ kind: 'error', text: '' })
    if (Object.keys(errors).length > 0) return

    setSubmitting(true)
    try {
      await authRepository.recoveryReset({ username: username.trim(), ...form })
      setStep('done')
    } catch (apiError) {
      if (apiError.code === 'RECOVERY_LOCKED') {
        // Nothing more can be tried until the lock ends.
        setStep('username')
      }
      showError(apiError)
    } finally {
      setSubmitting(false)
    }
  }

  const startOver = () => {
    setStep('username')
    setFieldErrors({})
    setMessage({ kind: 'error', text: '' })
  }

  return (
    <main className="grid min-h-svh place-items-center px-4 py-10">
      <div className="w-full max-w-md">
        <Brand className="mb-6 justify-center" />
        <Card>
          <CardHeader>
            <CardTitle className="text-xl font-semibold">Заборавена лозинка</CardTitle>
            <CardDescription>
              {step === 'username' &&
                'Администраторот ја обновува лозинката со одговорите на своите безбедносни прашања. На механичарот нова лозинка му поставува администраторот.'}
              {step === 'askAdmin' && `Нова лозинка за „${username.trim()}“ не може да се постави тука.`}
              {step === 'answers' && `Одговорете на безбедносните прашања за „${username.trim()}“ и внесете нова лозинка.`}
              {step === 'done' && 'Лозинката е променета. Најавете се со новата лозинка.'}
            </CardDescription>
          </CardHeader>
          <CardContent className="grid gap-5">
            <FormMessage kind={message.kind}>{message.text}</FormMessage>

            {step === 'username' && (
              <form onSubmit={handleUsernameSubmit} noValidate className="grid gap-5">
                <FormField id="recovery-username" label="Корисничко име" error={fieldErrors.username}>
                  <Input
                    name="username"
                    autoComplete="username"
                    autoCapitalize="none"
                    spellCheck={false}
                    autoFocus
                    value={username}
                    onChange={(event) => {
                      setUsername(event.target.value)
                      setFieldErrors({})
                    }}
                  />
                </FormField>
                <Button type="submit" size="lg" className="w-full" disabled={submitting}>
                  {submitting ? 'Се проверува…' : 'Продолжи'}
                </Button>
              </form>
            )}

            {step === 'answers' && questions && (
              <form onSubmit={handleAnswersSubmit} noValidate className="grid gap-5">
                <FormField id="recovery-answer1" label={questions.question1} error={fieldErrors.answer1}>
                  <Input name="answer1" autoComplete="off" maxLength={100} autoFocus value={form.answer1} onChange={handleChange} />
                </FormField>
                <FormField id="recovery-answer2" label={questions.question2} error={fieldErrors.answer2}>
                  <Input name="answer2" autoComplete="off" maxLength={100} value={form.answer2} onChange={handleChange} />
                </FormField>
                <FormField id="recovery-new-password" label="Нова лозинка" error={fieldErrors.newPassword} hint={PASSWORD_HINT}>
                  <Input
                    name="newPassword"
                    type="password"
                    autoComplete="new-password"
                    value={form.newPassword}
                    onChange={handleChange}
                  />
                </FormField>
                <FormField id="recovery-repeat-password" label="Повторете ја новата лозинка" error={fieldErrors.repeatPassword}>
                  <Input
                    name="repeatPassword"
                    type="password"
                    autoComplete="new-password"
                    value={form.repeatPassword}
                    onChange={handleChange}
                  />
                </FormField>
                {/* On a phone the main button comes first. */}
                <div className="flex flex-col-reverse gap-3 sm:grid sm:grid-cols-2">
                  <Button type="button" variant="outline" onClick={startOver}>
                    Друго корисничко име
                  </Button>
                  <Button type="submit" disabled={submitting}>
                    {submitting ? 'Се зачувува…' : 'Постави нова лозинка'}
                  </Button>
                </div>
              </form>
            )}

            {step === 'askAdmin' && (
              // On a phone the main button comes first.
              <div className="flex flex-col-reverse gap-3 sm:grid sm:grid-cols-2">
                <Button type="button" variant="outline" onClick={startOver}>
                  Друго корисничко име
                </Button>
                <Button asChild>
                  <Link to="/login" replace>
                    Назад кон најава
                  </Link>
                </Button>
              </div>
            )}

            {step === 'done' && (
              <Button asChild size="lg" className="w-full">
                <Link to="/login" replace>
                  Кон најавата
                </Link>
              </Button>
            )}

            {(step === 'username' || step === 'answers') && (
              <Link
                to="/login"
                className="inline-flex items-center gap-1.5 justify-self-center text-sm text-muted-foreground underline-offset-4 hover:text-foreground hover:underline"
              >
                <ArrowLeft aria-hidden="true" className="size-4" />
                Назад кон најава
              </Link>
            )}
          </CardContent>
        </Card>
      </div>
    </main>
  )
}
