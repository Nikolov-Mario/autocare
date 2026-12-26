import { useEffect, useMemo, useState } from 'react'

/**
 * What one request answers. It's loaded when the page opens and with `reload`, but never by itself, like the boards.
 *
 * @param find answers with {data}; it must be the same function on every render
 * @returns `data` is null until the first answer, and the old one stays while it's loaded again
 */
export function useLoaded(find) {
  const [version, setVersion] = useState(0)
  const [data, setData] = useState(null)
  const [answered, setAnswered] = useState(null)
  const [error, setError] = useState('')
  const request = useMemo(() => ({ find, version }), [find, version])

  useEffect(() => {
    let current = true
    request
      .find()
      .then((response) => {
        if (!current) return
        setData(response.data)
        setError('')
      })
      .catch((apiError) => current && setError(apiError.message))
      .finally(() => current && setAnswered(request))
    return () => {
      current = false
    }
  }, [request])

  return { data, loading: answered !== request, error, reload: () => setVersion((count) => count + 1) }
}
