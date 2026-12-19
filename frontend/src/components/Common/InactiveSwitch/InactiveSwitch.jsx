import { useId } from 'react'
import { Label } from '@/components/ui/label'
import { Switch } from '@/components/ui/switch'

/** Adds the inactive records to a list, marked. */
export default function InactiveSwitch({ checked, onCheckedChange }) {
  const id = useId()
  return (
    <div className="flex h-9 items-center gap-2">
      <Switch id={id} checked={checked} onCheckedChange={onCheckedChange} />
      <Label htmlFor={id} className="font-normal">
        Прикажи неактивни
      </Label>
    </div>
  )
}
