import { useState } from 'react'
import { Link } from 'react-router'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Textarea } from '@/components/ui/textarea'
import FormField from '@/components/Common/FormField/FormField'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import OptionalMark from '@/components/Common/OptionalMark/OptionalMark'
import MechanicSelect from '@/components/WorkOrders/MechanicSelect/MechanicSelect'
import VehiclePicker from '@/components/WorkOrders/VehiclePicker/VehiclePicker'
import workOrderRepository from '@/repository/workOrderRepository'
import { onlyErrors, toFormErrors } from '@/util/forms'

/** Opens a work order for a car that came in without a booking. */
export default function NewWalkInDialog({ open, onClose, onSaved }) {
  return (
    <Dialog open={open} onOpenChange={(next) => !next && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        {open && <NewWalkInForm onCancel={onClose} onSaved={onSaved} />}
      </DialogContent>
    </Dialog>
  )
}

function NewWalkInForm({ onCancel, onSaved }) {
  const [vehicle, setVehicle] = useState(null)
  const [reason, setReason] = useState('')
  const [mechanic, setMechanic] = useState(null)
  const [fieldErrors, setFieldErrors] = useState({})
  // The job that's already there, when the car is in the shop.
  const [existingId, setExistingId] = useState(null)
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  const clearError = (field) => setFieldErrors((current) => ({ ...current, [field]: undefined }))

  const handleSubmit = async (event) => {
    event.preventDefault()
    const errors = onlyErrors({
      vehicleId: !vehicle && 'Изберете возило.',
      reason: !reason.trim() && 'Внесете причина за доаѓањето.',
    })
    setFieldErrors(errors)
    setExistingId(null)
    setError('')
    if (Object.keys(errors).length > 0) return

    setSaving(true)
    try {
      await workOrderRepository.add({ vehicleId: vehicle.id, reason, mechanicId: mechanic?.id ?? null })
      onSaved(vehicle)
    } catch (apiError) {
      const formErrors = toFormErrors(apiError)
      setFieldErrors(formErrors.fieldErrors)
      setExistingId(apiError.code === 'VEHICLE_ALREADY_IN_SHOP' ? apiError.details.workOrderId : null)
      setError(formErrors.error)
      setSaving(false)
    }
  }

  const vehicleError = fieldErrors.vehicleId && existingId && (
    <>
      {fieldErrors.vehicleId}{' '}
      <Link
        to={`/work-orders/${existingId}`}
        state={{ fromBoard: true }}
        className="rounded-sm font-medium text-primary underline underline-offset-3 outline-none hover:no-underline focus-visible:ring-3 focus-visible:ring-ring/50"
      >
        Отвори го налогот
      </Link>
    </>
  )

  return (
    <form onSubmit={handleSubmit} noValidate className="grid gap-6">
      <DialogHeader>
        <DialogTitle className="text-lg">Нов налог</DialogTitle>
        <DialogDescription>За возило што дошло без термин. Налогот почнува како „Отворен“.</DialogDescription>
      </DialogHeader>

      <div className="grid gap-5">
        <FormMessage>{error}</FormMessage>

        <FormField id="walk-in-vehicle" label="Возило" error={vehicleError || fieldErrors.vehicleId}>
          <VehiclePicker
            value={vehicle}
            onChange={(chosen) => {
              setVehicle(chosen)
              clearError('vehicleId')
            }}
          />
        </FormField>

        <FormField
          id="walk-in-reason"
          label="Причина за доаѓањето"
          error={fieldErrors.reason}
          hint="На пр. Чука напред лево при кочење. Подоцна не може да се смени."
        >
          <Textarea
            name="reason"
            value={reason}
            onChange={(event) => {
              setReason(event.target.value)
              clearError('reason')
            }}
          />
        </FormField>

        <FormField id="walk-in-mechanic" label="Механичар" labelAside={<OptionalMark />} error={fieldErrors.mechanicId}>
          {(fieldProps) => (
            <MechanicSelect
              value={mechanic}
              onChange={(chosen) => {
                setMechanic(chosen)
                clearError('mechanicId')
              }}
              {...fieldProps}
            />
          )}
        </FormField>
      </div>

      <DialogFooter>
        <Button type="button" variant="outline" onClick={onCancel}>
          Откажи
        </Button>
        <Button type="submit" disabled={saving}>
          {saving ? 'Се зачувува…' : 'Отвори налог'}
        </Button>
      </DialogFooter>
    </form>
  )
}
