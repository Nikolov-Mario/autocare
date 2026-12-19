import { useId } from 'react'
import { ArrowDownAZ, ArrowUpZA } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Label } from '@/components/ui/label'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'

/** Chooses a list's order on tablets and phones, where not every column is shown. From lg the headers do it. */
export default function SortSelect({ options, sort, onSortChange }) {
  const id = useId()
  const ascending = sort.direction === 'asc'

  return (
    <div className="flex items-center gap-2 lg:hidden">
      <Label htmlFor={id} className="font-normal">
        Подреди по
      </Label>
      <Select value={sort.field} onValueChange={(field) => onSortChange({ field, direction: 'asc' })}>
        <SelectTrigger id={id} className="min-w-32">
          <SelectValue />
        </SelectTrigger>
        <SelectContent position="popper">
          {options.map((option) => (
            <SelectItem key={option.field} value={option.field}>
              {option.label}
            </SelectItem>
          ))}
        </SelectContent>
      </Select>
      <Button
        type="button"
        variant="outline"
        size="icon"
        onClick={() => onSortChange({ ...sort, direction: ascending ? 'desc' : 'asc' })}
      >
        {ascending ? <ArrowDownAZ aria-hidden="true" /> : <ArrowUpZA aria-hidden="true" />}
        <span className="sr-only">{ascending ? 'Растечки редослед, смени во опаѓачки' : 'Опаѓачки редослед, смени во растечки'}</span>
      </Button>
    </div>
  )
}
