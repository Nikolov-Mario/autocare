import { useEffect, useMemo, useState } from 'react'
import workOrderRepository from '@/repository/workOrderRepository'

/**
 * The cards of a board and the moves between its columns. The board is loaded when it opens, after every move and
 * with `reload`, but never by itself: that would count as activity and keep an idle user logged in.
 *
 * @param find answers with the cards; a new function loads the board again, for example after the filter changes
 */
export function useBoard(find) {
  const [version, setVersion] = useState(0)
  const [cards, setCards] = useState([])
  const [answered, setAnswered] = useState(null)
  const [error, setError] = useState('')
  const [movingId, setMovingId] = useState(null)
  // Why the last move was refused: {card, code, text}.
  const [refusal, setRefusal] = useState(null)

  // The board is loading until the request for the current filter and version has answered.
  const request = useMemo(() => ({ find, version }), [find, version])

  useEffect(() => {
    let current = true
    request
      .find()
      .then((response) => {
        if (!current) return
        setCards(response.data)
        setError('')
      })
      .catch((apiError) => current && setError(apiError.message))
      .finally(() => current && setAnswered(request))
    return () => {
      current = false
    }
  }, [request])

  const reload = () => setVersion((count) => count + 1)

  /** The card stays in its column until the server accepts the move. Either way the board is then loaded again. */
  const move = async (card, status) => {
    setRefusal(null)
    setMovingId(card.id)
    try {
      await workOrderRepository.changeStatus(card.id, card.status, status)
      setCards((current) => current.map((other) => (other.id === card.id ? { ...other, status } : other)))
    } catch (apiError) {
      setRefusal({ card, code: apiError.code, text: apiError.message })
    } finally {
      setMovingId(null)
      reload()
    }
  }

  return {
    cards,
    loading: answered !== request,
    loaded: answered !== null,
    error,
    movingId,
    refusal,
    clearRefusal: () => setRefusal(null),
    move,
    reload,
  }
}
