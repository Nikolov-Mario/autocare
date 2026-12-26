import { useState } from 'react'
import { CalendarDays, X } from 'lucide-react'
import { mk } from 'react-day-picker/locale/mk'
import { Button } from '@/components/ui/button'
import { Calendar } from '@/components/ui/calendar'
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover'
import { cn } from '@/lib/utils'
import { fromDate, shopToday, toDate } from '@/util/dates'
import { formatDate } from '@/util/format'

/**
 * Picks a day. `value` is like "2026-12-28", or empty. The browser's own date field isn't used, because it follows the
 * browser's language.
 *
 * @param min         the first day that can be picked, if there is one
 * @param max         the last one
 * @param clearable   whether a chosen day can be taken away again
 * @param placeholder what an empty field says
 * The other props come from FormField.
 */
export default function DatePicker({
  value,
  onChange,
  min,
  max,
  clearable,
  placeholder = 'Изберете датум',
  className,
  ...fieldProps
}) {
  const [open, setOpen] = useState(false)
  const today = shopToday()
  // An empty field opens on today's month, or on the nearest one that has days to pick.
  const nearest = max && max < today ? max : min && min > today ? min : today

  const choose = (day) => {
    onChange(day)
    setOpen(false)
  }

  return (
    <Popover open={open} onOpenChange={setOpen}>
      <PopoverTrigger asChild>
        <Button
          type="button"
          variant="outline"
          className={cn(
            'w-full justify-between bg-transparent font-normal tabular-nums',
            !value && 'text-muted-foreground',
            className,
          )}
          {...fieldProps}
        >
          {value ? formatDate(value) : placeholder}
          <CalendarDays aria-hidden="true" className="text-muted-foreground" />
        </Button>
      </PopoverTrigger>
      <PopoverContent align="start" className="w-auto p-0">
        <Calendar
          mode="single"
          required
          autoFocus
          locale={mk}
          today={toDate(today)}
          defaultMonth={toDate(value || nearest)}
          selected={value ? toDate(value) : undefined}
          onSelect={(date) => choose(fromDate(date))}
          disabled={[...(min ? [{ before: toDate(min) }] : []), ...(max ? [{ after: toDate(max) }] : [])]}
        />
        {clearable && value && (
          <div className="border-t p-2">
            <Button type="button" variant="ghost" size="sm" className="w-full" onClick={() => choose('')}>
              <X aria-hidden="true" />
              Без датум
            </Button>
          </div>
        )}
      </PopoverContent>
    </Popover>
  )
}
