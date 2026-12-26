import axios from '@/custom-axios/axios'

// The users screen, and the people the work orders and the service history name (admin only).
const userRepository = {
  findAll: ({ page = 0, search = '' } = {}) => axios.get('/users', { params: { page, search: search || undefined } }),
  findAssignable: () => axios.get('/users/assignable'),
  // Everyone with an account, {id, name, active}: the admin, the active mechanics, then the deactivated ones.
  findStaff: () => axios.get('/users/staff'),
  add: ({ name, username, password }) => axios.post('/users/add', { name, username, password }),
  edit: (id, { name, username }) => axios.put(`/users/edit/${id}`, { name, username }),
  resetPassword: (id, newPassword) => axios.post(`/users/${id}/password`, { newPassword }),
  deactivate: (id) => axios.post(`/users/${id}/deactivate`),
  reactivate: (id) => axios.post(`/users/${id}/reactivate`),
}

export default userRepository
