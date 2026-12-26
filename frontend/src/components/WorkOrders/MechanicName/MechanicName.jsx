import { UserRound } from 'lucide-react'
import { Badge } from '@/components/ui/badge'

/** Who does the work, or the Недоделен badge while nobody is assigned. */
export default function MechanicName({ mechanic }) {
  if (!mechanic) {
    return (
      <Badge variant="outline" className="border-dashed border-foreground/50">
        Недоделен
      </Badge>
    )
  }
  return (
    <span className="flex items-center gap-1.5 text-xs">
      <UserRound aria-hidden="true" className="size-3.5 shrink-0 text-muted-foreground" />
      <span className="text-left wrap-anywhere">{mechanic.name}</span>
    </span>
  )
}
