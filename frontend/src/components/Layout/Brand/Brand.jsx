import { Wrench } from 'lucide-react'
import { cn } from '@/lib/utils'

export default function Brand({ className }) {
  return (
    <div className={cn('flex items-center gap-2.5', className)}>
      <span className="grid size-8 shrink-0 place-items-center rounded-md bg-signal text-primary">
        <Wrench className="size-4.5" strokeWidth={2.4} aria-hidden="true" />
      </span>
      <span className="text-base font-semibold tracking-tight">AutoCare</span>
    </div>
  )
}
