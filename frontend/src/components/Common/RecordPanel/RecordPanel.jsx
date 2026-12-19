import { Sheet, SheetContent } from '@/components/ui/sheet'
import { useKept } from '@/util/useKept'

/**
 * The side panel with one record's detail, over its list; full screen on phones. It's open while `id` is set.
 * `children` gets the id to show, which stays during the closing animation.
 */
export default function RecordPanel({ id, onClose, children }) {
  const shownId = useKept(id)
  return (
    <Sheet open={id !== null} onOpenChange={(open) => !open && onClose()}>
      <SheetContent
        aria-describedby={undefined}
        className="gap-6 overflow-y-auto p-5 outline-none data-[side=right]:w-full data-[side=right]:sm:max-w-lg sm:p-6"
      >
        {shownId !== null && children(shownId)}
      </SheetContent>
    </Sheet>
  )
}
