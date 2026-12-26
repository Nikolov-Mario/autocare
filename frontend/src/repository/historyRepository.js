import axios from '@/custom-axios/axios'

// The service history of the whole shop (admin only). One vehicle's history is in vehicleRepository.
const historyRepository = {
  // `from` and `to` are days like "2026-12-28", both included. Every filter can be left out.
  findAll: ({ from, to, mechanicId, makeId, search, page = 0, sort } = {}) =>
    axios.get('/history', {
      params: {
        from: from || undefined,
        to: to || undefined,
        mechanicId: mechanicId || undefined,
        makeId: makeId || undefined,
        search: search || undefined,
        page,
        sort,
      },
    }),
}

export default historyRepository
