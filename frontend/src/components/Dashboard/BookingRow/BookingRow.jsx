import ListRow from '@/components/Common/ListRow/ListRow'
import RowLink from '@/components/Common/RowLink/RowLink'
import { PAGES } from '@/components/Layout/menu'
import MechanicName from '@/components/WorkOrders/MechanicName/MechanicName'
import Plate from '@/components/WorkOrders/Plate/Plate'
import StatusBadge from '@/components/WorkOrders/StatusBadge/StatusBadge'
import { STATUS_COLORS } from '@/constants/workOrderStatuses'
import { formatTime, fullName } from '@/util/format'
import { cn } from '@/lib/utils'

// The booking's page then has a link back to the dashboard.
const FROM_DASHBOARD = { from: PAGES.dashboard.path }

/** A booking on the dashboard, on a line that runs down through the times. A click opens its page. */
export default function BookingRow({ booking }) {
  const { id, scheduledAt, plate, make, model, reason, customer, mechanic, status } = booking

  return (
    <ListRow className="grid-cols-[4.5rem_minmax(0,1fr)] xl:grid-cols-[4.5rem_minmax(7.75rem,min-content)_minmax(0,1fr)_9.5rem_7.25rem]">
      <TimelineLine />
      <span className="relative text-base font-semibold tabular-nums">
        {formatTime(scheduledAt)}
        <TimelineDot className={STATUS_COLORS[status]} />
      </span>
      {/* Below xl the plate and the status share a line; from xl each has a column, the status the last one. */}
      <div className="flex flex-wrap items-center justify-between gap-x-3 gap-y-1 xl:contents">
        <RowLink to={`/work-orders/${id}`} state={FROM_DASHBOARD} className="flex justify-self-start">
          <Plate>{plate}</Plate>
        </RowLink>
        <StatusBadge status={status} className="xl:order-last xl:justify-self-end" />
      </div>
      <div className="col-start-2 xl:col-start-auto">
        <span className="line-clamp-2 font-medium wrap-anywhere">{reason}</span>
        <span className="block text-xs wrap-anywhere text-muted-foreground">
          {make} {model} · {fullName(customer)}
        </span>
      </div>
      <div className="col-start-2 xl:col-start-auto">
        <MechanicName mechanic={mechanic} />
      </div>
    </ListRow>
  )
}

/** Where today is, between the bookings before and after it. `now` is a time like "2026-12-28T09:40". */
export function NowLine({ now }) {
  return (
    <li aria-current="time" className="relative flex items-center py-1 pr-2.5 pl-4 text-sm font-semibold text-destructive">
      <TimelineLine />
      <span className="relative w-18 tabular-nums">
        {formatTime(now)}
        <TimelineDot className="bg-destructive" />
      </span>
      <span className="pl-5">сега</span>
      <span aria-hidden="true" className="ml-3 h-0.5 flex-1 rounded-full bg-destructive/60" />
    </li>
  )
}

/** The line and its dots are 4.25rem from the times' left edge, so that they meet in every row. */
function TimelineLine() {
  return <span aria-hidden="true" className="absolute inset-y-0 left-[5.25rem] w-0.5 -translate-x-1/2 bg-border" />
}

function TimelineDot({ className }) {
  return (
    <span
      aria-hidden="true"
      className={cn(
        'absolute top-1/2 left-[4.25rem] size-3 -translate-1/2 rounded-full ring-2 ring-card',
        className,
      )}
    />
  )
}
