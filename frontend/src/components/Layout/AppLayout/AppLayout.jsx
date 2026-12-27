import { useEffect, useState } from 'react'
import { Outlet, useLocation, useNavigate } from 'react-router'
import { LogOut, Menu, PanelLeftClose, PanelLeftOpen, X } from 'lucide-react'
import { useAuth } from '@/auth/AuthContext'
import { ROLE_LABELS } from '@/constants/labels'
import { Button } from '@/components/ui/button'
import { Sheet, SheetClose, SheetContent, SheetTitle, SheetTrigger } from '@/components/ui/sheet'
import { useMenuCollapsed } from '@/components/Layout/AppLayout/useMenuCollapsed'
import Brand from '@/components/Layout/Brand/Brand'
import NavMenu from '@/components/Layout/NavMenu/NavMenu'
import { MENUS } from '@/components/Layout/menu'
import { cn } from '@/lib/utils'

/**
 * The frame around every page after login: the menu on the left, which can be collapsed to its icons (on phones it's a
 * side panel instead), and the header.
 */
export default function AppLayout() {
  const { user, refresh } = useAuth()
  const { pathname } = useLocation()
  const navigate = useNavigate()
  const [menuOpen, setMenuOpen] = useState(false)
  const [collapsed, toggleCollapsed] = useMenuCollapsed()

  // Checks the login on every page change, so an ended session (logout elsewhere, idle timeout,
  // deactivation) shows the login page at once instead of at the next save.
  useEffect(() => {
    refresh()
  }, [pathname, refresh])

  const items = MENUS[user.role] ?? []

  return (
    <div
      className={cn(
        'min-h-svh md:grid',
        collapsed ? 'md:grid-cols-[4rem_minmax(0,1fr)]' : 'md:grid-cols-[15rem_minmax(0,1fr)]',
      )}
    >
      <aside className="hidden bg-sidebar text-sidebar-foreground md:sticky md:top-0 md:flex md:h-svh md:flex-col">
        <Brand
          collapsed={collapsed}
          className={cn('h-16 border-b border-sidebar-border', collapsed ? 'justify-center' : 'px-5')}
        />
        {/* A scrollbar would cover the icons, so the collapsed menu scrolls without one. */}
        <div className={cn('flex-1 overflow-y-auto', collapsed && '[scrollbar-width:none]')}>
          <NavMenu items={items} collapsed={collapsed} />
        </div>
      </aside>

      <div className="flex min-w-0 flex-col">
        <header className="sticky top-0 z-30 flex h-16 items-center gap-3 border-b bg-card px-4 md:px-8">
          <Sheet open={menuOpen} onOpenChange={setMenuOpen}>
            <SheetTrigger asChild>
              <Button variant="ghost" size="icon" className="-ml-2 md:hidden">
                <Menu className="size-5" aria-hidden="true" />
                <span className="sr-only">Отвори го менито</span>
              </Button>
            </SheetTrigger>
            <SheetContent
              side="left"
              showCloseButton={false}
              aria-describedby={undefined}
              className="w-72 gap-0 border-sidebar-border bg-sidebar p-0 text-sidebar-foreground"
            >
              <div className="flex h-16 items-center justify-between border-b border-sidebar-border px-5">
                <SheetTitle className="sr-only">Мени</SheetTitle>
                <Brand />
                <SheetClose asChild>
                  <Button
                    variant="ghost"
                    size="icon-sm"
                    className="-mr-2 text-sidebar-foreground hover:bg-sidebar-accent hover:text-sidebar-accent-foreground"
                  >
                    <X aria-hidden="true" />
                    <span className="sr-only">Затвори го менито</span>
                  </Button>
                </SheetClose>
              </div>
              <div className="flex-1 overflow-y-auto">
                <NavMenu items={items} onNavigate={() => setMenuOpen(false)} />
              </div>
            </SheetContent>
          </Sheet>

          <Button variant="ghost" size="icon" className="-ml-2 hidden md:inline-flex" onClick={toggleCollapsed}>
            {collapsed ? (
              <PanelLeftOpen className="size-5" aria-hidden="true" />
            ) : (
              <PanelLeftClose className="size-5" aria-hidden="true" />
            )}
            <span className="sr-only">{collapsed ? 'Прошири го менито' : 'Собери го менито'}</span>
          </Button>

          <div className="ml-auto flex min-w-0 items-center gap-3 sm:gap-4">
            <div className="min-w-0 text-right leading-tight">
              <div className="truncate text-sm font-medium">{user.name}</div>
              <div className="hidden text-xs text-muted-foreground sm:block">{ROLE_LABELS[user.role]}</div>
            </div>
            <Button variant="outline" size="sm" onClick={() => navigate('/logout')}>
              <LogOut aria-hidden="true" />
              Одјава
            </Button>
          </div>
        </header>

        <main className="flex-1 px-4 py-6 md:px-8 md:py-8">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
