import { useState } from 'react'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import FormField from '@/components/Common/FormField/FormField'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import makeRepository from '@/repository/makeRepository'
import { toFormErrors } from '@/util/forms'

/** Adds a make, or renames one. It's open while `form` is set: {make}, where `make` is empty for a new one. */
export default function MakeFormDialog({ form, onClose, onSaved }) {
  return (
    <Dialog open={Boolean(form)} onOpenChange={(open) => !open && onClose()}>
      <DialogContent>{form && <MakeForm make={form.make} onCancel={onClose} onSaved={onSaved} />}</DialogContent>
    </Dialog>
  )
}

function MakeForm({ make, onCancel, onSaved }) {
  const creating = !make
  const [name, setName] = useState(make?.name ?? '')
  const [nameError, setNameError] = useState('')
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  const handleChange = (event) => {
    setName(event.target.value)
    setNameError('')
  }

  const handleSubmit = async (event) => {
    event.preventDefault()
    setError('')
    if (!name.trim()) {
      setNameError('Внесете име на марката.')
      return
    }
    setSaving(true)
    try {
      const response = creating ? await makeRepository.add({ name }) : await makeRepository.edit(make.id, { name })
      onSaved(response.data, make)
    } catch (apiError) {
      const formErrors = toFormErrors(apiError)
      setNameError(formErrors.fieldErrors.name ?? '')
      setError(formErrors.error)
      setSaving(false)
    }
  }

  return (
    <form onSubmit={handleSubmit} noValidate className="grid gap-6">
      <DialogHeader>
        <DialogTitle className="text-lg">{creating ? 'Нова марка' : 'Преименувај марка'}</DialogTitle>
        <DialogDescription>
          {creating
            ? 'Марката потоа може да се избере кај секое возило.'
            : 'Новото име се прикажува кај сите возила од оваа марка.'}
        </DialogDescription>
      </DialogHeader>

      <div className="grid gap-5">
        <FormMessage>{error}</FormMessage>
        <FormField id="make-name" label="Име" error={nameError}>
          <Input name="name" autoComplete="off" value={name} onChange={handleChange} autoFocus />
        </FormField>
      </div>

      <DialogFooter>
        <Button type="button" variant="outline" onClick={onCancel}>
          Откажи
        </Button>
        <Button type="submit" disabled={saving}>
          {saving ? 'Се зачувува…' : creating ? 'Додади марка' : 'Зачувај'}
        </Button>
      </DialogFooter>
    </form>
  )
}
