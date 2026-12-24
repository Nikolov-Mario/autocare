import { RotateCw } from 'lucide-react'
import { Button } from '@/components/ui/button'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import KanbanBoard from '@/components/WorkOrders/KanbanBoard/KanbanBoard'
import MoveRefusal from '@/components/WorkOrders/MoveRefusal/MoveRefusal'
import { MY_BOARD_STATUSES } from '@/constants/workOrderStatuses'
import workOrderRepository from '@/repository/workOrderRepository'
import { formatPhone, fullName } from '@/util/format'
import { useBoard } from '@/util/useBoard'

/** A mechanic's start page: the board with their own bookings and work orders only, and the customer on each card. */
export default function MyWorkBoard() {
  const board = useBoard(workOrderRepository.findMine)

  return (
    <section className="grid grid-cols-[minmax(0,1fr)] gap-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-semibold tracking-tight">Моја работа</h1>
        <Button
          variant="outline"
          disabled={board.loading}
          onClick={() => {
            board.clearRefusal()
            board.reload()
          }}
        >
          <RotateCw aria-hidden="true" />
          Освежи
        </Button>
      </div>

      <FormMessage>{board.error}</FormMessage>
      <MoveRefusal refusal={board.refusal} />

      {board.loaded ? (
        <KanbanBoard
          statuses={MY_BOARD_STATUSES}
          cards={board.cards}
          movingId={board.movingId}
          loading={board.loading}
          onMove={board.move}
          renderPerson={(card) => (
            <span className="grid text-xs">
              <span className="wrap-anywhere">{fullName(card.customer)}</span>
              <span className="text-muted-foreground">{formatPhone(card.customer.phone)}</span>
            </span>
          )}
        />
      ) : (
        <p className="text-muted-foreground">Се вчитува…</p>
      )}
    </section>
  )
}
