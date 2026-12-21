import { Badge } from '@/components/ui/badge'
import { WORK_ORDER_STATUS_LABELS } from '@/constants/labels'
import { STATUS_COLORS } from '@/constants/workOrderStatuses'
import { cn } from '@/lib/utils'

/** A work order's status, with its colour from the boards. */
export default function StatusBadge({ status, className }) {
  return (
    <Badge variant="outline" className={cn('gap-1.5 bg-card', className)}>
      <span aria-hidden="true" className={cn('size-2 rounded-full', STATUS_COLORS[status])} />
      {WORK_ORDER_STATUS_LABELS[status]}
    </Badge>
  )
}
