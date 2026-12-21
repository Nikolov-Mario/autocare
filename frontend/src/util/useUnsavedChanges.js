import { useEffect } from 'react'
import { useBlocker } from 'react-router'

/**
 * Holds back leaving the page while there are unsaved changes. Inside the app (the menu, Back, logging out) the
 * returned blocker waits for an answer, which LeaveDialog asks for. For a refresh or closing the tab the browser
 * asks with its own text.
 */
export function useUnsavedChanges(unsaved) {
  const blocker = useBlocker(
    ({ currentLocation, nextLocation }) => unsaved && currentLocation.pathname !== nextLocation.pathname,
  )

  useEffect(() => {
    if (!unsaved) {
      return undefined
    }
    const askFirst = (event) => event.preventDefault()
    window.addEventListener('beforeunload', askFirst)
    return () => window.removeEventListener('beforeunload', askFirst)
  }, [unsaved])

  return blocker
}
