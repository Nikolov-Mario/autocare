// The work order's form: work done, parts, mileage and notes, all as typed text, and what the API gets from it.

let newParts = 0

/** An empty line for a new part. The key only tells the lines apart on the screen. */
export function newPart() {
  newParts += 1
  return { key: `new-${newParts}`, id: null, name: '', quantity: '' }
}

/** The form as the work order was loaded. A quantity is shown with a decimal comma: 4.5 → "4,5". */
export function toForm(workOrder) {
  return {
    workDone: workOrder.workDone ?? '',
    mileage: workOrder.mileageAtIntake === null ? '' : String(workOrder.mileageAtIntake),
    internalNotes: workOrder.internalNotes ?? '',
    parts: workOrder.parts.map((part) => ({
      key: `saved-${part.id}`,
      id: part.id,
      name: part.name,
      quantity: formatQuantity(part.quantity),
    })),
  }
}

export function formatQuantity(quantity) {
  return String(quantity).replace('.', ',')
}

/** The typed mileage as a number, null when it's empty, or undefined when it isn't a whole number. */
export function readMileage(text) {
  const digits = text.replace(/\s/g, '')
  if (digits === '') {
    return null
  }
  return /^-?\d+$/.test(digits) ? Number(digits) : undefined
}

/** The same for a quantity, which can have decimals after a comma or a dot. */
function readQuantity(text) {
  const number = text.trim().replace(',', '.')
  if (number === '') {
    return null
  }
  return /^-?\d+(\.\d+)?$/.test(number) ? Number(number) : undefined
}

/** A new line nobody has typed in isn't sent, and isn't a change. */
function filledParts(form) {
  return form.parts.filter((part) => part.id !== null || part.name.trim() || part.quantity.trim())
}

/** Whether the form differs from how it was loaded. */
export function isChanged(form, loaded) {
  const content = ({ workDone, mileage, internalNotes, parts }) =>
    JSON.stringify([
      workDone,
      mileage,
      internalNotes,
      filledParts({ parts }).map(({ id, name, quantity }) => [id, name, quantity]),
    ])
  return content(form) !== content(loaded)
}

/**
 * What the API gets, and the messages for what can't be read as a number. The server checks everything else.
 * @returns {{values, errors}}
 */
export function readForm(form) {
  const parts = filledParts(form)
  const mileageAtIntake = readMileage(form.mileage)
  const errors = {}

  if (mileageAtIntake === undefined) {
    errors.mileageAtIntake = 'Внесете цел број, без точки и запирки, на пр. 152300.'
  }
  const quantities = parts.map((part) => {
    const quantity = readQuantity(part.quantity)
    if (quantity === undefined) {
      errors[partField(part, 'quantity')] = 'Внесете број, на пр. 4 или 4,5.'
    }
    return quantity
  })

  return {
    errors,
    values: {
      mileageAtIntake,
      workDone: form.workDone,
      internalNotes: form.internalNotes,
      parts: parts.map(({ id, name }, index) => ({ id, name, quantity: quantities[index] })),
    },
  }
}

/** The key of a part line's message among the field errors. */
export function partField(part, field) {
  return `${part.key}.${field}`
}

/** The API names a part by its place in the sent list, "parts[0].quantity"; the screen by its line. */
export function toLineErrors(fieldErrors, form) {
  const parts = filledParts(form)
  return Object.fromEntries(
    Object.entries(fieldErrors).map(([field, message]) => {
      const match = /^parts\[(\d+)]\.(\w+)$/.exec(field)
      return [match ? partField(parts[Number(match[1])], match[2]) : field, message]
    }),
  )
}
