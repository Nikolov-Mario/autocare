import axios from '@/custom-axios/axios'

// Work orders: the bookings and the jobs in the shop. The admin's board, new walk-ins, everything about bookings and
// assigning are admin only; the rest is also for the mechanic the work order is assigned to.
const workOrderRepository = {
  // Everyone's cards. `mechanicId` or `unassigned` narrows them, and so does `plate`, part of the plate.
  findBoard: ({ mechanicId, unassigned, plate } = {}) =>
    axios.get('/work-orders/board', {
      params: { mechanicId, unassigned: unassigned || undefined, search: plate || undefined },
    }),
  // The logged-in user's own cards.
  findMine: () => axios.get('/work-orders/mine'),
  findById: (id) => axios.get(`/work-orders/${id}`),
  add: ({ vehicleId, reason, mechanicId }) => axios.post('/work-orders/add', { vehicleId, reason, mechanicId }),
  // Everything booked for the week of `day`, a day like "2026-12-28", whatever has become of it.
  findBookings: (day) => axios.get('/work-orders/bookings', { params: { week: day } }),
  // `scheduledAt` is by the shop's clock, without a time zone: "2026-12-28T09:00".
  addBooking: ({ vehicleId, scheduledAt, reason, mechanicId }) =>
    axios.post('/work-orders/bookings/add', { vehicleId, scheduledAt, reason, mechanicId }),
  editBooking: (id, { scheduledAt, reason }) => axios.put(`/work-orders/bookings/edit/${id}`, { scheduledAt, reason }),
  // `editVersion` is the one the page was loaded with; the save is refused if someone has saved since.
  edit: (id, { editVersion, mileageAtIntake, workDone, internalNotes, parts }) =>
    axios.put(`/work-orders/edit/${id}`, { editVersion, mileageAtIntake, workDone, internalNotes, parts }),
  // Without a mechanic (null), nobody is assigned any more.
  assign: (id, mechanicId) => axios.post(`/work-orders/${id}/assign`, { mechanicId }),
  // `fromStatus` is the status on the screen; the move is refused if it's another one by now.
  changeStatus: (id, fromStatus, status) => axios.post(`/work-orders/${id}/status`, { fromStatus, status }),
}

export default workOrderRepository
