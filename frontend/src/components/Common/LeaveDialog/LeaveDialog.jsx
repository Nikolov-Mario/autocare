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

/** Asks whether to leave a page with unsaved changes. `blocker` comes from useUnsavedChanges. */
export default function LeaveDialog({ blocker }) {
  return (
    <AlertDialog open={blocker.state === 'blocked'}>
      <AlertDialogContent onEscapeKeyDown={() => blocker.reset()}>
        <AlertDialogHeader>
          <AlertDialogTitle>Да се напушти страницата?</AlertDialogTitle>
          <AlertDialogDescription>
            Имате незачувани промени. Ако ја напуштите страницата, ќе се изгубат.
          </AlertDialogDescription>
        </AlertDialogHeader>
        <AlertDialogFooter>
          <AlertDialogCancel onClick={() => blocker.reset()}>Остани</AlertDialogCancel>
          <AlertDialogAction variant="destructive" onClick={() => blocker.proceed()}>
            Напушти
          </AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  )
}
