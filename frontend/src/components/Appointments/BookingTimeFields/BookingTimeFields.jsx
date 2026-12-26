import DatePicker from '@/components/Common/DatePicker/DatePicker'
import FormField from '@/components/Common/FormField/FormField'
import { Input } from '@/components/ui/input'
import { readTime, shopToday } from '@/util/dates'

/**
 * When a car is dropped off: a day and a 24-hour time, in one row.
 *
 * @param idPrefix keeps the ids apart when two forms are on one page
 * @param errors   `date` and `time` for each field, and `scheduledAt` for the server's message, which is about both
 * @param onChange called with the changed field, "date" or "time", and its value
 */
export default function BookingTimeFields({ idPrefix, date, time, errors, onChange }) {
  const { scheduledAt } = errors
  const errorId = `${idPrefix}-scheduled-at-error`

  // A red border on both, and the message read out for both, when it's about the two together.
  const together = (fieldProps) =>
    scheduledAt ? { ...fieldProps, 'aria-invalid': true, 'aria-describedby': errorId } : fieldProps

  // "9" becomes "09:00", so what's saved is what's on the screen.
  const handleBlur = () => {
    const read = readTime(time)
    if (read && read !== time) {
      onChange('time', read)
    }
  }

  return (
    <div className="grid gap-2">
      <div className="grid grid-cols-[minmax(0,1fr)_7rem] items-start gap-3">
        <FormField id={`${idPrefix}-date`} label="Датум" error={errors.date}>
          {(fieldProps) => (
            <DatePicker
              value={date}
              onChange={(value) => onChange('date', value)}
              min={shopToday()}
              {...together(fieldProps)}
            />
          )}
        </FormField>
        <FormField id={`${idPrefix}-time`} label="Време" error={errors.time}>
          {(fieldProps) => (
            <Input
              inputMode="numeric"
              autoComplete="off"
              placeholder="09:00"
              className="tabular-nums"
              value={time}
              onChange={(event) => onChange('time', event.target.value)}
              onBlur={handleBlur}
              {...together(fieldProps)}
            />
          )}
        </FormField>
      </div>
      {scheduledAt && (
        <p id={errorId} className="text-sm text-destructive">
          {scheduledAt}
        </p>
      )}
    </div>
  )
}
