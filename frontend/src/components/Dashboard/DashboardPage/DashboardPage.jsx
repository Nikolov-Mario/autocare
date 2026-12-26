import { useId } from 'react'
import { Link } from 'react-router'
import { ChevronRight, RotateCw } from 'lucide-react'
import { Button } from '@/components/ui/button'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import BookingTable from '@/components/Dashboard/BookingTable/BookingTable'
import { UNASSIGNED_BOARD_PATH } from '@/components/Layout/menu'
import { WORK_ORDER_STATUS_LABELS } from '@/constants/labels'
import { STATUS_COLORS, UNFINISHED_STATUSES } from '@/constants/workOrderStatuses'
import dashboardRepository from '@/repository/dashboardRepository'
import { shopToday, weekdayName } from '@/util/dates'
import { formatDate } from '@/util/format'
import { useLoaded } from '@/util/useLoaded'
import { cn } from '@/lib/utils'

/** The dashboard with the day it was loaded on, so a page left open overnight still says which day it shows. */
async function findDashboard() {
  const { data } = await dashboardRepository.find()
  return { data: { ...data, day: shopToday() } }
}

/** The admin's landing page: what's in the shop, the bookings nobody has marked, and today's bookings. */
export default function DashboardPage() {
  const { data: dashboard, loading, error, reload } = useLoaded(findDashboard)

  return (
    <section className="grid max-w-6xl grid-cols-[minmax(0,1fr)] gap-8">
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
            <dl className="grid grid-cols-2 gap-3 lg:grid-cols-4">
              {UNFINISHED_STATUSES.map((status) => (
                <div key={status} className="grid content-start gap-1 rounded-lg border bg-card p-4">
                  <dt className="flex items-center gap-2 text-sm text-muted-foreground">
                    <span aria-hidden="true" className={cn('size-2.5 shrink-0 rounded-full', STATUS_COLORS[status])} />
                    {WORK_ORDER_STATUS_LABELS[status]}
                  </dt>
                  <dd className="text-3xl font-semibold tabular-nums">{dashboard.inShop[status]}</dd>
                </div>
              ))}
              {/* These are among the ones above, so the box looks different, and it opens them on the board. */}
              <div className="relative grid content-start gap-1 rounded-lg border border-dashed border-foreground/50 bg-card p-4 hover:bg-muted/50 has-focus-visible:ring-3 has-focus-visible:ring-ring/50">
                <dt className="flex items-center justify-between gap-2 text-sm text-muted-foreground">
                  <Link to={UNASSIGNED_BOARD_PATH} className="outline-none after:absolute after:inset-0">
                    Од нив недоделени
                  </Link>
                  <ChevronRight aria-hidden="true" className="size-4 shrink-0" />
                </dt>
                <dd className="text-3xl font-semibold tabular-nums">{dashboard.unassigned}</dd>
              </div>
            </dl>
          </Section>

          {dashboard.unmarkedBookings.length > 0 && (
            <Section
              title="Неозначени термини"
              description="Од претходни денови, а сè уште се „Закажан“. Отворете го терминот и означете што се случило, или дајте му ново време."
            >
              <BookingTable bookings={dashboard.unmarkedBookings} withDate />
            </Section>
          )}

          <Section
            title="Денешни термини"
            description={`${weekdayName(dashboard.day)}, ${formatDate(dashboard.day)}`}
          >
            <BookingTable bookings={dashboard.todaysBookings} />
          </Section>
        </>
      )}
    </section>
  )
}

function Section({ title, description, children }) {
  const id = useId()
  return (
    <section aria-labelledby={id} className="grid grid-cols-[minmax(0,1fr)] gap-3">
      <div className="grid gap-0.5">
        <h2 id={id} className="text-lg font-medium">
          {title}
        </h2>
        {description && <p className="text-sm text-muted-foreground">{description}</p>}
      </div>
      {children}
    </section>
  )
}
