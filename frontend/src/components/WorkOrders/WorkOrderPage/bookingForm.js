// A booking's form: the day, the time and the reason, as typed, and what the API gets from it.

import { readTime } from '@/util/dates'
import { onlyErrors } from '@/util/forms'

/** The form as the booking was loaded. */
export function toForm(workOrder) {
  return {
    date: workOrder.scheduledAt.slice(0, 10),
    time: workOrder.scheduledAt.slice(11, 16),
    reason: workOrder.reason,
  }
}

/** Whether the form differs from how it was loaded. "9:00" is the same time as "09:00". */
export function isChanged(form, loaded) {
  return (
    form.date !== loaded.date ||
    (readTime(form.time) ?? form.time) !== loaded.time ||
    form.reason !== loaded.reason
  )
}

/**
 * What the API gets, and the messages for what's missing or isn't a time. The server checks everything else.
 * @returns {{values, errors}}
 */
export function readForm(form) {
  const time = readTime(form.time)
  return {
    errors: onlyErrors({
      date: !form.date && 'Изберете датум.',
      time: !time && 'Внесете време, на пр. 09:00.',
      reason: !form.reason.trim() && 'Внесете причина за доаѓањето.',
    }),
    values: { scheduledAt: `${form.date}T${time}`, reason: form.reason },
  }
}
