import axios from '@/custom-axios/axios'

// The customers screen (admin only).
const customerRepository = {
  findAll: ({ page = 0, search = '', includeInactive = false, sort } = {}) =>
    axios.get('/customers', {
      params: { page, search: search || undefined, includeInactive: includeInactive || undefined, sort },
    }),
  findById: (id) => axios.get(`/customers/${id}`),
  add: (customer) => axios.post('/customers/add', customer),
  edit: (id, customer) => axios.put(`/customers/edit/${id}`, customer),
  remove: (id) => axios.delete(`/customers/delete/${id}`),
  deactivate: (id) => axios.post(`/customers/${id}/deactivate`),
  reactivate: (id) => axios.post(`/customers/${id}/reactivate`),
}

export default customerRepository
