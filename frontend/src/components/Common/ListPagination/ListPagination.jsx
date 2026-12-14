import { ChevronLeft, ChevronRight } from 'lucide-react'
import { Button } from '@/components/ui/button'

/**
 * The footer of a paginated list: which records are shown, and buttons for the previous and next page.
 * `page` is the API's page object: {size, number, totalElements, totalPages}, with `number` counted from 0.
 */
export default function ListPagination({ page, onPageChange, disabled }) {
  if (!page) {
    return null
  }
  const { size, number, totalElements, totalPages } = page
  const first = totalElements === 0 ? 0 : number * size + 1
  const last = Math.min((number + 1) * size, totalElements)

  return (
    <nav aria-label="Страници" className="flex flex-wrap items-center justify-between gap-3 text-sm text-muted-foreground">
      <p>
        {totalElements === 0 ? 'Нема записи' : `${first}–${last} од ${totalElements}`}
      </p>
      <div className="flex items-center gap-2">
        <Button
          variant="outline"
          size="sm"
          onClick={() => onPageChange(number - 1)}
          disabled={disabled || number <= 0}
        >
          <ChevronLeft aria-hidden="true" />
          Претходна
        </Button>
        <span className="tabular-nums">
          {number + 1} / {Math.max(totalPages, 1)}
        </span>
        <Button
          variant="outline"
          size="sm"
          onClick={() => onPageChange(number + 1)}
          disabled={disabled || number + 1 >= totalPages}
        >
          Следна
          <ChevronRight aria-hidden="true" />
        </Button>
      </div>
    </nav>
  )
}
