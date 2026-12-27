// Days as "2026-12-28" and times as "09:00", the way the API sends and takes a booking's time: by the shop's clock,
// without a time zone. In this form they also compare and sort as text.

export const TIME_ZONE = 'Europe/Skopje'

const DAY_MS = 24 * 60 * 60 * 1000

// Chrome has no Macedonian names of days and months, so Intl would show them in another language.
const WEEKDAYS = ['недела', 'понеделник', 'вторник', 'среда', 'четврток', 'петок', 'сабота']
const MONTHS = [
  'јануари',
  'февруари',
  'март',
  'април',
  'мај',
  'јуни',
  'јули',
  'август',
  'септември',
  'октомври',
  'ноември',
  'декември',
]

// sv-SE writes a date as "2026-12-28 09:00".
const shopClock = new Intl.DateTimeFormat('sv-SE', { timeZone: TIME_ZONE, dateStyle: 'short', timeStyle: 'short' })

/** A moment by the shop's clock: "2026-12-28T09:00". */
export function toShopTime(date) {
  return shopClock.format(date).replace(' ', 'T')
}

/** The day of a moment from the API, by the shop's clock: "2026-12-29" for "2026-12-28T23:30:00Z". */
export function shopDay(moment) {
  return toShopTime(new Date(moment)).slice(0, 10)
}

/** Now, by the shop's clock. */
export function shopNow() {
  return toShopTime(new Date())
}

/** Today, by the shop's clock: "2026-12-28". */
export function shopToday() {
  return shopNow().slice(0, 10)
}

/** Whether a text is a day that exists, like "2026-12-28". */
export function isDay(text) {
  const date = new Date(`${text}T00:00:00Z`)
  return /^(?!0000)\d{4}-\d{2}-\d{2}$/.test(text) && !Number.isNaN(date.getTime()) && date.toISOString().startsWith(text)
}

export function addDays(day, count) {
  return new Date(Date.parse(`${day}T00:00:00Z`) + count * DAY_MS).toISOString().slice(0, 10)
}

/** 0 is Sunday. */
function weekdayOf(day) {
  return new Date(`${day}T00:00:00Z`).getUTCDay()
}

/** "понеделник" */
export function weekdayName(day) {
  return WEEKDAYS[weekdayOf(day)]
}

/** "декември" */
export function monthName(day) {
  return MONTHS[Number(day.slice(5, 7)) - 1]
}

/** The Monday of a day's week. */
export function mondayOf(day) {
  return addDays(day, -((weekdayOf(day) + 6) % 7))
}

/** For the date picker, which works with Date objects in the browser's own time zone. */
export function toDate(day) {
  const [year, month, date] = day.split('-').map(Number)
  return new Date(year, month - 1, date)
}

export function fromDate(date) {
  const twoDigits = (number) => String(number).padStart(2, '0')
  return `${date.getFullYear()}-${twoDigits(date.getMonth() + 1)}-${twoDigits(date.getDate())}`
}

/** A typed time as "HH:mm", or null when it isn't one: "9", "9:00", "9.00", "900" and "0900" are all "09:00". */
export function readTime(text) {
  const match = /^(\d{1,2})(?:\s*[:.,]?\s*(\d{2}))?$/.exec(text.trim())
  if (!match) {
    return null
  }
  const [hour, minute] = [Number(match[1]), Number(match[2] ?? 0)]
  return hour < 24 && minute < 60 ? `${match[1].padStart(2, '0')}:${match[2] ?? '00'}` : null
}
