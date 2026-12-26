import { useLocation, useNavigate, useSearchParams } from 'react-router'

/** The address of a customer's side panel, over the customers list. */
export const customerPanelPath = (id) => `/customers?customer=${id}`

/** The address of a vehicle's side panel, over the vehicles list or, for a mechanic, the plate lookup. */
export const vehiclePanelPath = (id) => `/vehicles?vehicle=${id}`

/**
 * The side panel over a list, kept in the address ("?customer=12"), so Back closes it, refresh keeps it open and
 * other screens can link to it.
 *
 * @param param the record's name in the address, "customer" or "vehicle"
 */
export function useRecordPanel(param) {
  const [params] = useSearchParams()
  const location = useLocation()
  const navigate = useNavigate()

  const value = params.get(param) ?? ''
  const id = /^\d+$/.test(value) ? Number(value) : null

  const open = (recordId) => {
    if (recordId !== id) {
      navigate({ search: `?${param}=${recordId}` }, { state: { openedFromList: id === null } })
    }
  }

  const close = () => {
    if (location.state?.openedFromList) {
      // The bare list is the entry before this one; going back avoids a second copy of it in the history.
      navigate(-1)
    } else {
      navigate({ search: '' }, { replace: true })
    }
  }

  return { id, open, close }
}
