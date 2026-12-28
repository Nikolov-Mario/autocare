import { useState } from 'react'

/**
 * Gives the focus back to what opened a dialog or a side panel, so the keyboard goes on from there after it's closed.
 * Radix does that only for its own trigger buttons, and ours are opened by a state or an address. It belongs in the
 * component that's drawn only while the dialog is open: what has the focus when that's first drawn is the opener.
 *
 * @returns the onCloseAutoFocus of the dialog's content
 */
export function useReturnFocus() {
  const [opener] = useState(findOpener)

  return (event) => {
    // The opener can be gone by now, for example the row of a record that was deleted.
    if (opener?.isConnected && opener !== document.body) {
      event.preventDefault()
      opener.focus({ preventScroll: true })
    }
  }
}

function findOpener() {
  const active = document.activeElement
  // A ⋮ menu closes when one of its actions is chosen, but the button it belongs to stays.
  const menu = active?.closest('[role=menu]')
  return menu ? document.getElementById(menu.getAttribute('aria-labelledby')) : active
}
