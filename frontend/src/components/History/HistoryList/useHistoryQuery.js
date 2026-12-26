import { useCallback, useMemo } from 'react'
import { useSearchParams } from 'react-router'
import { isDay } from '@/util/dates'

/** The fields the server sorts by. */
export const SORT_OPTIONS = [
  { field: 'completedAt', label: 'Датум' },
  { field: 'plate', label: 'Табличка' },
  { field: 'make', label: 'Марка' },
  { field: 'customer', label: 'Клиент' },
  { field: 'mechanic', label: 'Механичар' },
]
const NEWEST_FIRST = { field: 'completedAt', direction: 'desc' }

/**
 * What the global history shows, all of it in the address, so it's still there after opening a job and pressing Back:
 * "?from=2026-01-01&to=2026-12-31&mechanic=5&make=3&search=плочки&sort=plate,asc&page=2". What isn't chosen isn't there.
 * A change replaces the address, so Back leaves the list instead of undoing it.
 *
 * @returns `query`: {from, to, mechanicId, makeId, search, sort, page}, with `page` counted from 0; `change`: changes
 *          some of it and starts again from the first page; `setPage`: goes to another page
 */
export function useHistoryQuery() {
  const [params, setParams] = useSearchParams()
  const query = useMemo(() => readQuery(params), [params])

  const setPage = useCallback(
    (page) => setParams(toParams({ ...query, page }), { replace: true }),
    [query, setParams],
  )
  const change = useCallback(
    (changes) => setParams(toParams({ ...query, ...changes, page: 0 }), { replace: true }),
    [query, setParams],
  )

  return { query, change, setPage }
}

/** An address can be typed or cut off, so a value that makes no sense counts as not chosen. */
function readQuery(params) {
  const read = (name, isValid) => {
    const value = params.get(name) ?? ''
    return isValid(value) ? value : ''
  }
  const isNumber = (text) => /^[1-9]\d{0,8}$/.test(text)
  const [field, direction] = (params.get('sort') ?? '').split(',')
  const canSort = SORT_OPTIONS.some((option) => option.field === field) && ['asc', 'desc'].includes(direction)

  return {
    from: read('from', isDay),
    to: read('to', isDay),
    mechanicId: read('mechanic', isNumber),
    makeId: read('make', isNumber),
    search: (params.get('search') ?? '').trim(),
    sort: canSort ? { field, direction } : NEWEST_FIRST,
    page: Number(read('page', isNumber) || 1) - 1,
  }
}

function toParams({ from, to, mechanicId, makeId, search, sort, page }) {
  const isDefaultSort = sort.field === NEWEST_FIRST.field && sort.direction === NEWEST_FIRST.direction
  const values = {
    from,
    to,
    mechanic: mechanicId,
    make: makeId,
    search,
    sort: isDefaultSort ? '' : `${sort.field},${sort.direction}`,
    page: page > 0 ? String(page + 1) : '',
  }
  return Object.fromEntries(Object.entries(values).filter(([, value]) => value))
}
