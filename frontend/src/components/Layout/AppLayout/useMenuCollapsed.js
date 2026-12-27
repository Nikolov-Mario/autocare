import { useState } from 'react'

const STORAGE_KEY = 'autocare.menuCollapsed'

/** Whether the menu is collapsed to its icons, with a function that changes it. The browser remembers the choice. */
export function useMenuCollapsed() {
  const [collapsed, setCollapsed] = useState(() => localStorage.getItem(STORAGE_KEY) === 'true')

  const toggle = () => {
    localStorage.setItem(STORAGE_KEY, String(!collapsed))
    setCollapsed(!collapsed)
  }

  return [collapsed, toggle]
}
