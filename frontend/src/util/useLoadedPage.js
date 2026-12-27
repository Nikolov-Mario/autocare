import { useEffect, useMemo, useState } from 'react'

/**
 * One page of a list from the server. It's loaded when the query changes and with `reload`; until the answer comes,
 * the old records stay on screen.
 *
 * @param find    a repository function that answers {content, page}; it must be the same function on every render
 * @param query   what `find` gets, with `page` counted from 0 and `sort` as {field, direction} or null; a new object
 *                only when something in it changes
 * @param setPage goes to another page; it must be the same function until the query changes
 */
export function useLoadedPage(find, query, setPage) {
  const [version, setVersion] = useState(0)
  const [result, setResult] = useState(null)
  const [answered, setAnswered] = useState(null)
  const [error, setError] = useState('')

  // The list is loading until the request for the current query and version has answered.
  const request = useMemo(() => ({ find, query, setPage, version }), [find, query, setPage, version])

  useEffect(() => {
    let current = true
    const { sort, page: wanted } = request.query
    request
      .find({ ...request.query, sort: sort ? `${sort.field},${sort.direction}` : undefined })
      .then((response) => {
        if (!current) return
        const { content, page } = response.data
        // The page is gone, for example after its only record was deleted: show the last one that's left.
        if (content.length === 0 && wanted > 0) {
          request.setPage(Math.max(page.totalPages - 1, 0))
          return
        }
        setResult({ records: content, page, sort })
        setError('')
      })
      .catch((apiError) => current && setError(apiError.message))
      .finally(() => current && setAnswered(request))
    return () => {
      current = false
    }
  }, [request])

  return {
    records: result?.records ?? [],
    // The order these records are in, which isn't the query's yet while the answer to it is on its way.
    recordsSort: result?.sort,
    page: result?.page,
    loading: answered !== request,
    error,
    reload: () => setVersion((count) => count + 1),
  }
}
