import { Search } from 'lucide-react'
import { Input } from '@/components/ui/input'

/** The search box above a list. `label` is read out by screen readers; everyone else sees the placeholder. */
export default function SearchInput({ label, value, onChange, ...props }) {
  return (
    <div className="relative w-full max-w-sm">
      <Search
        aria-hidden="true"
        className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground"
      />
      <Input
        type="search"
        aria-label={label}
        value={value}
        onChange={(event) => onChange(event.target.value)}
        className="pl-9 text-ellipsis"
        {...props}
      />
    </div>
  )
}
