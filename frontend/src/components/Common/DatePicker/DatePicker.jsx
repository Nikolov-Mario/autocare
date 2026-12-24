import { useState } from 'react'
import { CalendarDays } from 'lucide-react'
import { mk } from 'react-day-picker/locale/mk'
import { Button } from '@/components/ui/button'
import { Calendar } from '@/components/ui/calendar'
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover'
import { cn } from '@/lib/utils'
import { fromDate, shopToday, toDate } from '@/util/dates'
import { formatDate } from '@/util/format'

/**
 * Picks a day. `value` is like "2026-12-28", or empty; days that have passed can't be picked. The browser's own date
 * field isn't used, because it follows the browser's language. The other props come from FormField.
 */
export default function DatePicker({ value, onChange, className, ...fieldProps }) {
  const [open, setOpen] = useState(false)
  const today = toDate(shopToday())

  const handleSelect = (date) => {
    onChange(fromDate(date))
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
          {value ? formatDate(value) : 'Изберете датум'}
          <CalendarDays aria-hidden="true" className="text-muted-foreground" />
        </Button>
      </PopoverTrigger>
      <PopoverContent align="start" className="w-auto p-0">
        <Calendar
          mode="single"
          required
          autoFocus
          locale={mk}
          today={today}
          defaultMonth={value ? toDate(value) : today}
          selected={value ? toDate(value) : undefined}
          onSelect={handleSelect}
          disabled={{ before: today }}
        />
      </PopoverContent>
    </Popover>
  )
}
