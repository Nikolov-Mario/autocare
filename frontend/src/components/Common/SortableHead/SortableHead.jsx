import { ArrowDown, ArrowUp, ChevronsUpDown } from 'lucide-react'
import { TableHead } from '@/components/ui/table'
import { cn } from '@/lib/utils'

/**
 * A column header that sorts the list: the first click sorts by this column, the next one turns the order around.
 * Below lg some columns are hidden, so there it's plain text (`compactLabel`, if it differs) and SortSelect
 * chooses the order instead.
 */
export default function SortableHead({ field, label, compactLabel = label, sort, onSortChange, className }) {
  const active = sort.field === field
  const ascending = sort.direction === 'asc'
  const Icon = active ? (ascending ? ArrowUp : ArrowDown) : ChevronsUpDown

  return (
    <TableHead aria-sort={active ? (ascending ? 'ascending' : 'descending') : undefined} className={className}>
      <span className="lg:hidden">{compactLabel}</span>
      <button
        type="button"
        onClick={() => onSortChange({ field, direction: active && ascending ? 'desc' : 'asc' })}
        className="hidden items-center gap-1 rounded-sm outline-none hover:text-primary focus-visible:ring-3 focus-visible:ring-ring/50 lg:inline-flex"
      >
        {label}
        <Icon aria-hidden="true" className={cn('size-3.5', active ? 'text-primary' : 'text-muted-foreground/60')} />
      </button>
    </TableHead>
  )
}
