import { useNavigate } from 'react-router'
import { TableRow } from '@/components/ui/table'
import { cn } from '@/lib/utils'

/**
 * A list row that opens another page. A click anywhere in it does that; a link to the same page in one of its cells
 * makes it reachable with the keyboard, and with Ctrl opens it in a new tab.
 */
export default function LinkRow({ to, state, className, children }) {
  const navigate = useNavigate()

  const handleClick = (event) => {
    if (!event.target.closest('a')) {
      navigate(to, { state })
    }
  }

  return (
    <TableRow onClick={handleClick} className={cn('cursor-pointer', className)}>
      {children}
    </TableRow>
  )
}
