import { useEffect, useState } from 'react'
import userRepository from '@/repository/userRepository'

/** The people a work order can be given to, {id, name}: the admin first, then the active mechanics. Admin only. */
export function useAssignablePeople() {
  const [people, setPeople] = useState([])
  const [error, setError] = useState('')

  useEffect(() => {
    let current = true
    userRepository
      .findAssignable()
      .then((response) => current && setPeople(response.data))
      .catch((apiError) => current && setError(apiError.message))
    return () => {
      current = false
    }
  }, [])

  return { people, error }
}
