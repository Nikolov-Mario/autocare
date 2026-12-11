export const ROLES = {
  ADMIN: 'ROLE_ADMIN',
  MECHANIC: 'ROLE_MECHANIC',
}

/** Where a user starts after logging in: the admin on the dashboard, a mechanic on their own work. */
export function landingPath(user) {
  return user?.role === ROLES.ADMIN ? '/dashboard' : '/my-work'
}
