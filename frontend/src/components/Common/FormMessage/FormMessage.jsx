import { CircleAlert, CircleCheck, Info } from 'lucide-react'
import { Alert, AlertDescription } from '@/components/ui/alert'
import { cn } from '@/lib/utils'

const KINDS = {
  error: { icon: CircleAlert, variant: 'destructive', role: 'alert' },
  success: { icon: CircleCheck, variant: 'default', role: 'status', className: 'border-primary/30 text-primary' },
  info: { icon: Info, variant: 'default', role: 'status' },
}

/** One message above a form or a list: an error, a confirmation that something was saved, or a note. */
export default function FormMessage({ kind = 'error', children, className }) {
  if (!children) {
    return null
  }
  const { icon: Icon, variant, role, className: kindClassName } = KINDS[kind]
  return (
    <Alert variant={variant} role={role} className={cn(kindClassName, className)}>
      <Icon aria-hidden="true" />
      <AlertDescription className={kind === 'success' ? 'text-primary' : undefined}>{children}</AlertDescription>
    </Alert>
  )
}
