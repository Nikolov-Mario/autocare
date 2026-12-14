import { useState } from 'react'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import FormField from '@/components/Common/FormField/FormField'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import userRepository from '@/repository/userRepository'
import { onlyErrors, PASSWORD_HINT, PASSWORDS_DIFFER, toFormErrors, USERNAME_HINT } from '@/util/forms'

const EMPTY_FORM = { name: '', username: '', password: '', repeatPassword: '' }

/**
 * Creates a mechanic (`user` is empty) or edits a user's name and username, the admin's own included.
 * There is no role field: every new account is a mechanic.
 */
export default function UserFormDialog({ open, user, onOpenChange, onSaved }) {
  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-lg">
        {/* Remounted on every opening, so the form starts from the user's current values. */}
        {open && <UserForm user={user} onCancel={() => onOpenChange(false)} onSaved={onSaved} />}
      </DialogContent>
    </Dialog>
  )
}

function UserForm({ user, onCancel, onSaved }) {
  const creating = !user
  const [form, setForm] = useState(creating ? EMPTY_FORM : { ...EMPTY_FORM, name: user.name, username: user.username })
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
      name: !form.name.trim() && 'Внесете име и презиме.',
      username: !form.username.trim() && 'Внесете корисничко име.',
      password: creating && !form.password && 'Внесете лозинка.',
      repeatPassword: creating && form.password && form.repeatPassword !== form.password && PASSWORDS_DIFFER,
    })
    setFieldErrors(errors)
    setError('')
    if (Object.keys(errors).length > 0) return

    setSaving(true)
    try {
      const values = { name: form.name.trim(), username: form.username.trim(), password: form.password }
      const response = creating ? await userRepository.add(values) : await userRepository.edit(user.id, values)
      onSaved(response.data, creating)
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
        <DialogTitle className="text-lg">{creating ? 'Нов механичар' : 'Уреди корисник'}</DialogTitle>
        <DialogDescription>
          {creating
            ? 'Новата сметка е секогаш за механичар. Кажете му го корисничкото име и лозинката.'
            : 'Промената на корисничкото име важи од следната најава.'}
        </DialogDescription>
      </DialogHeader>

      <div className="grid gap-5">
        <FormMessage>{error}</FormMessage>

        <FormField id="user-name" label="Име и презиме" error={fieldErrors.name}>
          <Input name="name" autoComplete="off" value={form.name} onChange={handleChange} autoFocus />
        </FormField>

        <FormField id="user-username" label="Корисничко име" error={fieldErrors.username} hint={USERNAME_HINT}>
          <Input
            name="username"
            autoComplete="off"
            autoCapitalize="none"
            spellCheck={false}
            value={form.username}
            onChange={handleChange}
          />
        </FormField>

        {creating && (
          <>
            <FormField id="user-password" label="Лозинка" error={fieldErrors.password} hint={PASSWORD_HINT}>
              <Input name="password" type="password" autoComplete="new-password" value={form.password} onChange={handleChange} />
            </FormField>
            <FormField id="user-repeat-password" label="Повторете ја лозинката" error={fieldErrors.repeatPassword}>
              <Input
                name="repeatPassword"
                type="password"
                autoComplete="new-password"
                value={form.repeatPassword}
                onChange={handleChange}
              />
            </FormField>
          </>
        )}
      </div>

      <DialogFooter>
        <Button type="button" variant="outline" onClick={onCancel}>
          Откажи
        </Button>
        <Button type="submit" disabled={saving}>
          {saving ? 'Се зачувува…' : creating ? 'Создај механичар' : 'Зачувај'}
        </Button>
      </DialogFooter>
    </form>
  )
}
