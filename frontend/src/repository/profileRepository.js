import axios from '@/custom-axios/axios'

// My profile: the user's own password, and the admin's security questions.
const profileRepository = {
  changePassword: ({ currentPassword, newPassword }) => axios.post('/profile/password', { currentPassword, newPassword }),
  getSecurityQuestions: () => axios.get('/profile/security-questions'),
  saveSecurityQuestions: ({ currentPassword, question1Id, answer1, question2Id, answer2 }) =>
    axios.post('/profile/security-questions', { currentPassword, question1Id, answer1, question2Id, answer2 }),
}

export default profileRepository
