import { Link } from 'react-router'
import { cn } from '@/lib/utils'

/**
 * The link of a ListRow, or of another box that is `relative`. It covers the whole row, so a click anywhere in the row
 * follows it, and the keyboard and Ctrl+click work as on any link.
 */
export default function RowLink({ className, ...props }) {
  return (
    <Link
      className={cn(
        'font-medium outline-none after:absolute after:inset-0 focus-visible:after:ring-3 focus-visible:after:ring-ring/50 focus-visible:after:ring-inset',
        className,
      )}
      {...props}
    />
  )
}
