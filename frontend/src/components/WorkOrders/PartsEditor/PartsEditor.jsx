import { useId, useRef } from 'react'
import { Plus, X } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { newPart, partField } from '@/components/WorkOrders/WorkOrderPage/workOrderForm'

/** The parts used on a work order, one line each: a name and a quantity. They're saved with the rest of the form. */
export default function PartsEditor({ parts, errors, onChange }) {
  const id = useId()
  const container = useRef(null)

  const change = (key, field, value) =>
    onChange(
      parts.map((part) => (part.key === key ? { ...part, [field]: value } : part)),
      `${key}.${field}`,
    )

  const add = () => {
    onChange([...parts, newPart()])
    // The new line is on the page only after this change is shown.
    requestAnimationFrame(() => container.current?.querySelector('li:last-child input')?.focus())
  }

  return (
    <div ref={container} role="group" aria-labelledby={id} className="grid gap-2">
      <p id={id} className="text-sm leading-none font-medium">
        Делови
      </p>
      {parts.length > 0 && (
        <>
          <div aria-hidden="true" className="grid grid-cols-[minmax(0,1fr)_5.5rem_2rem] gap-2 text-xs text-muted-foreground">
            <span>Име</span>
            <span>Количина</span>
          </div>
          <ul className="grid gap-2">
            {parts.map((part, index) => {
              const nameError = errors[partField(part, 'name')]
              const quantityError = errors[partField(part, 'quantity')]
              return (
                <li key={part.key} className="grid gap-1">
                  <div className="grid grid-cols-[minmax(0,1fr)_5.5rem_2rem] items-center gap-2">
                    <Input
                      aria-label={`Дел ${index + 1}, име`}
                      aria-invalid={Boolean(nameError)}
                      aria-describedby={nameError ? `${id}-${part.key}-error` : undefined}
                      autoComplete="off"
                      value={part.name}
                      onChange={(event) => change(part.key, 'name', event.target.value)}
                    />
                    <Input
                      aria-label={`Дел ${index + 1}, количина`}
                      aria-invalid={Boolean(quantityError)}
                      aria-describedby={quantityError ? `${id}-${part.key}-error` : undefined}
                      autoComplete="off"
                      inputMode="decimal"
                      className="text-right tabular-nums"
                      value={part.quantity}
                      onChange={(event) => change(part.key, 'quantity', event.target.value)}
                    />
                    <Button
                      type="button"
                      variant="ghost"
                      size="icon-sm"
                      onClick={() => onChange(parts.filter((other) => other.key !== part.key))}
                    >
                      <X aria-hidden="true" />
                      <span className="sr-only">Отстрани {part.name || `дел ${index + 1}`}</span>
                    </Button>
                  </div>
                  {(nameError || quantityError) && (
                    <p id={`${id}-${part.key}-error`} className="text-sm text-destructive">
                      {[nameError, quantityError].filter(Boolean).join(' ')}
                    </p>
                  )}
                </li>
              )
            })}
          </ul>
        </>
      )}
      <Button type="button" variant="outline" size="sm" className="justify-self-start" onClick={add}>
        <Plus aria-hidden="true" />
        Додади дел
      </Button>
    </div>
  )
}
