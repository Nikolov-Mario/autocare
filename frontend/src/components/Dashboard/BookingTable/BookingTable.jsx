import { Link } from 'react-router'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import LinkRow from '@/components/Common/LinkRow/LinkRow'
import { PAGES } from '@/components/Layout/menu'
import MechanicName from '@/components/WorkOrders/MechanicName/MechanicName'
import Plate from '@/components/WorkOrders/Plate/Plate'
import StatusBadge from '@/components/WorkOrders/StatusBadge/StatusBadge'
import { formatDate, formatTime, fullName } from '@/util/format'

// The booking's page then has a link back to the dashboard.
const FROM_DASHBOARD = { from: PAGES.dashboard.path }

/** A list of bookings on the dashboard, in the order they come. `withDate` is for the ones that aren't all today. */
export default function BookingTable({ bookings, withDate }) {
  return (
    <div className="overflow-hidden rounded-lg border bg-card">
      <Table>
        <TableHeader>
          <TableRow>
            <TableHead className="px-3 sm:px-4">Време</TableHead>
            <TableHead>
              <span className="xl:hidden">Термин</span>
              <span className="hidden xl:inline">Табличка</span>
            </TableHead>
            <TableHead className="hidden xl:table-cell">Клиент</TableHead>
            <TableHead className="hidden xl:table-cell">Возило</TableHead>
            <TableHead className="hidden xl:table-cell">Причина</TableHead>
            <TableHead className="hidden sm:table-cell">Механичар</TableHead>
            <TableHead className="px-3 sm:px-4">Статус</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {bookings.map((booking) => (
            <BookingRow key={booking.id} booking={booking} withDate={withDate} />
          ))}
          {bookings.length === 0 && (
            <TableRow className="hover:bg-transparent">
              <TableCell colSpan={7} className="py-10 text-muted-foreground">
                Нема записи
              </TableCell>
            </TableRow>
          )}
        </TableBody>
      </Table>
    </div>
  )
}

function BookingRow({ booking, withDate }) {
  const { scheduledAt, plate, make, model, reason, customer, mechanic, status } = booking
  const to = `/work-orders/${booking.id}`
  const car = `${make} ${model}`

  return (
    <LinkRow to={to} state={FROM_DASHBOARD}>
      <TableCell className="px-3 tabular-nums sm:px-4">
        {withDate && <div>{formatDate(scheduledAt)}</div>}
        <div className="font-semibold">{formatTime(scheduledAt)}</div>
      </TableCell>
      <TableCell className="whitespace-normal">
        <Link
          to={to}
          state={FROM_DASHBOARD}
          className="inline-flex rounded-sm outline-none focus-visible:ring-3 focus-visible:ring-ring/50"
        >
          <Plate>{plate}</Plate>
        </Link>
        <div className="mt-1 grid gap-0.5 text-xs wrap-anywhere xl:hidden">
          <span>{fullName(customer)}</span>
          <span>{car}</span>
          <span className="line-clamp-2 text-muted-foreground">{reason}</span>
        </div>
        <div className="mt-1 flex justify-center sm:hidden">
          <MechanicName mechanic={mechanic} />
        </div>
      </TableCell>
      <TableCell className="hidden wrap-anywhere whitespace-normal xl:table-cell">{fullName(customer)}</TableCell>
      <TableCell className="hidden wrap-anywhere whitespace-normal xl:table-cell">{car}</TableCell>
      <TableCell className="hidden max-w-72 whitespace-normal xl:table-cell">
        <span className="line-clamp-2 wrap-anywhere">{reason}</span>
      </TableCell>
      <TableCell className="hidden wrap-anywhere whitespace-normal sm:table-cell">
        {/* Under its own header the name needs no icon. */}
        {mechanic?.name ?? <MechanicName mechanic={null} />}
      </TableCell>
      <TableCell className="px-3 sm:px-4">
        <StatusBadge status={status} />
      </TableCell>
    </LinkRow>
  )
}
