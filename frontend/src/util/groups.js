// The headings of the grouped lists. A heading is {title, detail}, with `detail` only where there is one. It has to
// follow the order the server sends the records in; otherwise the same heading would keep coming back.

import { ROLES } from '@/auth/roles'
import { monthName, shopDay, weekdayName } from '@/util/dates'
import { formatDate, fullName } from '@/util/format'

/** The records that follow each other under the same heading, together: [{id, title, detail, records}]. */
export function groupRecords(records, headingOf) {
  const groups = []
  for (const record of records) {
    const { title, detail } = headingOf(record)
    const last = groups.at(-1)
    if (last?.title === title && last.detail === detail) {
      last.records.push(record)
    } else {
      // A heading can come back further down the page, so a group is known by its first record.
      groups.push({ id: record.id, title, detail, records: [record] })
    }
  }
  return groups
}

const LATIN_LETTERS = [...'ABCDEFGHIJKLMNOPQRSTUVWXYZ']

// Finds a letter equal to the same one with a mark, or in the other case, as the database's order does.
const ignoringMarks = new Intl.Collator('en', { sensitivity: 'base' })

/** The capital letter a name starts with, or "0–9". Škoda is under S; Ѓ and Ќ are letters of their own, not Г and К. */
function firstLetter(name) {
  const [first] = name
  if (/\d/.test(first)) {
    return '0–9'
  }
  return LATIN_LETTERS.find((letter) => ignoringMarks.compare(letter, first) === 0) ?? first.toUpperCase()
}

// The towns of the Macedonian plates, by the two letters a plate starts with.
const TOWNS = {
  BE: 'Берово',
  BT: 'Битола',
  DB: 'Дебар',
  DE: 'Делчево',
  DH: 'Демир Хисар',
  DK: 'Демир Капија',
  GE: 'Гевгелија',
  GV: 'Гостивар',
  KA: 'Кавадарци',
  KI: 'Кичево',
  KO: 'Кочани',
  KP: 'Крива Паланка',
  KR: 'Кратово',
  KS: 'Крушево',
  KU: 'Куманово',
  MB: 'Македонски Брод',
  MK: 'Македонска Каменица',
  NE: 'Неготино',
  OH: 'Охрид',
  PE: 'Пехчево',
  PP: 'Прилеп',
  PS: 'Пробиштип',
  RA: 'Радовиш',
  RE: 'Ресен',
  SK: 'Скопје',
  SN: 'Свети Николе',
  SR: 'Струмица',
  ST: 'Штип',
  SU: 'Струга',
  TE: 'Тетово',
  VA: 'Валандово',
  VE: 'Велес',
  VI: 'Виница',
  VV: 'Вевчани',
}

/** "Скопје SK" for "SK 1234 AB". A plate with anything but two letters before its first digit is a foreign one. */
export function plateHeading({ plate }) {
  const [, code] = /^([A-Z]{2})\d/.exec(plate.replace(/[\s-]/g, '')) ?? []
  const town = TOWNS[code]
  return town ? { title: town, detail: code } : { title: 'Други таблички' }
}

function capitalized(text) {
  return text[0].toUpperCase() + text.slice(1)
}

/** "Декември 2026" for a moment in that month by the shop's clock. */
function monthHeading(moment) {
  const day = shopDay(moment)
  return { title: capitalized(monthName(day)), detail: day.slice(0, 4) }
}

/** "Понеделник 28.12.2026" for "2026-12-28". */
export function dayHeading(day) {
  return { title: capitalized(weekdayName(day)), detail: formatDate(day) }
}

/** The day of a booking on the dashboard. */
export function bookingHeading({ scheduledAt }) {
  return dayHeading(scheduledAt.slice(0, 10))
}

export function userHeading({ role }) {
  return { title: role === ROLES.ADMIN ? 'Администратор' : 'Механичари' }
}

export function makeHeading({ name }) {
  return { title: firstLetter(name) }
}

function phoneKind(phone) {
  if (phone.startsWith('+3897')) return 'Мобилни'
  return phone.startsWith('+389') ? 'Фиксни' : 'Странски'
}

/** A vehicle's heading, by the field its list goes by. */
export const VEHICLE_HEADINGS = {
  plate: plateHeading,
  make: (vehicle) => ({ title: vehicle.make }),
  model: (vehicle) => ({ title: firstLetter(vehicle.model) }),
  year: (vehicle) => ({ title: String(vehicle.year) }),
  owner: (vehicle) => ({ title: fullName(vehicle.owner) }),
}

/** A customer's heading, by the field the list goes by. */
export const CUSTOMER_HEADINGS = {
  lastName: (customer) => ({ title: firstLetter(customer.lastName) }),
  firstName: (customer) => ({ title: firstLetter(customer.firstName) }),
  phone: (customer) => ({ title: phoneKind(customer.phone) }),
  email: (customer) => ({ title: customer.email ? 'Со е-пошта' : 'Без е-пошта' }),
}

/** A completed job's heading, by the field the service history goes by. */
export const HISTORY_HEADINGS = {
  completedAt: (job) => monthHeading(job.completedAt),
  plate: (job) => ({ title: job.plate, detail: `${job.make} ${job.model}` }),
  make: (job) => ({ title: job.make }),
  customer: (job) => ({ title: fullName(job.customer) }),
  mechanic: (job) => ({ title: job.mechanic.name }),
}
