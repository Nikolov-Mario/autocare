import { formatQuantity } from '@/util/format'

/** The parts used on a finished work order, with their quantities. */
export default function PartList({ parts }) {
  return (
    <ul className="grid gap-1">
      {parts.map((part) => (
        <li key={part.id} className="flex justify-between gap-4">
          <span className="wrap-anywhere">{part.name}</span>
          <span className="tabular-nums">{formatQuantity(part.quantity)}</span>
        </li>
      ))}
    </ul>
  )
}
