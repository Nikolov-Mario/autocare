import axios from '@/custom-axios/axios'

// Vehicles: everything is admin only, except the plate lookup and what's opened from it, which mechanics use too.
const vehicleRepository = {
  findAll: ({ page = 0, search = '', includeInactive = false, sort } = {}) =>
    axios.get('/vehicles', {
      params: { page, search: search || undefined, includeInactive: includeInactive || undefined, sort },
    }),
  // No owner and no notes in the answer, and always sorted by plate.
  lookup: ({ page = 0, search = '', includeInactive = false } = {}) =>
    axios.get('/vehicles/lookup', {
      params: { page, plate: search || undefined, includeInactive: includeInactive || undefined },
    }),
  // One vehicle with the lookup's fields, and its completed visits without the customers.
  lookupById: (id) => axios.get(`/vehicles/lookup/${id}`),
  lookupHistory: (id, { page = 0 } = {}) => axios.get(`/vehicles/lookup/${id}/history`, { params: { page } }),
  // Only vehicles that can come in: active, of an active customer. Always sorted by plate.
  findForWorkOrder: ({ page = 0, search = '' } = {}) =>
    axios.get('/vehicles/for-work-order', { params: { page, search: search || undefined } }),
  findById: (id) => axios.get(`/vehicles/${id}`),
  // The completed visits, the last one first, each with the customer it was done for.
  findHistory: (id, { page = 0 } = {}) => axios.get(`/vehicles/${id}/history`, { params: { page } }),
  add: (vehicle) => axios.post('/vehicles/add', vehicle),
  edit: (id, vehicle) => axios.put(`/vehicles/edit/${id}`, vehicle),
  changeOwner: (id, ownerId) => axios.post(`/vehicles/${id}/change-owner`, { ownerId }),
  remove: (id) => axios.delete(`/vehicles/delete/${id}`),
  deactivate: (id) => axios.post(`/vehicles/${id}/deactivate`),
  reactivate: (id) => axios.post(`/vehicles/${id}/reactivate`),
}

export default vehicleRepository
