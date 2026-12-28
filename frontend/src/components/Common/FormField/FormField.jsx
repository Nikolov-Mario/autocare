import { cloneElement } from 'react'
import { Label } from '@/components/ui/label'

/**
 * A label, a field, an optional hint and the field's error message, linked for screen readers.
 * `children` is either the field itself (it gets the id and the aria attributes) or a function that
 * receives them, for fields such as Select whose focusable part sits inside.
 */
export default function FormField({ id, label, error, hint, labelAside, children }) {
  const describedBy = [error && `${id}-error`, hint && `${id}-hint`].filter(Boolean).join(' ') || undefined
  const fieldProps = { id, 'aria-invalid': Boolean(error), 'aria-describedby': describedBy }

  return (
    <div className="grid grid-cols-[minmax(0,1fr)] gap-2">
      <div className="flex items-baseline justify-between gap-3">
        <Label htmlFor={id}>{label}</Label>
        {labelAside}
      </div>
      {typeof children === 'function' ? children(fieldProps) : cloneElement(children, fieldProps)}
      {hint && !error && (
        <p id={`${id}-hint`} className="text-xs text-muted-foreground">
          {hint}
        </p>
      )}
      {error && (
        <p id={`${id}-error`} className="text-sm text-destructive">
          {error}
        </p>
      )}
    </div>
  )
}
