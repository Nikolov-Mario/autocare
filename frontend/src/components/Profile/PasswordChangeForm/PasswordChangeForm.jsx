import { useState } from 'react'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import FormField from '@/components/Common/FormField/FormField'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import profileRepository from '@/repository/profileRepository'
import { onlyErrors, PASSWORD_HINT, PASSWORDS_DIFFER, toFormErrors } from '@/util/forms'

const EMPTY_FORM = { currentPassword: '', newPassword: '', repeatPassword: '' }

/** Any user changes their own password, after entering the current one. */
export default function PasswordChangeForm() {
  const [form, setForm] = useState(EMPTY_FORM)
  const [fieldErrors, setFieldErrors] = useState({})
  const [error, setError] = useState('')
  const [saved, setSaved] = useState(false)
  const [saving, setSaving] = useState(false)

  const handleChange = (event) => {
    const { name, value } = event.target
    setForm((current) => ({ ...current, [name]: value }))
    setFieldErrors((current) => ({ ...current, [name]: undefined }))
    setSaved(false)
  }

  const handleSubmit = async (event) => {
    event.preventDefault()
    const errors = onlyErrors({
      currentPassword: !form.currentPassword && 'Внесете ја тековната лозинка.',
      newPassword: !form.newPassword && 'Внесете лозинка.',
      repeatPassword: form.newPassword && form.repeatPassword !== form.newPassword && PASSWORDS_DIFFER,
    })
    setFieldErrors(errors)
    setError('')
    setSaved(false)
    if (Object.keys(errors).length > 0) return

    setSaving(true)
    try {
      await profileRepository.changePassword(form)
      setForm(EMPTY_FORM)
      setSaved(true)
    } catch (apiError) {
      const formErrors = toFormErrors(apiError)
      setFieldErrors(formErrors.fieldErrors)
      setError(formErrors.error)
    } finally {
      setSaving(false)
    }
  }

  return (
    <form onSubmit={handleSubmit} noValidate className="grid gap-5">
      <FormMessage>{error}</FormMessage>
      <FormMessage kind="success">{saved && 'Лозинката е променета.'}</FormMessage>

      <FormField id="current-password" label="Тековна лозинка" error={fieldErrors.currentPassword}>
        <Input
          name="currentPassword"
          type="password"
          autoComplete="current-password"
          value={form.currentPassword}
          onChange={handleChange}
        />
      </FormField>
      <FormField id="new-password" label="Нова лозинка" error={fieldErrors.newPassword} hint={PASSWORD_HINT}>
        <Input name="newPassword" type="password" autoComplete="new-password" value={form.newPassword} onChange={handleChange} />
      </FormField>
      <FormField id="repeat-password" label="Повторете ја новата лозинка" error={fieldErrors.repeatPassword}>
        <Input
          name="repeatPassword"
          type="password"
          autoComplete="new-password"
          value={form.repeatPassword}
          onChange={handleChange}
        />
      </FormField>

      <div>
        <Button type="submit" disabled={saving}>
          {saving ? 'Се зачувува…' : 'Промени ја лозинката'}
        </Button>
      </div>
    </form>
  )
}
