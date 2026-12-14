// Small helpers shared by the forms.

export const PASSWORD_HINT = 'Најмалку 8 знаци, со барем една буква и една цифра.'

export const USERNAME_HINT =
  'Од 3 до 30 латинични букви, цифри, точка, долна црта или цртичка. Се зачувува со мали букви.'

export const PASSWORDS_DIFFER = 'Лозинките не се совпаѓаат.'

/**
 * Splits a failed request into what the form shows: messages under the fields when the server named fields,
 * otherwise one message at the top of the form.
 */
export function toFormErrors(apiError) {
  const fieldErrors = apiError?.fieldErrors ?? {}
  return {
    fieldErrors,
    error: Object.keys(fieldErrors).length > 0 ? '' : (apiError?.message ?? ''),
  }
}

/** Keeps only the fields that have a message, so an empty object means "no errors". */
export function onlyErrors(errors) {
  return Object.fromEntries(Object.entries(errors).filter(([, message]) => Boolean(message)))
}
