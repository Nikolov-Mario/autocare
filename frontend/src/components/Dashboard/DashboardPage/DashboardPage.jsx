import { useId } from 'react'
import { RotateCw } from 'lucide-react'
import { Button } from '@/components/ui/button'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import RowLink from '@/components/Common/RowLink/RowLink'
import BookingRow, { NowLine } from '@/components/Dashboard/BookingRow/BookingRow'
import { UNASSIGNED_BOARD_PATH } from '@/components/Layout/menu'
import { WORK_ORDER_STATUS_LABELS } from '@/constants/labels'
import { STATUS_COLORS, UNFINISHED_STATUSES } from '@/constants/workOrderStatuses'
import dashboardRepository from '@/repository/dashboardRepository'
import { shopNow } from '@/util/dates'
import { bookingHeading, dayHeading, groupRecords } from '@/util/groups'
import { useLoaded } from '@/util/useLoaded'
import { cn } from '@/lib/utils'

/** The dashboard with the time it was loaded at, so a page left open overnight still says which day it shows. */
async function findDashboard() {
  const { data } = await dashboardRepository.find()
  return { data: { ...data, now: shopNow() } }
}

/** The admin's landing page: what's in the shop, the bookings nobody has marked, and today's bookings. */
export default function DashboardPage() {
  const { data: dashboard, loading, error, reload } = useLoaded(findDashboard)

  return (
    <section className="mx-auto grid max-w-page grid-cols-[minmax(0,1fr)] gap-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-semibold tracking-tight">Контролна табла</h1>
        <Button variant="outline" disabled={loading} onClick={reload}>
          <RotateCw aria-hidden="true" />
          Освежи
        </Button>
      </div>

      <FormMessage>{error}</FormMessage>
      {!dashboard && !error && <p className="text-muted-foreground">Се вчитува…</p>}

      {dashboard && (
        <>
          <Section title="Налози во сервисот">
            <Numbers inShop={dashboard.inShop} unassigned={dashboard.unassigned} />
          </Section>

          {dashboard.unmarkedBookings.length > 0 && (
            <Section title="Неозначени термини" description="Сè уште се „Закажан“. Отворете го терминот и означете што се случило.">
              <UnmarkedBookings bookings={dashboard.unmarkedBookings} />
            </Section>
          )}

          <Section title="Денешни термини" description={dayText(dayHeading(dashboard.now.slice(0, 10)))}>
            <Timeline bookings={dashboard.todaysBookings} now={dashboard.now} />
          </Section>
        </>
      )}
    </section>
  )
}

/** A part of the page, with its title next to it from lg and above it on smaller screens, like a list's headings. */
function Section({ title, description, children }) {
  const id = useId()
  return (
    <section
      aria-labelledby={id}
      className="grid grid-cols-[minmax(0,1fr)] items-start gap-x-6 gap-y-2 lg:grid-cols-[9.25rem_minmax(0,1fr)]"
    >
      <div className="grid gap-0.5 lg:pt-3.5">
        <h2 id={id} className="text-base leading-tight font-semibold">
          {title}
        </h2>
        {description && <p className="text-xs text-muted-foreground">{description}</p>}
      </div>
      {children}
    </section>
  )
}

/** The numbers of work orders in one strip. The last one opens those work orders on the board. */
function Numbers({ inShop, unassigned }) {
  const cell = 'relative flex flex-row-reverse items-baseline justify-end gap-2.5 bg-card px-4 py-3'

  return (
    <dl className="grid grid-cols-2 gap-px overflow-hidden rounded-lg border bg-border text-sm xl:grid-cols-[repeat(4,auto)]">
      {UNFINISHED_STATUSES.map((status) => (
        <div key={status} className={cell}>
          <dt className="flex items-center gap-1.5 text-muted-foreground">
            <span aria-hidden="true" className={cn('size-2.5 shrink-0 rounded-full', STATUS_COLORS[status])} />
            {WORK_ORDER_STATUS_LABELS[status]}
          </dt>
          <dd className="text-2xl font-semibold tabular-nums">{inShop[status]}</dd>
        </div>
      ))}
      <div className={cn(cell, 'transition-colors hover:bg-muted')}>
        <dt>
          <RowLink to={UNASSIGNED_BOARD_PATH} className="text-primary">
            Од нив недоделени
          </RowLink>
        </dt>
        <dd className="text-2xl font-semibold tabular-nums">{unassigned}</dd>
      </div>
    </dl>
  )
}

/** The bookings from earlier days, by day. The colour around them says they wait for something to be done. */
function UnmarkedBookings({ bookings }) {
  return (
    <div className="divide-y overflow-hidden rounded-lg border border-status-waiting/70 bg-card ring-3 ring-status-waiting/15">
      {groupRecords(bookings, bookingHeading).map((day) => (
        <div key={day.id}>
          <h3 className="px-4 pt-2.5 pb-1 text-xs font-semibold">{dayText(day)}</h3>
          <ol className="divide-y">
            {day.records.map((booking) => (
              <BookingRow key={booking.id} booking={booking} />
            ))}
          </ol>
        </div>
      ))}
    </div>
  )
}

/** Today's bookings, the earliest first, with a line where `now` is among them. */
function Timeline({ bookings, now }) {
  if (bookings.length === 0) {
    return (
      <p className="rounded-lg border bg-card px-4 py-10 text-center text-sm text-muted-foreground">Нема записи</p>
    )
  }
  const isLater = ({ scheduledAt }) => scheduledAt.slice(0, now.length) > now
  return (
    <ol className="divide-y overflow-hidden rounded-lg border bg-card">
      {bookings.filter((booking) => !isLater(booking)).map(toRow)}
      <NowLine now={now} />
      {bookings.filter(isLater).map(toRow)}
    </ol>
  )
}

function toRow(booking) {
  return <BookingRow key={booking.id} booking={booking} />
}

/** "Понеделник, 28.12.2026" */
function dayText({ title, detail }) {
  return `${title}, ${detail}`
}
