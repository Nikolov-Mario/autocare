import axios from '@/custom-axios/axios'

const authRepository = {
  login: (username, password) => axios.post('/auth/login', { username, password }),
  logout: () => axios.post('/auth/logout'),
  me: () => axios.get('/auth/me'),
  // "Forgot password?" on the login page, without a login.
  recoveryQuestions: (username) => axios.post('/auth/recovery/questions', { username }),
  recoveryReset: ({ username, answer1, answer2, newPassword }) =>
    axios.post('/auth/recovery/reset', { username, answer1, answer2, newPassword }),
}

export default authRepository
