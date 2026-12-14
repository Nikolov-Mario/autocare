import { useEffect, useState } from 'react'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import FormField from '@/components/Common/FormField/FormField'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import profileRepository from '@/repository/profileRepository'
import { onlyErrors, toFormErrors } from '@/util/forms'

const SAME_QUESTION = 'Изберете две различни прашања.'

const EMPTY_FORM = { currentPassword: '', question1Id: '', answer1: '', question2Id: '', answer2: '' }

/**
 * The admin picks two questions from the preset list and answers them, for recovering a forgotten password.
 * In My profile the current password is asked for first (`requireCurrentPassword`); on the forced setup
 * right after login it isn't. The saved answers are never shown, so they are always entered again.
 */
export default function SecurityQuestionsForm({ requireCurrentPassword, submitLabel, onSaved }) {
  const [questions, setQuestions] = useState([])
  const [form, setForm] = useState(EMPTY_FORM)
  const [fieldErrors, setFieldErrors] = useState({})
  const [error, setError] = useState('')
  const [saved, setSaved] = useState(false)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    profileRepository
      .getSecurityQuestions()
      .then((response) => {
        const { questions: list, question1Id, question2Id } = response.data
        setQuestions(list)
        setForm((current) => ({
          ...current,
          question1Id: question1Id ? String(question1Id) : '',
          question2Id: question2Id ? String(question2Id) : '',
        }))
      })
      .catch((apiError) => setError(apiError.message))
      .finally(() => setLoading(false))
  }, [])

  const setValue = (name, value) => {
    setForm((current) => ({ ...current, [name]: value }))
    setFieldErrors((current) => ({ ...current, [name]: undefined }))
    setSaved(false)
  }

  const handleChange = (event) => setValue(event.target.name, event.target.value)

  const handleSubmit = async (event) => {
    event.preventDefault()
    const errors = onlyErrors({
      currentPassword: requireCurrentPassword && !form.currentPassword && 'Внесете ја тековната лозинка.',
      question1Id: !form.question1Id && 'Изберете прашање.',
      answer1: !form.answer1.trim() && 'Внесете одговор.',
      question2Id: !form.question2Id
        ? 'Изберете прашање.'
        : form.question2Id === form.question1Id && SAME_QUESTION,
      answer2: !form.answer2.trim() && 'Внесете одговор.',
    })
    setFieldErrors(errors)
    setError('')
    setSaved(false)
    if (Object.keys(errors).length > 0) return

    setSaving(true)
    try {
      await profileRepository.saveSecurityQuestions({
        currentPassword: requireCurrentPassword ? form.currentPassword : null,
        question1Id: Number(form.question1Id),
        answer1: form.answer1,
        question2Id: Number(form.question2Id),
        answer2: form.answer2,
      })
      setForm((current) => ({ ...current, currentPassword: '', answer1: '', answer2: '' }))
      setSaved(true)
      setSaving(false)
      onSaved?.()
    } catch (apiError) {
      const formErrors = toFormErrors(apiError)
      setFieldErrors(formErrors.fieldErrors)
      setError(formErrors.error)
      setSaving(false)
    }
  }

  if (loading) {
    return <p className="text-sm text-muted-foreground">Се вчитува…</p>
  }

  return (
    <form onSubmit={handleSubmit} noValidate className="grid gap-5">
      <FormMessage>{error}</FormMessage>
      <FormMessage kind="success">{saved && requireCurrentPassword && 'Прашањата се зачувани.'}</FormMessage>

      {requireCurrentPassword && (
        <FormField id="questions-current-password" label="Тековна лозинка" error={fieldErrors.currentPassword}>
          <Input
            name="currentPassword"
            type="password"
            autoComplete="current-password"
            value={form.currentPassword}
            onChange={handleChange}
          />
        </FormField>
      )}

      <p className="text-sm text-muted-foreground">
        Изберете одговори што ќе ги паметите. Големите и малите букви и вишокот празни места не се важни.
      </p>

      {[1, 2].map((number) => (
        <fieldset key={number} className="grid min-w-0 grid-cols-1 gap-4 rounded-lg border p-4">
          <legend className="px-1 text-sm font-medium">Прашање {number}</legend>
          <FormField id={`question${number}`} label="Прашање" error={fieldErrors[`question${number}Id`]}>
            {(fieldProps) => (
              <Select value={form[`question${number}Id`]} onValueChange={(value) => setValue(`question${number}Id`, value)}>
                <SelectTrigger
                  {...fieldProps}
                  className="w-full min-w-0 text-left whitespace-normal data-[size=default]:h-auto data-[size=default]:min-h-9"
                >
                  <SelectValue placeholder="Изберете прашање" />
                </SelectTrigger>
                <SelectContent position="popper" className="w-(--radix-select-trigger-width)">
                  {questions.map((question) => (
                    <SelectItem key={question.id} value={String(question.id)}>
                      {question.text}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            )}
          </FormField>
          <FormField id={`answer${number}`} label="Одговор" error={fieldErrors[`answer${number}`]}>
            <Input
              name={`answer${number}`}
              autoComplete="off"
              maxLength={100}
              value={form[`answer${number}`]}
              onChange={handleChange}
            />
          </FormField>
        </fieldset>
      ))}

      <div>
        <Button type="submit" disabled={saving}>
          {saving ? 'Се зачувува…' : submitLabel}
        </Button>
      </div>
    </form>
  )
}
