import { useState } from 'react'
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from '@/components/ui/alert-dialog'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import userRepository from '@/repository/userRepository'

/** Asks before deactivating, since it also logs the user out at once. */
export default function DeactivateUserDialog({ user, onOpenChange, onDone }) {
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  const handleOpenChange = (open) => {
    if (!open) {
      setError('')
    }
    onOpenChange(open)
  }

  const handleConfirm = async (event) => {
    // Keeps the dialog open until the server has answered.
    event.preventDefault()
    setSaving(true)
    setError('')
    try {
      const response = await userRepository.deactivate(user.id)
      onDone(response.data)
    } catch (apiError) {
      setError(apiError.message)
    } finally {
      setSaving(false)
    }
  }

  return (
    <AlertDialog open={Boolean(user)} onOpenChange={handleOpenChange}>
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle>Да се деактивира {user?.name}?</AlertDialogTitle>
          <AlertDialogDescription>
            Корисникот нема да може да се најави, а ако е најавен, ќе биде одјавен веднаш. Налозите на кои работи
            и термините што му се доделени ќе станат недоделени, а завршените налози го задржуваат името. Сметката
            останува и може повторно да се активира.
          </AlertDialogDescription>
        </AlertDialogHeader>
        <FormMessage>{error}</FormMessage>
        <AlertDialogFooter>
          <AlertDialogCancel>Откажи</AlertDialogCancel>
          <AlertDialogAction variant="destructive" onClick={handleConfirm} disabled={saving}>
            {saving ? 'Се деактивира…' : 'Деактивирај'}
          </AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  )
}
