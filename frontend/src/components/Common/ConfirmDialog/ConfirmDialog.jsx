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
import { useKept } from '@/util/useKept'

/**
 * Asks before an action. It opens while `action` is set:
 * {title, description, confirmLabel, savingLabel, cancelLabel, destructive, run}. `run` does the work and returns a
 * promise; the dialog stays open until it's done, and shows the server's message if it's refused. The button that
 * only closes the dialog says "Откажи", unless `cancelLabel` has something clearer.
 */
export default function ConfirmDialog({ action, onClose }) {
  const shown = useKept(action)
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  const close = () => {
    setError('')
    onClose()
  }

  const handleConfirm = async (event) => {
    // Keeps the dialog open until the server has answered.
    event.preventDefault()
    setSaving(true)
    setError('')
    try {
      await action.run()
      close()
    } catch (apiError) {
      setError(apiError.message)
    } finally {
      setSaving(false)
    }
  }

  return (
    <AlertDialog open={Boolean(action)} onOpenChange={(open) => !open && close()}>
      <AlertDialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto">
        <AlertDialogHeader>
          <AlertDialogTitle>{shown?.title}</AlertDialogTitle>
          <AlertDialogDescription>{shown?.description}</AlertDialogDescription>
        </AlertDialogHeader>
        <FormMessage>{error}</FormMessage>
        <AlertDialogFooter>
          <AlertDialogCancel>{shown?.cancelLabel ?? 'Откажи'}</AlertDialogCancel>
          <AlertDialogAction
            variant={shown?.destructive ? 'destructive' : 'default'}
            onClick={handleConfirm}
            disabled={saving}
          >
            {saving ? shown?.savingLabel : shown?.confirmLabel}
          </AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  )
}
