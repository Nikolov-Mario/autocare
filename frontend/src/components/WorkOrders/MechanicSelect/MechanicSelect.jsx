import { Select, SelectContent, SelectItem, SelectSeparator, SelectTrigger, SelectValue } from '@/components/ui/select'
import { useAssignablePeople } from '@/util/useAssignablePeople'

// Select can't have an item with an empty value, so "nobody" has its own.
const NOBODY = 'NOBODY'

/**
 * Picks who does the work: the admin, an active mechanic, or nobody. `value` is {id, name} or null.
 * A reopened work order can still have a mechanic who has been deactivated since; they're shown, but once someone
 * else is chosen they can't be chosen again. The other props come from FormField.
 */
export default function MechanicSelect({ value, onChange, disabled, ...fieldProps }) {
  const { people, error } = useAssignablePeople()
  const deactivated = value && people.length > 0 && !people.some((person) => person.id === value.id)

  const handleChange = (chosen) =>
    onChange(chosen === NOBODY ? null : people.find((person) => String(person.id) === chosen))

  return (
    <>
      <Select value={value ? String(value.id) : NOBODY} onValueChange={handleChange} disabled={disabled}>
        <SelectTrigger className="w-full" {...fieldProps}>
          {/* The name is known before the list of people has loaded. */}
          <SelectValue>{value ? value.name : 'Недоделен'}</SelectValue>
        </SelectTrigger>
        <SelectContent position="popper" className="max-h-72">
          <SelectItem value={NOBODY}>Недоделен</SelectItem>
          <SelectSeparator />
          {deactivated && (
            <SelectItem value={String(value.id)} disabled>
              {value.name} (деактивиран)
            </SelectItem>
          )}
          {people.map((person) => (
            <SelectItem key={person.id} value={String(person.id)}>
              {person.name}
            </SelectItem>
          ))}
        </SelectContent>
      </Select>
      {error && <p className="text-sm text-destructive">{error}</p>}
    </>
  )
}
