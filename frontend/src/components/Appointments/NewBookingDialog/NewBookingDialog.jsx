import { useState } from 'react'
import { Link } from 'react-router'
import BookingTimeFields from '@/components/Appointments/BookingTimeFields/BookingTimeFields'
import FormField from '@/components/Common/FormField/FormField'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import OptionalMark from '@/components/Common/OptionalMark/OptionalMark'
import { PAGES } from '@/components/Layout/menu'
import MechanicSelect from '@/components/WorkOrders/MechanicSelect/MechanicSelect'
import VehiclePicker from '@/components/WorkOrders/VehiclePicker/VehiclePicker'
import { readForm } from '@/components/WorkOrders/WorkOrderPage/bookingForm'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Textarea } from '@/components/ui/textarea'
import workOrderRepository from '@/repository/workOrderRepository'
import { onlyErrors, toFormErrors } from '@/util/forms'

/** Books a car. It's open while `spot` is set: the {date, time} to start with, which can be empty. */
export default function NewBookingDialog({ spot, onClose, onSaved }) {
  return (
    <Dialog open={Boolean(spot)} onOpenChange={(next) => !next && onClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        {spot && <NewBookingForm spot={spot} onCancel={onClose} onSaved={onSaved} />}
      </DialogContent>
    </Dialog>
  )
}

function NewBookingForm({ spot, onCancel, onSaved }) {
  const [vehicle, setVehicle] = useState(null)
  const [form, setForm] = useState({ date: spot.date, time: spot.time, reason: '' })
  const [mechanic, setMechanic] = useState(null)
  const [fieldErrors, setFieldErrors] = useState({})
  // The car's other booking, when it's already booked for that time.
  const [existingId, setExistingId] = useState(null)
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  const clearErrors = (...fields) =>
    setFieldErrors((current) => ({ ...current, ...Object.fromEntries(fields.map((field) => [field, undefined])) }))

  const setField = (field, value) => {
    setForm((current) => ({ ...current, [field]: value }))
    // The server's message about the time is about the day and the time together.
    clearErrors(field, ...(field === 'reason' ? [] : ['scheduledAt']))
  }

  const handleSubmit = async (event) => {
    event.preventDefault()
    const { values, errors: formErrors } = readForm(form)
    const errors = onlyErrors({ vehicleId: !vehicle && 'Изберете возило.', ...formErrors })
    setFieldErrors(errors)
    setExistingId(null)
    setError('')
    if (Object.keys(errors).length > 0) return

    setSaving(true)
    try {
      await workOrderRepository.addBooking({ vehicleId: vehicle.id, ...values, mechanicId: mechanic?.id ?? null })
      onSaved({ vehicle, scheduledAt: values.scheduledAt })
    } catch (apiError) {
      const refused = toFormErrors(apiError)
      setFieldErrors(refused.fieldErrors)
      setExistingId(apiError.code === 'VEHICLE_ALREADY_BOOKED' ? apiError.details.workOrderId : null)
      setError(refused.error)
      setSaving(false)
    }
  }

  const timeError = fieldErrors.scheduledAt && existingId && (
    <>
      {fieldErrors.scheduledAt}{' '}
      <Link
        to={`/work-orders/${existingId}`}
        state={{ from: PAGES.appointments.path }}
        className="rounded-sm font-medium text-primary underline underline-offset-3 outline-none hover:no-underline focus-visible:ring-3 focus-visible:ring-ring/50"
      >
        Отвори го терминот
      </Link>
    </>
  )

  return (
    <form onSubmit={handleSubmit} noValidate className="grid gap-6">
      <DialogHeader>
        <DialogTitle className="text-lg">Нов термин</DialogTitle>
        <DialogDescription>Кога ќе се донесе возилото и зошто.</DialogDescription>
      </DialogHeader>

      <div className="grid gap-5">
        <FormMessage>{error}</FormMessage>

        <FormField id="booking-vehicle" label="Возило" error={fieldErrors.vehicleId}>
          <VehiclePicker
            value={vehicle}
            onChange={(chosen) => {
              setVehicle(chosen)
              clearErrors('vehicleId', 'scheduledAt')
            }}
          />
        </FormField>

        <BookingTimeFields
          idPrefix="booking"
          date={form.date}
          time={form.time}
          errors={{ ...fieldErrors, scheduledAt: timeError || fieldErrors.scheduledAt }}
          onChange={setField}
        />

        <FormField
          id="booking-reason"
          label="Причина за доаѓањето"
          error={fieldErrors.reason}
          hint="На пр. Чука напред лево при кочење. Може да се смени додека возилото не пристигне."
        >
          <Textarea name="reason" value={form.reason} onChange={(event) => setField('reason', event.target.value)} />
        </FormField>

        <FormField id="booking-mechanic" label="Механичар" labelAside={<OptionalMark />} error={fieldErrors.mechanicId}>
          {(fieldProps) => (
            <MechanicSelect
              value={mechanic}
              onChange={(chosen) => {
                setMechanic(chosen)
                clearErrors('mechanicId')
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
          {saving ? 'Се зачувува…' : 'Закажи'}
        </Button>
      </DialogFooter>
    </form>
  )
}
