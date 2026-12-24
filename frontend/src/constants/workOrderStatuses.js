import { WORK_ORDER_STATUS_LABELS } from '@/constants/labels'

/** The columns of the admin's board, in order. */
export const BOARD_STATUSES = ['OPEN', 'IN_PROGRESS', 'WAITING_FOR_PARTS', 'COMPLETED']

/** A mechanic's board also has the bookings given to them, which only the admin can change. */
export const MY_BOARD_STATUSES = ['BOOKED', ...BOARD_STATUSES]

/** The statuses in which a work order can be edited, assigned and cancelled. */
export const UNFINISHED_STATUSES = ['OPEN', 'IN_PROGRESS', 'WAITING_FOR_PARTS']

/**
 * The moves offered as buttons for a work order in each status, to the admin and to its mechanic. The last one is
 * the way forward. The server has the rules and refuses anything else; cancelling and reopening are only on the
 * work order's page.
 */
export const STATUS_MOVES = {
  OPEN: [{ status: 'IN_PROGRESS', label: 'Започни' }],
  IN_PROGRESS: [
    { status: 'WAITING_FOR_PARTS', label: 'Чека делови' },
    { status: 'COMPLETED', label: 'Заврши' },
  ],
  WAITING_FOR_PARTS: [{ status: 'IN_PROGRESS', label: 'Продолжи' }],
}

/** The colour of each status, as a background class; the colours are in index.css. */
export const STATUS_COLORS = {
  BOOKED: 'bg-status-booked',
  OPEN: 'bg-status-open',
  IN_PROGRESS: 'bg-status-in-progress',
  WAITING_FOR_PARTS: 'bg-status-waiting',
  COMPLETED: 'bg-status-completed',
  CANCELLED: 'bg-status-cancelled',
  NO_SHOW: 'bg-status-no-show',
}

/** The same colour as a CSS value, for the week calendar, which mixes its own shades from it. */
export function statusColor(status) {
  return `var(--${STATUS_COLORS[status].replace('bg-', '')})`
}

// Завршен has only today's work orders, and the bookings are the ones still to come.
const COLUMN_LABELS = { BOOKED: 'Претстојни', COMPLETED: 'Завршен денес' }

export function columnLabel(status) {
  return COLUMN_LABELS[status] ?? WORK_ORDER_STATUS_LABELS[status]
}
