import { Link, matchPath, useLocation } from 'react-router'
import { Tooltip, TooltipContent, TooltipProvider, TooltipTrigger } from '@/components/ui/tooltip'
import { cn } from '@/lib/utils'

/**
 * The role's menu, drawn on the dark menu panel. `onNavigate` lets the phone panel close after a click. A record
 * opened from another page, such as a booking from the calendar, keeps that page's item marked. When `collapsed`, an
 * item is only its icon, with the name next to it on hover and on keyboard focus.
 */
export default function NavMenu({ items, collapsed = false, onNavigate }) {
  const { pathname, state } = useLocation()
  const openedFrom = items.find((item) => item.path === state?.from)

  return (
    <nav aria-label="Главно мени" className="flex flex-col gap-1 px-3 py-4">
      {items.map((item) => {
        const Icon = item.icon
        const shown =
          matchPath({ path: item.path, end: false }, pathname) ||
          (item.detailPath && matchPath(item.detailPath, pathname))
        const marked = openedFrom ? item === openedFrom : Boolean(shown)
        const link = (
          <Link
            key={item.path}
            to={item.path}
            onClick={onNavigate}
            aria-current={marked ? 'page' : undefined}
            className={cn(
              'relative flex items-center gap-3 rounded-md px-3 py-2.5 text-sm font-medium text-sidebar-foreground/80 outline-none transition-colors',
              'hover:bg-sidebar-accent/50 hover:text-sidebar-accent-foreground',
              'focus-visible:ring-2 focus-visible:ring-sidebar-ring',
              marked &&
                'bg-sidebar-accent text-sidebar-accent-foreground before:absolute before:inset-y-2 before:left-0 before:w-1 before:rounded-r-full before:bg-sidebar-primary',
              collapsed && 'size-10 justify-center p-0',
            )}
          >
            <Icon className="size-4.5 shrink-0" aria-hidden="true" />
            <span className={collapsed ? 'sr-only' : undefined}>{item.label}</span>
          </Link>
        )
        return collapsed ? (
          <WithName key={item.path} name={item.label}>
            {link}
          </WithName>
        ) : (
          link
        )
      })}
    </nav>
  )
}

function WithName({ name, children }) {
  return (
    <TooltipProvider>
      <Tooltip>
        <TooltipTrigger asChild>{children}</TooltipTrigger>
        <TooltipContent side="right" sideOffset={16}>
          {name}
        </TooltipContent>
      </Tooltip>
    </TooltipProvider>
  )
}
