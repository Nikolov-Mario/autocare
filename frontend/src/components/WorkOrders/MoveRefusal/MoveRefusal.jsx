import { Link } from 'react-router'
import StickyMessage from '@/components/Common/StickyMessage/StickyMessage'

// What's missing is filled in on the work order's page, so these refusals link to it.
const FIXED_ON_PAGE = ['WORK_DONE_REQUIRED', 'MECHANIC_REQUIRED']

/** Why a card went back to its column: the plate and the server's message. */
export default function MoveRefusal({ refusal }) {
  return (
    <StickyMessage>
      {refusal && (
        <>
          <span className="font-semibold">{refusal.card.plate}:</span> {refusal.text}{' '}
          {FIXED_ON_PAGE.includes(refusal.code) && (
            <Link to={`/work-orders/${refusal.card.id}`} state={{ fromBoard: true }} className="font-medium text-primary">
              Отвори го налогот
            </Link>
          )}
        </>
      )}
    </StickyMessage>
  )
}
