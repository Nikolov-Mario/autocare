import axios from '@/custom-axios/axios'

// The users screen, and the people a work order can be given to (admin only).
const userRepository = {
  findAll: ({ page = 0, search = '' } = {}) => axios.get('/users', { params: { page, search: search || undefined } }),
  findAssignable: () => axios.get('/users/assignable'),
  add: ({ name, username, password }) => axios.post('/users/add', { name, username, password }),
  edit: (id, { name, username }) => axios.put(`/users/edit/${id}`, { name, username }),
  resetPassword: (id, newPassword) => axios.post(`/users/${id}/password`, { newPassword }),
  deactivate: (id) => axios.post(`/users/${id}/deactivate`),
  reactivate: (id) => axios.post(`/users/${id}/reactivate`),
}

export default userRepository
