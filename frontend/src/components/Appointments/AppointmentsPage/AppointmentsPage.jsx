import { Suspense, lazy, useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router'
import { ChevronLeft, ChevronRight, Plus, RotateCw } from 'lucide-react'
import NewBookingDialog from '@/components/Appointments/NewBookingDialog/NewBookingDialog'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import StickyMessage from '@/components/Common/StickyMessage/StickyMessage'
import { PAGES } from '@/components/Layout/menu'
import { Button } from '@/components/ui/button'
import workOrderRepository from '@/repository/workOrderRepository'
import { addDays, isDay, mondayOf, shopToday } from '@/util/dates'
import { formatBookingTime, formatDate } from '@/util/format'
import { useAddressParam } from '@/util/useAddressParam'
import { useMediaQuery } from '@/util/useMediaQuery'

// The calendar library is as big as the rest of the app, so it's loaded only when this page is opened.
const WeekCalendar = lazy(() => import('@/components/Appointments/WeekCalendar/WeekCalendar'))

const NO_BOOKINGS = []

/** The bookings of one week, whatever has become of them, and new ones. */
export default function AppointmentsPage() {
  const navigate = useNavigate()
  const isPhone = !useMediaQuery('(min-width: 48rem)')

  // "?week=2026-12-28", any day of the week; without it, it's this week.
  const [chosenDay, setChosenDay] = useAddressParam('week')
  const thisWeek = mondayOf(shopToday())
  const week = isDay(chosenDay) ? mondayOf(chosenDay) : thisWeek
  const showWeek = (day) => setChosenDay(mondayOf(day) === thisWeek ? '' : mondayOf(day))

  const { bookings, loading, error, reload } = useWeek(week)
  // The new booking's form is open while this is set: {date, time}, both empty from the button.
  const [adding, setAdding] = useState(null)
  const [notice, setNotice] = useState('')

  const openForm = (date, time) => {
    setNotice('')
    setAdding({ date, time })
  }

  const handleAdded = ({ vehicle, scheduledAt }) => {
    setAdding(null)
    setNotice(`Закажан е термин за ${vehicle.plate}: ${formatBookingTime(scheduledAt)}.`)
    showWeek(scheduledAt.slice(0, 10))
    reload()
  }

  return (
    <section className="grid grid-cols-[minmax(0,1fr)] gap-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-semibold tracking-tight">Термини</h1>
        <div className="flex flex-wrap gap-2">
          <Button
            variant="outline"
            disabled={loading}
            onClick={() => {
              setNotice('')
              reload()
            }}
          >
            <RotateCw aria-hidden="true" />
            Освежи
          </Button>
          <Button onClick={() => openForm('', '')}>
            <Plus aria-hidden="true" />
            Нов термин
          </Button>
        </div>
      </div>

      <div className="flex flex-wrap items-center gap-x-4 gap-y-2">
        <div className="flex gap-2">
          <Button variant="outline" size="icon" onClick={() => showWeek(addDays(week, -7))}>
            <ChevronLeft aria-hidden="true" />
            <span className="sr-only">Претходна недела</span>
          </Button>
          <Button variant="outline" size="icon" onClick={() => showWeek(addDays(week, 7))}>
            <ChevronRight aria-hidden="true" />
            <span className="sr-only">Следна недела</span>
          </Button>
          <Button variant="outline" disabled={week === thisWeek} onClick={() => showWeek(thisWeek)}>
            Оваа недела
          </Button>
        </div>
        <h2 aria-live="polite" className="font-medium tabular-nums">
          {formatDate(week)} – {formatDate(addDays(week, 6))}
        </h2>
        {loading && <p className="text-sm text-muted-foreground">Се вчитува…</p>}
        {!isPhone && (
          <p className="text-sm text-muted-foreground lg:ml-auto">Кликнете на празно место за нов термин во тоа време.</p>
        )}
      </div>

      <FormMessage>{error}</FormMessage>
      <StickyMessage kind="success">{notice}</StickyMessage>

      <div aria-busy={loading}>
        <Suspense fallback={<p className="text-muted-foreground">Се вчитува…</p>}>
          <WeekCalendar
            week={week}
            bookings={bookings}
            agenda={isPhone}
            onOpen={(booking) => navigate(`/work-orders/${booking.id}`, { state: { from: PAGES.appointments.path } })}
            onPickSpot={openForm}
          />
        </Suspense>
      </div>

      <NewBookingDialog spot={adding} onClose={() => setAdding(null)} onSaved={handleAdded} />
    </section>
  )
}

/**
 * The bookings of one week. They're loaded when the week changes and with `reload`, but never by themselves, like
 * the boards. While another week loads, there are none.
 */
function useWeek(week) {
  const [version, setVersion] = useState(0)
  const [answer, setAnswer] = useState({ request: null, week: null, bookings: NO_BOOKINGS, error: '' })
  const request = useMemo(() => ({ week, version }), [week, version])

  useEffect(() => {
    let current = true
    workOrderRepository
      .findBookings(request.week)
      .then(({ data }) => current && setAnswer({ request, week: request.week, bookings: data, error: '' }))
      .catch(
        (apiError) =>
          current && setAnswer((previous) => ({ ...previous, request, error: apiError.message })),
      )
    return () => {
      current = false
    }
  }, [request])

  return {
    bookings: answer.week === week ? answer.bookings : NO_BOOKINGS,
    loading: answer.request !== request,
    error: answer.request === request ? answer.error : '',
    reload: () => setVersion((count) => count + 1),
  }
}
