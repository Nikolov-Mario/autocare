import { useEffect, useRef, useState } from 'react'

/**
 * One record for a side panel. While it's loaded again after a change (`version`), the old one stays on screen.
 * The panel is mounted anew for each record, so `id` doesn't change here.
 */
export function useRecord(findById, id, version) {
  const [record, setRecord] = useState(null)
  const [error, setError] = useState('')
  const loaded = useRef(false)

  useEffect(() => {
    let current = true
    findById(id)
      .then((response) => {
        if (!current) return
        loaded.current = true
        setRecord(response.data)
        setError('')
      })
      .catch((apiError) => {
        // A record that was on screen and is now gone was just deleted, and its panel is closing.
        const deleted = loaded.current && apiError.status === 404
        if (current && !deleted) {
          setError(apiError.message)
        }
      })
    return () => {
      current = false
    }
  }, [findById, id, version])

  return { record, error }
}
