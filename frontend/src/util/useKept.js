import { useState } from 'react'

/**
 * The value, or the last one it had once it's gone. A dialog or panel closes with a short animation after its
 * record is cleared; this keeps the record's name on screen until then.
 */
export function useKept(value) {
  const [kept, setKept] = useState(value)
  if (value && value !== kept) {
    setKept(value)
  }
  return value ?? kept
}
