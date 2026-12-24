import { Link } from 'react-router'
import { DragDropContext, Draggable, Droppable } from '@hello-pangea/dnd'
import { Button } from '@/components/ui/button'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import Plate from '@/components/WorkOrders/Plate/Plate'
import { BOARD_STATUSES, STATUS_COLORS, STATUS_MOVES, columnLabel } from '@/constants/workOrderStatuses'
import { formatDateTime } from '@/util/format'
import { useAddressParam } from '@/util/useAddressParam'
import { useMediaQuery } from '@/util/useMediaQuery'
import { cn } from '@/lib/utils'

// The library's own texts for screen readers are in English.
const DRAG_INSTRUCTIONS =
  'Притиснете празно место за да го подигнете налогот, стрелките лево и десно за друга колона, повторно празно место за да го спуштите, или Escape за да се откажете. Enter го отвора налогот.'

// Finished cards stay where they are, and only the admin changes a booking, on its page.
const FIXED_STATUSES = ['BOOKED', 'COMPLETED']

/**
 * One column per status. From md up, cards are dragged between the columns, which scroll sideways when they don't
 * fit; on phones there's one column at a time, with tabs, and status buttons on the cards.
 *
 * @param statuses     the columns; the admin's, unless given
 * @param cards        in the order they're shown; each goes to the column of its status
 * @param movingId     the card whose move the server hasn't answered yet
 * @param onMove       called with a card and the status it should get
 * @param renderPerson the last line of a card: the mechanic, or the customer
 */
export default function KanbanBoard({ statuses = BOARD_STATUSES, cards, movingId, loading, onMove, renderPerson }) {
  const isPhone = !useMediaQuery('(min-width: 48rem)')
  const columns = statuses.map((status) => ({ status, cards: cards.filter((card) => card.status === status) }))
  const Columns = isPhone ? TabbedColumns : DraggableColumns

  return (
    <div aria-busy={loading}>
      <Columns columns={columns} movingId={movingId} onMove={onMove} renderPerson={renderPerson} />
    </div>
  )
}

function DraggableColumns({ columns, movingId, onMove, renderPerson }) {
  const findCard = (draggableId) =>
    columns.flatMap((column) => column.cards).find((card) => String(card.id) === draggableId)

  const handleDragStart = (start, { announce }) => {
    announce(`Подигнат е налогот за ${findCard(start.draggableId)?.plate}, од „${columnLabel(start.source.droppableId)}“.`)
  }

  const handleDragUpdate = (update, { announce }) => {
    announce(update.destination ? `Над „${columnLabel(update.destination.droppableId)}“.` : 'Надвор од колоните.')
  }

  // Dropped in its own column or outside all of them, the card goes back to its place: the order isn't by hand.
  const handleDragEnd = ({ draggableId, source, destination }, { announce }) => {
    const card = findCard(draggableId)
    if (!card || !destination || destination.droppableId === source.droppableId) {
      announce('Налогот остана каде што беше.')
      return
    }
    announce(`Спуштен е во „${columnLabel(destination.droppableId)}“.`)
    onMove(card, destination.droppableId)
  }

  return (
    <DragDropContext
      dragHandleUsageInstructions={DRAG_INSTRUCTIONS}
      onDragStart={handleDragStart}
      onDragUpdate={handleDragUpdate}
      onDragEnd={handleDragEnd}
    >
      <div
        className={cn(
          'grid grid-flow-col gap-3 overflow-x-auto pb-2',
          // Five columns are a little narrower, so they fit next to each other on a laptop too.
          columns.length > 4 ? 'auto-cols-[minmax(11.25rem,1fr)]' : 'auto-cols-[minmax(13.5rem,1fr)]',
        )}
      >
        {columns.map(({ status, cards }) => (
          <section key={status} aria-labelledby={`column-${status}`} className="flex min-w-0 flex-col gap-2">
            <h2 id={`column-${status}`} className="flex items-center gap-2 px-1 text-sm font-medium">
              <ColumnName status={status} count={cards.length} />
            </h2>
            <Droppable droppableId={status} isDropDisabled={status === 'BOOKED'}>
              {(provided, snapshot) => (
                <div
                  ref={provided.innerRef}
                  {...provided.droppableProps}
                  className={cn(
                    'min-h-40 flex-1 rounded-lg border border-transparent bg-foreground/5 p-2 transition-colors',
                    snapshot.isDraggingOver && 'border-ring bg-ring/10',
                  )}
                >
                  {cards.map((card, index) => (
                    <Draggable
                      key={card.id}
                      draggableId={String(card.id)}
                      index={index}
                      isDragDisabled={FIXED_STATUSES.includes(status) || movingId !== null}
                    >
                      {(dragProvided, dragSnapshot) => (
                        <Link
                          ref={dragProvided.innerRef}
                          {...dragProvided.draggableProps}
                          {...dragProvided.dragHandleProps}
                          // It's a link that can also be dragged, not a button.
                          role={undefined}
                          to={`/work-orders/${card.id}`}
                          state={{ fromBoard: true }}
                          className={cn(
                            'mb-2 block rounded-md border bg-card p-3 text-sm shadow-xs outline-none last:mb-0 hover:border-ring focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50',
                            FIXED_STATUSES.includes(status) && 'cursor-pointer!',
                            dragSnapshot.isDragging && 'border-ring shadow-lg',
                            movingId === card.id && 'opacity-60',
                          )}
                        >
                          <CardText card={card} renderPerson={renderPerson} />
                        </Link>
                      )}
                    </Draggable>
                  ))}
                  {provided.placeholder}
                  {cards.length === 0 && !snapshot.isDraggingOver && <EmptyColumn status={status} />}
                </div>
              )}
            </Droppable>
          </section>
        ))}
      </div>
    </DragDropContext>
  )
}

function TabbedColumns({ columns, movingId, onMove, renderPerson }) {
  // The open tab is in the address, so it's still open after looking at a work order and pressing Back.
  const [chosen, setChosen] = useAddressParam('status')
  // A mechanic starts with the cars that are here, not with the bookings.
  const open = columns.some(({ status }) => status === chosen) ? chosen : 'OPEN'

  return (
    <Tabs value={open} onValueChange={setChosen} className="gap-3">
      <TabsList className="grid w-full auto-cols-fr grid-flow-col bg-foreground/5 group-data-horizontal/tabs:h-auto">
        {columns.map(({ status, cards }) => (
          <TabsTrigger
            key={status}
            value={status}
            className={cn(
              'h-auto flex-col gap-0.5 px-1 py-1.5 text-xs whitespace-normal',
              columns.length > 4 && 'px-0 text-[0.6875rem]',
            )}
          >
            <span className="flex items-center gap-1.5 text-base leading-none font-semibold tabular-nums">
              <span aria-hidden="true" className={cn('size-2 rounded-full', STATUS_COLORS[status])} />
              {cards.length}
            </span>
            <span className="leading-tight">{columnLabel(status)}</span>
          </TabsTrigger>
        ))}
      </TabsList>
      {columns.map(({ status, cards }) => (
        <TabsContent key={status} value={status}>
          {cards.length === 0 && <EmptyColumn status={status} />}
          <ul className="grid gap-2">
            {cards.map((card) => (
              <li key={card.id} className="overflow-hidden rounded-md border bg-card shadow-xs">
                <Link
                  to={`/work-orders/${card.id}`}
                  state={{ fromBoard: true }}
                  className="block p-3 outline-none focus-visible:bg-muted"
                >
                  <CardText card={card} renderPerson={renderPerson} />
                </Link>
                {STATUS_MOVES[status] && (
                  <div className="flex gap-2 px-3 pb-3">
                    {STATUS_MOVES[status].map((move, index, moves) => (
                      <Button
                        key={move.status}
                        variant={index === moves.length - 1 ? 'default' : 'outline'}
                        className="flex-1"
                        disabled={movingId !== null}
                        onClick={() => onMove(card, move.status)}
                      >
                        {move.label}
                        <span className="sr-only">, {card.plate}</span>
                      </Button>
                    ))}
                  </div>
                )}
              </li>
            ))}
          </ul>
        </TabsContent>
      ))}
    </Tabs>
  )
}

function ColumnName({ status, count }) {
  return (
    <>
      <span aria-hidden="true" className={cn('size-2.5 rounded-full', STATUS_COLORS[status])} />
      {columnLabel(status)}
      <span className="text-muted-foreground tabular-nums">{count}</span>
    </>
  )
}

function CardText({ card, renderPerson }) {
  return (
    <span className="grid justify-items-start gap-1.5">
      {card.status === 'BOOKED' && (
        <span className="font-semibold tabular-nums">{formatDateTime(card.scheduledAt)}</span>
      )}
      <Plate>{card.plate}</Plate>
      <span className="wrap-anywhere">
        {card.make} {card.model}
      </span>
      <span className="line-clamp-2 wrap-anywhere text-muted-foreground">{card.reason}</span>
      <span className="mt-0.5 min-w-0">{renderPerson(card)}</span>
    </span>
  )
}

function EmptyColumn({ status }) {
  return (
    <p className="px-2 py-6 text-center text-sm text-muted-foreground">
      {status === 'BOOKED' ? 'Нема термини' : 'Нема налози'}
    </p>
  )
}
