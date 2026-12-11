import axios from '@/custom-axios/axios'

const authRepository = {
  login: (username, password) => axios.post('/auth/login', { username, password }),
  logout: () => axios.post('/auth/logout'),
  me: () => axios.get('/auth/me'),
}

export default authRepository
