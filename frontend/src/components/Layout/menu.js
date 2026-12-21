import {
  CalendarDays,
  Car,
  CircleUser,
  ClipboardList,
  History,
  LayoutDashboard,
  Tags,
  UserCog,
  Users,
  Wrench,
} from 'lucide-react'
import { ROLES } from '@/auth/roles'

const BOTH = [ROLES.ADMIN, ROLES.MECHANIC]
const ADMIN = [ROLES.ADMIN]

// Every page in the menu: its address, its name in the menu, who may open it,
// and, for a page not built yet, the phase that builds it (shown on its placeholder until then).
export const PAGES = {
  dashboard: { path: '/dashboard', label: 'Контролна табла', icon: LayoutDashboard, roles: ADMIN, phase: 'R-6' },
  appointments: { path: '/appointments', label: 'Термини', icon: CalendarDays, roles: ADMIN, phase: 'R-5' },
  workOrders: { path: '/work-orders', label: 'Сервисни налози', icon: ClipboardList, roles: ADMIN },
  customers: { path: '/customers', label: 'Клиенти', icon: Users, roles: ADMIN },
  vehicles: { path: '/vehicles', label: 'Возила', icon: Car, roles: BOTH },
  serviceHistory: { path: '/service-history', label: 'Сервисна историја', icon: History, roles: ADMIN, phase: 'R-6' },
  users: { path: '/users', label: 'Корисници', icon: UserCog, roles: ADMIN },
  makes: { path: '/makes', label: 'Марки', icon: Tags, roles: ADMIN },
  profile: { path: '/profile', label: 'Мој профил', icon: CircleUser, roles: BOTH },
  // A mechanic opens a work order from here, so its page belongs to this menu item.
  myWork: {
    path: '/my-work',
    label: 'Моја работа',
    icon: Wrench,
    roles: [ROLES.MECHANIC],
    detailPath: '/work-orders/:id',
  },
}

// The menu each role sees, in order.
export const MENUS = {
  [ROLES.ADMIN]: [
    PAGES.dashboard,
    PAGES.appointments,
    PAGES.workOrders,
    PAGES.customers,
    PAGES.vehicles,
    PAGES.serviceHistory,
    PAGES.users,
    PAGES.makes,
    PAGES.profile,
  ],
  [ROLES.MECHANIC]: [PAGES.myWork, PAGES.vehicles, PAGES.profile],
}
