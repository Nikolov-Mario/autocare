import { useState } from 'react'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { Textarea } from '@/components/ui/textarea'
import DuplicateError from '@/components/Common/DuplicateError/DuplicateError'
import FormField from '@/components/Common/FormField/FormField'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import OptionalMark from '@/components/Common/OptionalMark/OptionalMark'
import customerRepository from '@/repository/customerRepository'
import { formatPhone } from '@/util/format'
import { onlyErrors, toFormErrors } from '@/util/forms'

/**
 * Creates a customer or edits one. It's open while `form` is set: {customer}, where `customer` is empty for a
 * new one. `onOpenExisting(id, reactivated)` is called when the phone belongs to another customer and the user
 * goes to them instead.
 */
export default function CustomerFormDialog({ form, onClose, onSaved, onOpenExisting }) {
  return (
    <Dialog open={Boolean(form)} onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto sm:max-w-xl">
        {form && (
          <CustomerForm customer={form.customer} onCancel={onClose} onSaved={onSaved} onOpenExisting={onOpenExisting} />
        )}
      </DialogContent>
    </Dialog>
  )
}

function CustomerForm({ customer, onCancel, onSaved, onOpenExisting }) {
  const creating = !customer
  const [form, setForm] = useState({
    firstName: customer?.firstName ?? '',
    lastName: customer?.lastName ?? '',
    phone: formatPhone(customer?.phone),
    email: customer?.email ?? '',
    address: customer?.address ?? '',
    notes: customer?.notes ?? '',
  })
  const [fieldErrors, setFieldErrors] = useState({})
  // The customer who already has this phone: {customerId, inactive, name}.
  const [duplicate, setDuplicate] = useState(null)
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  const handleChange = (event) => {
    const { name, value } = event.target
    setForm((current) => ({ ...current, [name]: value }))
    setFieldErrors((current) => ({ ...current, [name]: undefined }))
    if (name === 'phone') {
      setDuplicate(null)
    }
  }

  const handleSubmit = async (event) => {
    event.preventDefault()
    const errors = onlyErrors({
      firstName: !form.firstName.trim() && 'Внесете име.',
      lastName: !form.lastName.trim() && 'Внесете презиме.',
      phone: !form.phone.trim() && 'Внесете телефонски број.',
    })
    setFieldErrors(errors)
    setDuplicate(null)
    setError('')
    if (Object.keys(errors).length > 0) return

    setSaving(true)
    try {
      const response = creating ? await customerRepository.add(form) : await customerRepository.edit(customer.id, form)
      onSaved(response.data, creating)
    } catch (apiError) {
      const formErrors = toFormErrors(apiError)
      setFieldErrors(formErrors.fieldErrors)
      setDuplicate(apiError.code === 'PHONE_ALREADY_EXISTS' ? apiError.details : null)
      setError(formErrors.error)
      setSaving(false)
    }
  }

  const phoneError =
    fieldErrors.phone && duplicate ? (
      <DuplicateError
        message={fieldErrors.phone}
        inactive={duplicate.inactive}
        name={duplicate.name}
        openLabel="Отвори го клиентот"
        description="Клиентот пак ќе се прикажува во листата. Внесеното во овој формулар нема да се зачува."
        onOpen={() => onOpenExisting(duplicate.customerId)}
        onReactivate={async () => {
          const response = await customerRepository.reactivate(duplicate.customerId)
          onOpenExisting(duplicate.customerId, response.data)
        }}
      />
    ) : (
      fieldErrors.phone
    )

  return (
    <form onSubmit={handleSubmit} noValidate className="grid gap-6">
      <DialogHeader>
        <DialogTitle className="text-lg">{creating ? 'Нов клиент' : 'Уреди клиент'}</DialogTitle>
        <DialogDescription>Возилата на фирма се водат на лицето за контакт.</DialogDescription>
      </DialogHeader>

      <div className="grid gap-5">
        <FormMessage>{error}</FormMessage>

        <div className="grid items-start gap-5 sm:grid-cols-2">
          <FormField id="customer-first-name" label="Име" error={fieldErrors.firstName}>
            <Input name="firstName" autoComplete="off" value={form.firstName} onChange={handleChange} autoFocus />
          </FormField>
          <FormField id="customer-last-name" label="Презиме" error={fieldErrors.lastName}>
            <Input name="lastName" autoComplete="off" value={form.lastName} onChange={handleChange} />
          </FormField>
        </div>

        <FormField
          id="customer-phone"
          label="Телефон"
          error={phoneError}
          hint="На пр. 070 123 456. Странски број почнува со +."
        >
          <Input name="phone" type="tel" autoComplete="off" value={form.phone} onChange={handleChange} />
        </FormField>

        <FormField id="customer-email" label="Е-пошта" labelAside={<OptionalMark />} error={fieldErrors.email}>
          <Input
            name="email"
            type="email"
            autoComplete="off"
            autoCapitalize="none"
            spellCheck={false}
            value={form.email}
            onChange={handleChange}
          />
        </FormField>

        <FormField id="customer-address" label="Адреса" labelAside={<OptionalMark />} error={fieldErrors.address}>
          <Input name="address" autoComplete="off" value={form.address} onChange={handleChange} />
        </FormField>

        <FormField id="customer-notes" label="Забелешки" labelAside={<OptionalMark />} error={fieldErrors.notes}>
          <Textarea name="notes" value={form.notes} onChange={handleChange} />
        </FormField>
      </div>

      <DialogFooter>
        <Button type="button" variant="outline" onClick={onCancel}>
          Откажи
        </Button>
        <Button type="submit" disabled={saving}>
          {saving ? 'Се зачувува…' : creating ? 'Додади клиент' : 'Зачувај'}
        </Button>
      </DialogFooter>
    </form>
  )
}
