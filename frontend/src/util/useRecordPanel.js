import { useMemo } from 'react'
import { useLocation, useNavigate, useSearchParams } from 'react-router'

// What the panel can show, by its name in the address.
const TYPES = ['customer', 'vehicle']

/**
 * The side panel over any page, with one customer or vehicle in it. It's kept in the page's own address
 * ("/work-orders/5?vehicle=7"), so refresh keeps it open and other screens can link to it. A link in the panel shows
 * another record in its place: Back returns to the one before, and closing the panel leaves the page as it was.
 *
 * @returns `record`: {type, id}, or null while the panel is closed; `linkTo`: what a <Link> to a record needs;
 *          `open`: does the same without a link; `close`: closes the panel; `goBack`: returns to the record before this
 *          one, or closes the panel when there's none
 */
export function useRecordPanel() {
  const [params] = useSearchParams()
  const location = useLocation()
  const navigate = useNavigate()

  const type = TYPES.find((name) => /^\d+$/.test(params.get(name) ?? '')) ?? null
  const id = type && Number(params.get(type))
  const record = useMemo(() => (type ? { type, id } : null), [type, id])

  // How many steps back in the browser's history the page without the panel is. Nothing when a copied link opened it.
  const { panelDepth, ...pageState } = location.state ?? {}

  const addressOf = (shown) => {
    const next = new URLSearchParams(params)
    TYPES.forEach((name) => next.delete(name))
    if (shown) {
      next.set(shown.type, shown.id)
    }
    return { search: next.toString() && `?${next}` }
  }

  const linkTo = (nextType, nextId) => ({
    to: addressOf({ type: nextType, id: nextId }),
    state: { ...pageState, panelDepth: record ? panelDepth && panelDepth + 1 : 1 },
  })

  const open = (nextType, nextId) => {
    if (nextType !== type || nextId !== id) {
      const { to, state } = linkTo(nextType, nextId)
      navigate(to, { state })
    }
  }

  const leave = (steps) => {
    if (panelDepth) {
      // The page without the panel is already in the history; going back avoids a second copy of it.
      navigate(-steps)
    } else {
      navigate(addressOf(null), { replace: true, state: pageState })
    }
  }

  return { record, linkTo, open, close: () => leave(panelDepth), goBack: () => leave(1) }
}
