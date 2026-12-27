import { Sheet, SheetContent } from '@/components/ui/sheet'
import { useKept } from '@/util/useKept'

/**
 * The side panel with one record's detail, over the page; full screen on phones. It's open while `record` is set, and
 * stays open when another record takes its place. `children` gets the record to show, which stays during the closing
 * animation.
 */
export default function RecordPanel({ record, onClose, children }) {
  const shown = useKept(record)
  return (
    <Sheet open={record !== null} onOpenChange={(open) => !open && onClose()}>
      <SheetContent
        aria-describedby={undefined}
        className="gap-6 overflow-y-auto p-5 outline-none data-[side=right]:w-full data-[side=right]:sm:max-w-lg sm:p-6"
      >
        {shown !== null && children(shown)}
      </SheetContent>
    </Sheet>
  )
}
