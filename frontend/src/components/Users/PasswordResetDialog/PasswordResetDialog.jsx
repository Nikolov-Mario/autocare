import { useState } from 'react'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import FormField from '@/components/Common/FormField/FormField'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import userRepository from '@/repository/userRepository'
import { onlyErrors, PASSWORD_HINT, PASSWORDS_DIFFER, toFormErrors } from '@/util/forms'

/** The admin sets a new password for a mechanic who has forgotten theirs. */
export default function PasswordResetDialog({ user, onOpenChange, onSaved }) {
  return (
    <Dialog open={Boolean(user)} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-lg">
        {user && <PasswordResetForm user={user} onCancel={() => onOpenChange(false)} onSaved={onSaved} />}
      </DialogContent>
    </Dialog>
  )
}

function PasswordResetForm({ user, onCancel, onSaved }) {
  const [form, setForm] = useState({ newPassword: '', repeatPassword: '' })
  const [fieldErrors, setFieldErrors] = useState({})
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  const handleChange = (event) => {
    const { name, value } = event.target
    setForm((current) => ({ ...current, [name]: value }))
    setFieldErrors((current) => ({ ...current, [name]: undefined }))
  }

  const handleSubmit = async (event) => {
    event.preventDefault()
    const errors = onlyErrors({
      newPassword: !form.newPassword && 'Внесете лозинка.',
      repeatPassword: form.newPassword && form.repeatPassword !== form.newPassword && PASSWORDS_DIFFER,
    })
    setFieldErrors(errors)
    setError('')
    if (Object.keys(errors).length > 0) return

    setSaving(true)
    try {
      await userRepository.resetPassword(user.id, form.newPassword)
      onSaved(user)
    } catch (apiError) {
      const formErrors = toFormErrors(apiError)
      setFieldErrors(formErrors.fieldErrors)
      setError(formErrors.error)
      setSaving(false)
    }
  }

  return (
    <form onSubmit={handleSubmit} noValidate className="grid gap-6">
      <DialogHeader>
        <DialogTitle className="text-lg">Нова лозинка</DialogTitle>
        <DialogDescription>
          За {user.name} ({user.username}). Старата лозинка престанува да важи веднаш.
        </DialogDescription>
      </DialogHeader>

      <div className="grid gap-5">
        <FormMessage>{error}</FormMessage>
        <FormField id="reset-new-password" label="Нова лозинка" error={fieldErrors.newPassword} hint={PASSWORD_HINT}>
          <Input
            name="newPassword"
            type="password"
            autoComplete="new-password"
            value={form.newPassword}
            onChange={handleChange}
            autoFocus
          />
        </FormField>
        <FormField id="reset-repeat-password" label="Повторете ја лозинката" error={fieldErrors.repeatPassword}>
          <Input
            name="repeatPassword"
            type="password"
            autoComplete="new-password"
            value={form.repeatPassword}
            onChange={handleChange}
          />
        </FormField>
      </div>

      <DialogFooter>
        <Button type="button" variant="outline" onClick={onCancel}>
          Откажи
        </Button>
        <Button type="submit" disabled={saving}>
          {saving ? 'Се зачувува…' : 'Постави лозинка'}
        </Button>
      </DialogFooter>
    </form>
  )
}
