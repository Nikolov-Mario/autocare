import BookingTimeFields from '@/components/Appointments/BookingTimeFields/BookingTimeFields'
import FormField from '@/components/Common/FormField/FormField'
import { Button } from '@/components/ui/button'
import { Textarea } from '@/components/ui/textarea'

/** When a booked car comes and why, on the booking's page. Its mechanic is changed next to it, not here. */
export default function BookingForm({ form, errors, changed, busy, onChange, onSubmit }) {
  return (
    <form onSubmit={onSubmit} noValidate className="grid gap-6">
      <div className="max-w-md">
        <BookingTimeFields
          idPrefix="work-order"
          date={form.date}
          time={form.time}
          errors={errors}
          onChange={(field, value) => onChange(field, value, 'scheduledAt')}
        />
      </div>

      <FormField
        id="work-order-reason"
        label="Причина за доаѓањето"
        error={errors.reason}
        hint="Може да се смени додека возилото не пристигне."
      >
        <Textarea value={form.reason} onChange={(event) => onChange('reason', event.target.value)} />
      </FormField>

      <div className="flex flex-wrap items-center gap-3">
        <Button type="submit" disabled={busy || !changed}>
          {busy ? 'Се зачувува…' : 'Зачувај'}
        </Button>
        {changed && <p className="text-sm text-muted-foreground">Имате незачувани промени.</p>}
      </div>
    </form>
  )
}
