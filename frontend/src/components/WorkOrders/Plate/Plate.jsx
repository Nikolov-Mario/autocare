import { cn } from '@/lib/utils'

/** A plate number drawn like a plate, with its blue strip, so a car is found at a glance on the boards. */
export default function Plate({ children, className }) {
  return (
    <span
      className={cn(
        'inline-flex shrink-0 items-stretch overflow-hidden rounded-[0.25rem] border border-foreground/70 bg-card font-semibold tracking-wide whitespace-nowrap text-foreground tabular-nums',
        className,
      )}
    >
      <span aria-hidden="true" className="w-1.5 bg-primary" />
      <span className="px-1.5">{children}</span>
    </span>
  )
}
