import axios from '@/custom-axios/axios'

// The admin's landing page, all of it in one answer.
const dashboardRepository = {
  find: () => axios.get('/dashboard'),
}

export default dashboardRepository
