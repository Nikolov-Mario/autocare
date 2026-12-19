import { useEffect, useState } from 'react'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { Textarea } from '@/components/ui/textarea'
import DuplicateError from '@/components/Common/DuplicateError/DuplicateError'
import FormField from '@/components/Common/FormField/FormField'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import OptionalMark from '@/components/Common/OptionalMark/OptionalMark'
import CustomerPicker from '@/components/Customers/CustomerPicker/CustomerPicker'
import { FUEL_TYPE_LABELS } from '@/constants/labels'
import makeRepository from '@/repository/makeRepository'
import vehicleRepository from '@/repository/vehicleRepository'
import { onlyErrors, toFormErrors } from '@/util/forms'

// Select can't have an item with an empty value, so "no fuel type" has its own.
const NO_FUEL_TYPE = 'NONE'

// The field each duplicate error belongs to.
const DUPLICATE_FIELDS = { PLATE_ALREADY_EXISTS: 'plate', VIN_ALREADY_EXISTS: 'vin' }

/**
 * Creates a vehicle or edits one. It's open while `form` is set: {vehicle} to edit it, {owner} to add one for
 * that customer, or {} to add one and pick the owner. The owner of an existing vehicle is changed in its own
 * dialog. `onOpenExisting(id, reactivated)` is called when the plate or VIN belongs to another vehicle and the
 * user goes to it instead.
 */
export default function VehicleFormDialog({ form, onClose, onSaved, onOpenExisting }) {
  // The first field gets the focus; with the owner already filled in, that should be the plate.
  const handleOpenAutoFocus = (event) => {
    if (form?.owner) {
      event.preventDefault()
      event.currentTarget.querySelector('[name=plate]')?.focus()
    }
  }

  return (
    <Dialog open={Boolean(form)} onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto sm:max-w-xl" onOpenAutoFocus={handleOpenAutoFocus}>
        {form && (
          <VehicleForm
            vehicle={form.vehicle}
            initialOwner={form.owner}
            onCancel={onClose}
            onSaved={onSaved}
            onOpenExisting={onOpenExisting}
          />
        )}
      </DialogContent>
    </Dialog>
  )
}

function VehicleForm({ vehicle, initialOwner, onCancel, onSaved, onOpenExisting }) {
  const creating = !vehicle
  const [makes, setMakes] = useState([])
  const [owner, setOwner] = useState(initialOwner ?? null)
  const [form, setForm] = useState({
    plate: vehicle?.plate ?? '',
    makeId: vehicle ? String(vehicle.makeId) : '',
    model: vehicle?.model ?? '',
    year: vehicle ? String(vehicle.year) : '',
    vin: vehicle?.vin ?? '',
    fuelType: vehicle?.fuelType ?? NO_FUEL_TYPE,
    notes: vehicle?.notes ?? '',
  })
  const [fieldErrors, setFieldErrors] = useState({})
  // The vehicle that already has this plate or VIN: {field, vehicleId, plate, inactive}.
  const [duplicate, setDuplicate] = useState(null)
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    let current = true
    makeRepository
      .findAll()
      .then((response) => current && setMakes(response.data))
      .catch((apiError) => current && setError(apiError.message))
    return () => {
      current = false
    }
  }, [])

  const clearError = (field) => {
    setFieldErrors((current) => ({ ...current, [field]: undefined }))
    setDuplicate((current) => (current?.field === field ? null : current))
  }

  const setField = (field, value) => {
    setForm((current) => ({ ...current, [field]: value }))
    clearError(field)
  }

  const handleChange = (event) => setField(event.target.name, event.target.value)

  const handleOwnerChange = (customer) => {
    setOwner(customer)
    clearError('ownerId')
  }

  const handleSubmit = async (event) => {
    event.preventDefault()
    const year = form.year.trim()
    const errors = onlyErrors({
      plate: !form.plate.trim() && 'Внесете регистарска табличка.',
      makeId: !form.makeId && 'Изберете марка.',
      model: !form.model.trim() && 'Внесете модел.',
      // The server checks the range; here it only has to be a number it can read.
      year: !/^\d{4}$/.test(year) && (year ? 'Внесете година со четири цифри, на пр. 2015.' : 'Внесете година на производство.'),
      ownerId: creating && !owner && 'Изберете сопственик.',
    })
    setFieldErrors(errors)
    setDuplicate(null)
    setError('')
    if (Object.keys(errors).length > 0) return

    const values = {
      ...form,
      makeId: Number(form.makeId),
      year: Number(year),
      fuelType: form.fuelType === NO_FUEL_TYPE ? null : form.fuelType,
    }
    setSaving(true)
    try {
      const response = creating
        ? await vehicleRepository.add({ ...values, ownerId: owner.id })
        : await vehicleRepository.edit(vehicle.id, values)
      onSaved(response.data, creating)
    } catch (apiError) {
      const formErrors = toFormErrors(apiError)
      const duplicateField = DUPLICATE_FIELDS[apiError.code]
      setFieldErrors(formErrors.fieldErrors)
      setDuplicate(duplicateField ? { ...apiError.details, field: duplicateField } : null)
      setError(formErrors.error)
      setSaving(false)
    }
  }

  const errorOf = (field) =>
    fieldErrors[field] && duplicate?.field === field ? (
      <DuplicateError
        message={fieldErrors[field]}
        inactive={duplicate.inactive}
        name={duplicate.plate}
        openLabel="Отвори го возилото"
        description="Возилото пак ќе се прикажува во листата. Внесеното во овој формулар нема да се зачува."
        onOpen={() => onOpenExisting(duplicate.vehicleId)}
        onReactivate={async () => {
          const response = await vehicleRepository.reactivate(duplicate.vehicleId)
          onOpenExisting(duplicate.vehicleId, response.data)
        }}
      />
    ) : (
      fieldErrors[field]
    )

  return (
    <form onSubmit={handleSubmit} noValidate className="grid gap-6">
      <DialogHeader>
        <DialogTitle className="text-lg">{creating ? 'Ново возило' : 'Уреди возило'}</DialogTitle>
        <DialogDescription>
          {creating
            ? 'Сопственикот мора да биде активен клиент.'
            : `Сопственикот се менува посебно, со „Промени сопственик“.`}
        </DialogDescription>
      </DialogHeader>

      <div className="grid gap-5">
        <FormMessage>{error}</FormMessage>

        {creating && (
          <FormField id="vehicle-owner" label="Сопственик" error={fieldErrors.ownerId}>
            <CustomerPicker value={owner} onChange={handleOwnerChange} />
          </FormField>
        )}

        <FormField
          id="vehicle-plate"
          label="Регистарска табличка"
          error={errorOf('plate')}
          hint="Со латинични букви, на пр. SK 1234 AB."
        >
          <Input
            name="plate"
            autoComplete="off"
            autoCapitalize="characters"
            spellCheck={false}
            value={form.plate}
            onChange={handleChange}
          />
        </FormField>

        <div className="grid items-start gap-5 sm:grid-cols-2">
          <FormField id="vehicle-make" label="Марка" error={fieldErrors.makeId}>
            {(fieldProps) => (
              <Select value={form.makeId} onValueChange={(value) => setField('makeId', value)}>
                <SelectTrigger className="w-full" {...fieldProps}>
                  <SelectValue placeholder="Изберете марка" />
                </SelectTrigger>
                <SelectContent position="popper" className="max-h-72">
                  {makes.map((make) => (
                    <SelectItem key={make.id} value={String(make.id)}>
                      {make.name}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            )}
          </FormField>
          <FormField id="vehicle-model" label="Модел" error={fieldErrors.model}>
            <Input name="model" autoComplete="off" value={form.model} onChange={handleChange} />
          </FormField>
          <FormField id="vehicle-year" label="Година на производство" error={fieldErrors.year}>
            <Input name="year" inputMode="numeric" autoComplete="off" value={form.year} onChange={handleChange} />
          </FormField>
          <FormField id="vehicle-fuel-type" label="Гориво" labelAside={<OptionalMark />} error={fieldErrors.fuelType}>
            {(fieldProps) => (
              <Select value={form.fuelType} onValueChange={(value) => setField('fuelType', value)}>
                <SelectTrigger className="w-full" {...fieldProps}>
                  <SelectValue />
                </SelectTrigger>
                <SelectContent position="popper">
                  <SelectItem value={NO_FUEL_TYPE}>Не е внесено</SelectItem>
                  {Object.entries(FUEL_TYPE_LABELS).map(([value, label]) => (
                    <SelectItem key={value} value={value}>
                      {label}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            )}
          </FormField>
        </div>

        <FormField
          id="vehicle-vin"
          label="Број на шасија"
          labelAside={<OptionalMark />}
          error={errorOf('vin')}
          hint="17 латинични букви и цифри, без I, O и Q."
        >
          <Input
            name="vin"
            autoComplete="off"
            autoCapitalize="characters"
            spellCheck={false}
            value={form.vin}
            onChange={handleChange}
          />
        </FormField>

        <FormField id="vehicle-notes" label="Забелешки" labelAside={<OptionalMark />} error={fieldErrors.notes}>
          <Textarea name="notes" value={form.notes} onChange={handleChange} />
        </FormField>
      </div>

      <DialogFooter>
        <Button type="button" variant="outline" onClick={onCancel}>
          Откажи
        </Button>
        <Button type="submit" disabled={saving}>
          {saving ? 'Се зачувува…' : creating ? 'Додади возило' : 'Зачувај'}
        </Button>
      </DialogFooter>
    </form>
  )
}
