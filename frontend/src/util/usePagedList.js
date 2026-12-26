import { useCallback, useState } from 'react'
import { useLoadedPage } from '@/util/useLoadedPage'
import { useSearchText } from '@/util/useSearchText'

/**
 * A paginated list with a search box, the "show inactive" switch and, when `sort` is given, an order to choose.
 *
 * @param find a repository function that takes {page, search, includeInactive, sort} and answers {content, page};
 *             it must be the same function on every render
 * @param sort the order to start with, {field, direction}, or nothing for a list with one fixed order
 */
export function usePagedList(find, sort = null) {
  const [query, setQuery] = useState({ search: '', includeInactive: false, sort, page: 0 })
  const setPage = useCallback((page) => setQuery((current) => ({ ...current, page })), [])
  // Every other change starts again from the first page.
  const change = useCallback((changes) => setQuery((current) => ({ ...current, ...changes, page: 0 })), [])

  const [search, setSearch] = useSearchText(
    query.search,
    useCallback((text) => change({ search: text }), [change]),
  )
  const loaded = useLoadedPage(find, query, setPage)

  return {
    ...loaded,
    // What is in the search box, and the search the records answer to once typing has stopped.
    search,
    setSearch,
    searched: query.search,
    includeInactive: query.includeInactive,
    setIncludeInactive: (includeInactive) => change({ includeInactive }),
    sort: query.sort,
    setSort: (next) => change({ sort: next }),
    setPage,
  }
}
