import axios from '@/custom-axios/axios'

// The car make catalog. Reading it is open to every user; changing it is admin only.
const makeRepository = {
  findAll: () => axios.get('/makes'),
  add: ({ name }) => axios.post('/makes/add', { name }),
  edit: (id, { name }) => axios.put(`/makes/edit/${id}`, { name }),
  remove: (id) => axios.delete(`/makes/delete/${id}`),
}

export default makeRepository
