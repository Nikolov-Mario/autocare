import axios from 'axios'

// Every request goes to /api on the same origin. In development the Vite dev server forwards it
// to the backend, so the session cookie and the CSRF cookie work without any cross-origin setup.
const instance = axios.create({
  baseURL: '/api',
  // The backend puts the CSRF token in this cookie; axios copies it into this header.
  xsrfCookieName: 'XSRF-TOKEN',
  xsrfHeaderName: 'X-XSRF-TOKEN',
})

const SERVER_UNAVAILABLE = 'Серверот не е достапен. Проверете дали е стартуван и обидете се повторно.'
const UNEXPECTED_ERROR = 'Настана неочекувана грешка. Обидете се повторно.'

let onUnauthorized = null
let onSecurityQuestionsRequired = null

/** Called when a request comes back 401, meaning the login has ended (logout, idle timeout, deactivation). */
export function setUnauthorizedHandler(handler) {
  onUnauthorized = handler
}

/**
 * Called when a request comes back 403 SECURITY_QUESTIONS_REQUIRED: the admin has no security questions
 * (for example after the command-line reset), so the app must show the setup screen.
 */
export function setSecurityQuestionsRequiredHandler(handler) {
  onSecurityQuestionsRequired = handler
}

/**
 * Turns any failed request into {status, code, message, fieldErrors, details}.
 * The backend already answers in that shape; this fills it in when the backend can't be reached.
 */
function toApiError(error) {
  const response = error.response
  const data = response && typeof response.data === 'object' && response.data !== null ? response.data : {}

  // No answer at all, or the dev server's own 5xx when the backend is down.
  if (!response || (response.status >= 500 && !data.code)) {
    return { status: response?.status ?? 0, code: 'SERVER_UNAVAILABLE', message: SERVER_UNAVAILABLE, fieldErrors: {}, details: {} }
  }

  return {
    status: response.status,
    code: data.code ?? 'UNEXPECTED_ERROR',
    message: data.message ?? UNEXPECTED_ERROR,
    fieldErrors: data.fieldErrors ?? {},
    details: data.details ?? {},
  }
}

instance.interceptors.response.use(
  (response) => response,
  (error) => {
    const apiError = toApiError(error)
    // A wrong password on the login form is also a 401, but that one is shown on the form.
    if (apiError.status === 401 && error.config?.url !== '/auth/login') {
      onUnauthorized?.()
    }
    if (apiError.code === 'SECURITY_QUESTIONS_REQUIRED') {
      onSecurityQuestionsRequired?.()
    }
    return Promise.reject(apiError)
  },
)

export default instance
