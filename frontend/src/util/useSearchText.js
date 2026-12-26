import { useEffect, useState } from 'react'

const SEARCH_DELAY_MS = 300

/**
 * The text in a search box. It's searched for once typing stops, and it follows the search when that changes
 * elsewhere, for example with Back.
 *
 * @param searched    the text that is searched for now
 * @param setSearched searches for another one, without the spaces around it
 * @returns the text in the box and a function that sets it
 */
export function useSearchText(searched, setSearched) {
  const [text, setText] = useState(searched)
  const [followed, setFollowed] = useState(searched)
  // What this box asked for last. When that's the change, more may have been typed by now, and it stays.
  const [asked, setAsked] = useState(null)

  if (searched !== followed) {
    setFollowed(searched)
    setAsked(null)
    if (searched !== asked) {
      setText(searched)
    }
  }

  useEffect(() => {
    if (text.trim() === searched) {
      return undefined
    }
    const timer = setTimeout(() => {
      setAsked(text.trim())
      setSearched(text.trim())
    }, SEARCH_DELAY_MS)
    return () => clearTimeout(timer)
  }, [text, searched, setSearched])

  return [text, setText]
}
