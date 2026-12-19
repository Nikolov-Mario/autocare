import { EllipsisVertical } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { DropdownMenu, DropdownMenuContent, DropdownMenuTrigger } from '@/components/ui/dropdown-menu'
import { TableCell } from '@/components/ui/table'

/** The last cell of a list row: the ⋮ menu with the row's actions. `name` is read out by screen readers. */
export default function RowMenu({ name, children }) {
  return (
    // A click on the menu must not also open the row's panel.
    <TableCell className="w-12 pr-3 text-right align-top lg:align-middle" onClick={(event) => event.stopPropagation()}>
      <DropdownMenu>
        <DropdownMenuTrigger asChild>
          <Button variant="ghost" size="icon-sm">
            <EllipsisVertical aria-hidden="true" />
            <span className="sr-only">Дејства за {name}</span>
          </Button>
        </DropdownMenuTrigger>
        <DropdownMenuContent align="end" className="w-auto min-w-48">
          {children}
        </DropdownMenuContent>
      </DropdownMenu>
    </TableCell>
  )
}
