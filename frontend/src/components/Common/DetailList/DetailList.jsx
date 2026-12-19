/** A record's fields in its side panel: `items` are {label, value}; an empty value shows as a dash. */
export default function DetailList({ items }) {
  return (
    <dl className="grid gap-x-4 gap-y-3 sm:grid-cols-[9rem_minmax(0,1fr)]">
      {items.map(({ label, value }) => (
        <div key={label} className="grid gap-0.5 sm:contents">
          <dt className="text-muted-foreground">{label}</dt>
          <dd className="break-words whitespace-pre-line">{value || '—'}</dd>
        </div>
      ))}
    </dl>
  )
}
