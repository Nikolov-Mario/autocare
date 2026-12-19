import { useEffect, useState } from 'react'

const SEARCH_DELAY_MS = 300

/**
 * A paginated list with a search box, the "show inactive" switch and, when `sort` is given, an order to choose.
 *
 * @param find a repository function that takes {page, search, includeInactive, sort} and answers {content, page};
 *             it must be the same function on every render
 * @param sort the order to start with, {field, direction}, or nothing for a list with one fixed order
 */
export function usePagedList(find, sort = null) {
  const [search, setSearch] = useState('')
  const [query, setQuery] = useState({ search: '', includeInactive: false, sort, page: 0 })
  const [version, setVersion] = useState(0)
  const [result, setResult] = useState(null)
  const [answered, setAnswered] = useState(null)
  const [error, setError] = useState('')

  // Waits until typing stops before searching, and starts again from the first page.
  useEffect(() => {
    const timer = setTimeout(() => {
      setQuery((current) => (current.search === search.trim() ? current : { ...current, search: search.trim(), page: 0 }))
    }, SEARCH_DELAY_MS)
    return () => clearTimeout(timer)
  }, [search])

  // The list is loading until the request for the current query and version has answered.
  const request = JSON.stringify([query, version])
  const loading = answered !== request

  useEffect(() => {
    let current = true
    find({ ...query, sort: query.sort ? `${query.sort.field},${query.sort.direction}` : undefined })
      .then((response) => {
        if (!current) return
        const { content, page } = response.data
        // The page is gone, for example after its only record was deleted: show the last one that's left.
        if (content.length === 0 && query.page > 0) {
          setQuery((latest) => ({ ...latest, page: Math.max(page.totalPages - 1, 0) }))
          return
        }
        setResult(response.data)
        setError('')
      })
      .catch((apiError) => current && setError(apiError.message))
      .finally(() => current && setAnswered(request))
    return () => {
      current = false
    }
  }, [find, query, request])

  return {
    records: result?.content ?? [],
    page: result?.page,
    loading,
    error,
    // What is in the search box, and the search the records answer to once typing has stopped.
    search,
    setSearch,
    searched: query.search,
    includeInactive: query.includeInactive,
    setIncludeInactive: (includeInactive) => setQuery((current) => ({ ...current, includeInactive, page: 0 })),
    sort: query.sort,
    setSort: (next) => setQuery((current) => ({ ...current, sort: next, page: 0 })),
    setPage: (page) => setQuery((current) => ({ ...current, page })),
    // Changes after every reload, so an open panel knows to load its record again.
    version,
    reload: () => setVersion((count) => count + 1),
  }
}
