import { NavLink, matchPath, useLocation } from 'react-router'
import { cn } from '@/lib/utils'

/** The role's menu, drawn on the dark menu panel. `onNavigate` lets the phone panel close after a click. */
export default function NavMenu({ items, onNavigate }) {
  const { pathname } = useLocation()

  return (
    <nav aria-label="Главно мени" className="flex flex-col gap-1 px-3 py-4">
      {items.map((item) => {
        const Icon = item.icon
        const showsDetail = Boolean(item.detailPath && matchPath(item.detailPath, pathname))
        return (
          <NavLink
            key={item.path}
            to={item.path}
            onClick={onNavigate}
            className={({ isActive }) =>
              cn(
                'relative flex items-center gap-3 rounded-md px-3 py-2.5 text-sm font-medium text-sidebar-foreground/80 outline-none transition-colors',
                'hover:bg-sidebar-accent/50 hover:text-sidebar-accent-foreground',
                'focus-visible:ring-2 focus-visible:ring-sidebar-ring',
                (isActive || showsDetail) &&
                  'bg-sidebar-accent text-sidebar-accent-foreground before:absolute before:inset-y-2 before:left-0 before:w-1 before:rounded-r-full before:bg-sidebar-primary',
              )
            }
          >
            <Icon className="size-4.5 shrink-0" aria-hidden="true" />
            {item.label}
          </NavLink>
        )
      })}
    </nav>
  )
}
