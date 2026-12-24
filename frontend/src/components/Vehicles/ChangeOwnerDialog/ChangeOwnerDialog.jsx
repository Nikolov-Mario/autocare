import { useState } from 'react'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import FormField from '@/components/Common/FormField/FormField'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import CustomerPicker from '@/components/Customers/CustomerPicker/CustomerPicker'
import vehicleRepository from '@/repository/vehicleRepository'
import { fullName } from '@/util/format'
import { toFormErrors } from '@/util/forms'

/** Moves a vehicle to another active customer. It's open while `vehicle` is set. */
export default function ChangeOwnerDialog({ vehicle, onClose, onSaved }) {
  return (
    <Dialog open={Boolean(vehicle)} onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        {vehicle && <ChangeOwnerForm vehicle={vehicle} onCancel={onClose} onSaved={onSaved} />}
      </DialogContent>
    </Dialog>
  )
}

function ChangeOwnerForm({ vehicle, onCancel, onSaved }) {
  const [owner, setOwner] = useState(null)
  const [ownerError, setOwnerError] = useState('')
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  const handleChange = (customer) => {
    setOwner(customer)
    setOwnerError('')
  }

  const handleSubmit = async (event) => {
    event.preventDefault()
    setError('')
    if (!owner) {
      setOwnerError('Изберете сопственик.')
      return
    }
    setSaving(true)
    try {
      const response = await vehicleRepository.changeOwner(vehicle.id, owner.id)
      onSaved(response.data)
    } catch (apiError) {
      const formErrors = toFormErrors(apiError)
      setOwnerError(formErrors.fieldErrors.ownerId ?? '')
      setError(formErrors.error)
      setSaving(false)
    }
  }

  return (
    <form onSubmit={handleSubmit} noValidate className="grid gap-6">
      <DialogHeader>
        <DialogTitle className="text-lg">Промени сопственик</DialogTitle>
        <DialogDescription>
          {vehicle.plate} сега се води на {fullName(vehicle.owner)}. Новиот сопственик мора да биде активен клиент.
          Додека возилото е во сервисот или има закажан термин, сопственикот не може да се смени.
        </DialogDescription>
      </DialogHeader>

      <div className="grid gap-5">
        <FormMessage>{error}</FormMessage>
        <FormField id="new-owner" label="Нов сопственик" error={ownerError}>
          <CustomerPicker value={owner} onChange={handleChange} />
        </FormField>
      </div>

      <DialogFooter>
        <Button type="button" variant="outline" onClick={onCancel}>
          Откажи
        </Button>
        <Button type="submit" disabled={saving}>
          {saving ? 'Се зачувува…' : 'Промени сопственик'}
        </Button>
      </DialogFooter>
    </form>
  )
}
