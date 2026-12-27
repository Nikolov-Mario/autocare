// Dates as dd.MM.yyyy and times as 24-hour HH:mm, always in the shop's time zone.

import { TIME_ZONE } from '@/util/dates'

// en-GB gives two-digit parts and a 0–23 hour; the parts are put together below, so its own order doesn't matter.
const skopjeFormat = new Intl.DateTimeFormat('en-GB', {
  timeZone: TIME_ZONE,
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
  hourCycle: 'h23',
})

function skopjeParts(date) {
  if (Number.isNaN(date.getTime())) {
    return null
  }
  const parts = {}
  for (const { type, value } of skopjeFormat.formatToParts(date)) {
    parts[type] = value
  }
  return parts
}

/**
 * Accepts what the API sends:
 * - a moment with a zone, like "2026-12-11T07:30:00Z", shown in Europe/Skopje
 * - a date, like "2026-12-11", or a date and time without a zone, like "2026-12-11T08:30", shown as is
 * - a time, like "08:30" or "08:30:00"
 * - or a Date object
 */
function toParts(value) {
  if (value === null || value === undefined || value === '') {
    return null
  }
  if (value instanceof Date) {
    return skopjeParts(value)
  }
  const text = String(value)
  const time = /^(\d{2}):(\d{2})/.exec(text)
  if (time) {
    return { hour: time[1], minute: time[2] }
  }
  if (/(Z|[+-]\d{2}:?\d{2})$/.test(text)) {
    return skopjeParts(new Date(text))
  }
  const local = /^(\d{4})-(\d{2})-(\d{2})(?:T(\d{2}):(\d{2}))?/.exec(text)
  if (local) {
    return { year: local[1], month: local[2], day: local[3], hour: local[4], minute: local[5] }
  }
  return null
}

/** "11.12.2026" */
export function formatDate(value) {
  const parts = toParts(value)
  return parts?.day ? `${parts.day}.${parts.month}.${parts.year}` : ''
}

/** "08:30" */
export function formatTime(value) {
  const parts = toParts(value)
  return parts?.hour ? `${parts.hour}:${parts.minute}` : ''
}

/** "11.12.2026 во 08:30", as the server's messages name a booking */
export function formatBookingTime(value) {
  return `${formatDate(value)} во ${formatTime(value)}`
}

/** "11.12.2026 08:30", or only the date when there is no time */
export function formatDateTime(value) {
  const date = formatDate(value)
  const time = formatTime(value)
  return [date, time].filter(Boolean).join(' ')
}

/**
 * A stored phone number, grouped for reading: "+38970123456" → "+389 70 123 456" and
 * "+38923123456" → "+389 2 3123 456". Foreign numbers stay as stored, since each country groups differently.
 */
export function formatPhone(phone) {
  const skopje = /^\+389(2)(\d{4})(\d{3})$/.exec(phone ?? '')
  const other = /^\+389(\d{2})(\d{3})(\d{3})$/.exec(phone ?? '')
  const groups = skopje ?? other
  return groups ? ['+389', ...groups.slice(1)].join(' ') : (phone ?? '')
}

/** "Ана Петровска" */
export function fullName(customer) {
  return customer ? `${customer.firstName} ${customer.lastName}` : ''
}

/** "Volkswagen Golf, 2015" */
export function vehicleName(vehicle) {
  return vehicle ? `${vehicle.make} ${vehicle.model}, ${vehicle.year}` : ''
}

/** "2 возила" */
export function formatVehicleCount(count) {
  if (count === 0) return 'Нема возила'
  return count === 1 ? '1 возило' : `${count} возила`
}

/** "152 300 km" */
export function formatMileage(mileage) {
  return `${String(mileage).replace(/\B(?=(\d{3})+$)/g, '\u00a0')}\u00a0km`
}

/** "1,5", a part's quantity */
export function formatQuantity(quantity) {
  return String(quantity).replace('.', ',')
}

/** Whether a plate search has Cyrillic letters, which never match a plate. */
export function hasCyrillic(text) {
  return /\p{Script=Cyrillic}/u.test(text)
}
