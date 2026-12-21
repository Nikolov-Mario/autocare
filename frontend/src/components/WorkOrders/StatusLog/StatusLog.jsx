import { WORK_ORDER_STATUS_LABELS } from '@/constants/labels'
import { STATUS_COLORS } from '@/constants/workOrderStatuses'
import { formatDateTime } from '@/util/format'
import { cn } from '@/lib/utils'

/** Every status the work order has been in, oldest first: from which to which, who changed it and when. */
export default function StatusLog({ lines }) {
  return (
    <ol className="grid gap-4">
      {lines.map((line, index) => (
        <li key={index} className="relative flex gap-3">
          {index < lines.length - 1 && (
            <span aria-hidden="true" className="absolute top-4 -bottom-3 left-[0.28rem] w-px bg-border" />
          )}
          <span aria-hidden="true" className={cn('mt-1.5 size-2.5 shrink-0 rounded-full', STATUS_COLORS[line.toStatus])} />
          <div className="min-w-0">
            <p className="font-medium">
              {line.fromStatus ? WORK_ORDER_STATUS_LABELS[line.fromStatus] : '—'} →{' '}
              {WORK_ORDER_STATUS_LABELS[line.toStatus]}
            </p>
            <p className="wrap-anywhere text-muted-foreground">
              {line.changedBy}, <span className="whitespace-nowrap">{formatDateTime(line.changedAt)}</span>
            </p>
          </div>
        </li>
      ))}
    </ol>
  )
}
