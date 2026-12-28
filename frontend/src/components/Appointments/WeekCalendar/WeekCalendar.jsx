import { useEffect, useRef } from 'react'
import FullCalendar from '@fullcalendar/react'
import interactionPlugin from '@fullcalendar/react/interaction'
import listPlugin from '@fullcalendar/react/list'
import mkLocale from '@fullcalendar/react/locales/mk'
import timeGridPlugin from '@fullcalendar/react/timegrid'
import '@fullcalendar/react/skeleton.css'
import { UserRound } from 'lucide-react'
import { WORK_ORDER_STATUS_LABELS } from '@/constants/labels'
import { STATUS_COLORS, statusColor } from '@/constants/workOrderStatuses'
import { cn } from '@/lib/utils'
import { TIME_ZONE, addDays, shopNow, toShopTime, weekdayName } from '@/util/dates'
import { formatDate, formatTime, fullName } from '@/util/format'

const PLUGINS = [timeGridPlugin, listPlugin, interactionPlugin]

// Texts for screen readers that the library has only in English.
const LOCALE = { ...mkLocale, timedText: 'Термини по часови', eventsHint: 'Термини' }
const HOURS_AND_MINUTES = { hour: '2-digit', minute: '2-digit', hourCycle: 'h23' }

// The hours the week shows, unless one of its bookings is outside them.
const FIRST_HOUR = 8
const LAST_HOUR = 16

/**
 * One week of bookings, Monday to Sunday: a grid of days and hours, or, on phones, an agenda with one day under the
 * other. A booking has no length, so in the grid they're all drawn one hour tall.
 *
 * @param week       the week's Monday, like "2026-12-28"
 * @param agenda     whether to draw the agenda
 * @param onOpen     called with the booking that was clicked
 * @param onPickSpot called with the day and time of an empty spot that was clicked, unless it has passed
 */
export default function WeekCalendar({ week, bookings, agenda, onOpen, onPickSpot }) {
  const { firstHour, lastHour } = hoursOf(bookings)
  const width = gridWidth(bookings)
  const scroller = useRef(null)

  // When not all the days fit, this week starts at today.
  useEffect(() => {
    const frame = requestAnimationFrame(() => {
      const today = scroller.current.querySelector('[data-today]')
      if (today) {
        const shift = today.getBoundingClientRect().left - scroller.current.getBoundingClientRect().left
        scroller.current.scrollLeft += shift
      }
    })
    return () => cancelAnimationFrame(frame)
  }, [week, agenda, width])

  const handleEventClick = ({ event, jsEvent }) => {
    // Every entry is a link, so Ctrl+click still opens the booking in a new tab.
    if (jsEvent.ctrlKey || jsEvent.metaKey || jsEvent.shiftKey) return
    jsEvent.preventDefault()
    onOpen(event.extendedProps.booking)
  }

  const handleDateClick = ({ dateStr }) => {
    const spot = dateStr.slice(0, 16)
    if (spot >= shopNow()) {
      onPickSpot(spot.slice(0, 10), spot.slice(11))
    }
  }

  const calendar = (
    <FullCalendar
      // The library keeps the week it's showing to itself, so another week or view is a new calendar.
      key={`${week}-${agenda}`}
      plugins={PLUGINS}
      locale={LOCALE}
      timeZone={TIME_ZONE}
      firstDay={1}
      initialDate={week}
      initialView={agenda ? 'listWeek' : 'timeGridWeek'}
      headerToolbar={false}
      titleFormat={() => `Термини од ${formatDate(week)} до ${formatDate(addDays(week, 6))}`}
      height="auto"
      events={bookings.map(toEvent)}
      eventClick={handleEventClick}
      dateClick={agenda ? undefined : handleDateClick}
      eventContent={({ event }) =>
        agenda ? (
          <AgendaEntry booking={event.extendedProps.booking} />
        ) : (
          <GridEntry booking={event.extendedProps.booking} />
        )
      }
      // The grid
      allDaySlot={false}
      nowIndicator
      slotEventOverlap={false}
      slotDuration="00:30:00"
      slotMinHeight={56}
      slotMinTime={toHour(firstHour)}
      slotMaxTime={toHour(lastHour)}
      slotHeaderFormat={HOURS_AND_MINUTES}
      dayHeaderContent={({ date }) => <DayName date={date} />}
      dayHeaderDidMount={(day) => {
        labelDay(day)
        day.el.toggleAttribute('data-today', day.isToday)
      }}
      tableHeaderSticky
      tableHeaderClass="bg-card"
      dayHeaderClass={({ isToday }) => cn('border border-border', isToday && 'bg-primary/8')}
      dayHeaderAlign="center"
      dayHeaderInnerClass="px-1 py-2"
      dayHeaderDividerClass="border-b border-border"
      dayLaneClass={({ isToday }) => cn('border border-border', isToday && 'bg-primary/4')}
      dayLaneInnerClass="mx-0.5"
      slotHeaderClass="justify-end border border-transparent"
      slotHeaderInnerClass="px-2 py-1 text-xs text-muted-foreground tabular-nums"
      slotHeaderDividerClass="border-r border-border"
      slotLaneClass={({ isMinor }) => cn('border', isMinor ? 'border-border/40' : 'border-border')}
      nowIndicatorLineClass="border-t-2 border-destructive"
      columnEventClass="mb-px rounded-md border border-l-4 border-(--fc-event-color) bg-[color-mix(in_oklab,var(--fc-event-color)_10%,var(--card))] text-foreground outline-none hover:bg-[color-mix(in_oklab,var(--fc-event-color)_20%,var(--card))] focus-visible:ring-3 focus-visible:ring-ring/50"
      columnEventInnerClass="overflow-clip px-1 py-0.5"
      // The agenda
      listDayAltFormat={false}
      listDayHeaderContent={({ date }) => <DayName date={date} inline />}
      listDayHeaderDidMount={labelDay}
      listDaysClass="grid gap-5"
      listDayHeaderClass="static! pb-2"
      listDayBodyClass="grid gap-2"
      listItemEventClass="rounded-md border border-l-4 border-(--fc-event-color) bg-card text-foreground shadow-xs outline-none focus-visible:ring-3 focus-visible:ring-ring/50"
      listItemEventInnerClass="p-3"
      noEventsClass="rounded-lg border border-dashed bg-card px-6 py-12 text-center text-muted-foreground"
      noEventsContent="Нема термини оваа недела."
    />
  )

  if (agenda) {
    return <div ref={scroller}>{calendar}</div>
  }
  // The hours scroll under the days' names, and the days scroll sideways when they don't fit.
  return (
    <div ref={scroller} className="max-h-[calc(100dvh-15.5rem)] min-h-96 overflow-auto rounded-lg border bg-card">
      <div style={{ minWidth: width }}>{calendar}</div>
    </div>
  )
}

/**
 * The library names a day for screen readers with the browser's own names, which aren't there in Macedonian. In the
 * agenda the name is on the whole day, not on its header.
 */
function labelDay({ el, date }) {
  const day = toShopTime(date).slice(0, 10)
  const named = el.closest('[role=listitem]') ?? el
  named.setAttribute('aria-label', `${weekdayName(day)}, ${formatDate(day)}`)
}

function DayName({ date, inline }) {
  const day = toShopTime(date).slice(0, 10)
  return (
    <span className={cn('grid text-sm', inline ? 'flex items-baseline gap-2' : 'justify-items-center')}>
      <span className="font-medium">{weekdayName(day)}</span>
      <span className={cn('text-muted-foreground tabular-nums', !inline && 'text-xs')}>{formatDate(day)}</span>
    </span>
  )
}

/**
 * Everything about a booking in a box one hour tall. Bookings around the same time share the day's width; a box that
 * narrow has the plate in two lines, and what's cut off is in the tooltip.
 */
function GridEntry({ booking }) {
  const { status, plate, make, model, reason, mechanic, customer } = booking
  const car = `${make} ${model}`
  const time = formatTime(booking.scheduledAt)
  const person = mechanic?.name ?? 'Недоделен'

  return (
    <span
      title={[`${time}, ${WORK_ORDER_STATUS_LABELS[status]}`, plate, fullName(customer), car, reason, person].join('\n')}
      className="@container block text-[0.6875rem] leading-[0.9375rem]"
    >
      <span className="flex gap-1.5 overflow-hidden whitespace-nowrap">
        <span className="font-semibold tabular-nums">{time}</span>
        <Status status={status} />
      </span>
      <span className="block font-semibold @min-[5rem]:text-xs/[0.9375rem]">{plate}</span>
      <span className="block truncate">{fullName(customer)}</span>
      <span className="block truncate">{car}</span>
      <span className="block truncate text-muted-foreground">{reason}</span>
      <span className={cn('block truncate', !mechanic && 'font-medium italic')}>{person}</span>
    </span>
  )
}

function AgendaEntry({ booking }) {
  const { status, plate, make, model, reason, mechanic, customer } = booking

  return (
    <span className="flex gap-3 text-sm">
      <span className="font-semibold tabular-nums">{formatTime(booking.scheduledAt)}</span>
      <span className="grid min-w-0 flex-1 gap-1">
        <span className="flex flex-wrap items-center justify-between gap-x-3">
          <span className="font-semibold">{plate}</span>
          <span className="text-xs">
            <Status status={status} />
          </span>
        </span>
        <span className="wrap-anywhere">{fullName(customer)}</span>
        <span className="wrap-anywhere">
          {make} {model}
        </span>
        <span className="line-clamp-2 wrap-anywhere text-muted-foreground">{reason}</span>
        <span className={cn('flex items-center gap-1.5 text-xs', !mechanic && 'font-medium italic')}>
          <UserRound aria-hidden="true" className="size-3.5 shrink-0 text-muted-foreground" />
          <span className="wrap-anywhere">{mechanic?.name ?? 'Недоделен'}</span>
        </span>
      </span>
    </span>
  )
}

/** The colour isn't enough on its own, so the status is written too, where there's room for it. */
function Status({ status }) {
  return (
    <span className="flex min-w-0 items-center gap-1">
      <span aria-hidden="true" className={cn('size-1.5 shrink-0 rounded-full', STATUS_COLORS[status])} />
      <span className="truncate @max-[5rem]:sr-only">{WORK_ORDER_STATUS_LABELS[status]}</span>
    </span>
  )
}

function toEvent(booking) {
  return {
    id: String(booking.id),
    title: booking.plate,
    start: booking.scheduledAt,
    end: endOf(booking.scheduledAt),
    url: `/work-orders/${booking.id}`,
    color: statusColor(booking.status),
    extendedProps: { booking },
  }
}

/** An hour later, for drawing only, but never past midnight, so an entry stays on its own day. */
function endOf(scheduledAt) {
  const [day, time] = scheduledAt.split('T')
  const hour = Number(time.slice(0, 2))
  return hour === 23 ? `${addDays(day, 1)}T00:00` : `${day}T${twoDigits(hour + 1)}:${time.slice(3, 5)}`
}

/** From the hour of the earliest booking to the end of the latest one, but at least the usual hours. */
function hoursOf(bookings) {
  const starts = bookings.map(({ scheduledAt }) => Number(scheduledAt.slice(11, 13)))
  const ends = bookings.map(({ scheduledAt }, index) =>
    Math.min(24, starts[index] + (scheduledAt.slice(14, 16) === '00' ? 1 : 2)),
  )
  return { firstHour: Math.min(FIRST_HOUR, ...starts), lastHour: Math.max(LAST_HOUR, ...ends) }
}

/**
 * Bookings around the same time are drawn next to each other, and each needs about 4rem to be readable. So a week
 * with a crowded day is wider, for every day, and scrolls sideways.
 */
function gridWidth(bookings) {
  const together = bookings.map(
    ({ scheduledAt }) =>
      bookings.filter((other) => other.scheduledAt <= scheduledAt && scheduledAt < endOf(other.scheduledAt)).length,
  )
  return `${3 + 7 * 4 * Math.max(2, ...together)}rem`
}

function toHour(hour) {
  return `${twoDigits(hour)}:00:00`
}

function twoDigits(number) {
  return String(number).padStart(2, '0')
}
