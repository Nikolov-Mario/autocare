import { WORK_ORDER_STATUS_LABELS } from '@/constants/labels'

/** The columns of both boards, in order. */
export const BOARD_STATUSES = ['OPEN', 'IN_PROGRESS', 'WAITING_FOR_PARTS', 'COMPLETED']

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
  OPEN: 'bg-status-open',
  IN_PROGRESS: 'bg-status-in-progress',
  WAITING_FOR_PARTS: 'bg-status-waiting',
  COMPLETED: 'bg-status-completed',
  CANCELLED: 'bg-status-cancelled',
}

/** A board's column names: Завршен has only today's, which the name says. */
export function columnLabel(status) {
  return status === 'COMPLETED' ? 'Завршен денес' : WORK_ORDER_STATUS_LABELS[status]
}
