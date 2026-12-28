import { cn } from '@/lib/utils'

/** A record's fields: `items` are {label, value}; an empty value shows as a dash. */
export default function DetailList({ items, className }) {
  return (
    <dl className={cn('grid gap-x-4 gap-y-3 sm:grid-cols-[9rem_minmax(0,1fr)]', className)}>
      {items.map(({ label, value }) => (
        <div key={label} className="grid gap-0.5 sm:contents">
          <dt className="text-muted-foreground">{label}</dt>
          <dd className="wrap-anywhere whitespace-pre-line">{value || '—'}</dd>
        </div>
      ))}
    </dl>
  )
}
