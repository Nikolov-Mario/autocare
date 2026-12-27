import { cn } from '@/lib/utils'

/**
 * One record in a ListGroup. `children` are its parts, one below the other on phones; `className` puts them in columns
 * where there's room. A RowLink among them covers the whole row, except the `menu` at its end.
 */
export default function ListRow({ menu, className, children }) {
  return (
    <li className="relative flex items-start gap-2 py-2.5 pr-2.5 pl-4 text-sm transition-colors hover:bg-muted/50 has-aria-expanded:bg-muted/50">
      <div className={cn('grid min-h-9 min-w-0 flex-1 items-center gap-x-5 gap-y-1', className)}>{children}</div>
      {menu && <div className="relative flex h-9 items-center">{menu}</div>}
    </li>
  )
}
