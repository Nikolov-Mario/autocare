import { useId } from 'react'
import { cn } from '@/lib/utils'

/**
 * Rows that belong together under one heading. The heading is next to them from lg, and above them on tablets and
 * phones. `detail` is a second, smaller line, such as a town's plate code. `inline` puts short records next to each
 * other, each in a box of its own, instead of in rows.
 */
export default function ListGroup({ title, detail, inline, children }) {
  const id = useId()

  return (
    <section
      aria-labelledby={id}
      className="grid items-start gap-x-6 gap-y-1.5 lg:grid-cols-[9.25rem_minmax(0,1fr)]"
    >
      <h2
        id={id}
        className={cn(
          'flex flex-wrap items-baseline gap-x-2 leading-tight font-semibold wrap-anywhere lg:block',
          // A letter is what the eye looks for down the page, so it's bigger than a name.
          title.length === 1 ? 'text-2xl lg:pt-2.5' : 'text-base lg:pt-4',
          // The boxes are lower than the rows.
          inline && 'lg:pt-1.5',
        )}
      >
        {title}
        {detail && <span className="text-xs font-normal text-muted-foreground lg:block"> {detail}</span>}
      </h2>
      <ul className={inline ? 'flex flex-wrap gap-2' : 'divide-y overflow-hidden rounded-lg border bg-card'}>
        {children}
      </ul>
    </section>
  )
}
