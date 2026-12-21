import { useCallback } from 'react'
import { useSearchParams } from 'react-router'

/**
 * One value kept in the address, such as "?mechanic=2", so it's still there after opening another page and pressing
 * Back. Changing it doesn't add an entry to the history, so Back leaves the page instead of undoing the change.
 *
 * @returns the value, an empty string when it isn't there, and a function that sets it or, with an empty one, removes it
 */
export function useAddressParam(name) {
  const [params, setParams] = useSearchParams()

  const setValue = useCallback(
    (value) =>
      setParams(
        (current) => {
          const next = new URLSearchParams(current)
          if (value) {
            next.set(name, value)
          } else {
            next.delete(name)
          }
          return next
        },
        { replace: true },
      ),
    [name, setParams],
  )

  return [params.get(name) ?? '', setValue]
}
