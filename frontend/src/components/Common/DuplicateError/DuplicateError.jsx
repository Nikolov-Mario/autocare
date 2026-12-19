import { useState } from 'react'
import ConfirmDialog from '@/components/Common/ConfirmDialog/ConfirmDialog'

/**
 * The message under a field whose value another record already has, with a way to that record: a link that opens
 * it, or, when it's inactive, an offer to reactivate it, which asks first. Either way the form is closed and what
 * was typed is dropped.
 *
 * @param onOpen       opens the existing record
 * @param onReactivate reactivates it and then opens it; returns a promise
 */
export default function DuplicateError({ message, inactive, name, openLabel, description, onOpen, onReactivate }) {
  const [asking, setAsking] = useState(null)

  const ask = () =>
    setAsking({
      title: `Да се активира ${name}?`,
      description,
      confirmLabel: 'Активирај',
      savingLabel: 'Се активира…',
      run: onReactivate,
    })

  return (
    <>
      {message}{' '}
      <button
        type="button"
        onClick={inactive ? ask : onOpen}
        className="rounded-sm font-medium text-primary underline underline-offset-3 outline-none hover:no-underline focus-visible:ring-3 focus-visible:ring-ring/50"
      >
        {inactive ? 'Активирај го повторно' : openLabel}
      </button>
      {inactive && <ConfirmDialog action={asking} onClose={() => setAsking(null)} />}
    </>
  )
}
