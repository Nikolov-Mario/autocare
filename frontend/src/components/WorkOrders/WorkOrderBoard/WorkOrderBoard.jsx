import { useCallback, useEffect, useState } from 'react'
import { Plus, RotateCw, UserRound } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Select, SelectContent, SelectItem, SelectSeparator, SelectTrigger, SelectValue } from '@/components/ui/select'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import PlateWarning from '@/components/Common/PlateWarning/PlateWarning'
import SearchInput from '@/components/Common/SearchInput/SearchInput'
import StickyMessage from '@/components/Common/StickyMessage/StickyMessage'
import KanbanBoard from '@/components/WorkOrders/KanbanBoard/KanbanBoard'
import MoveRefusal from '@/components/WorkOrders/MoveRefusal/MoveRefusal'
import NewWalkInDialog from '@/components/WorkOrders/NewWalkInDialog/NewWalkInDialog'
import workOrderRepository from '@/repository/workOrderRepository'
import { hasCyrillic } from '@/util/format'
import { useAddressParam } from '@/util/useAddressParam'
import { useAssignablePeople } from '@/util/useAssignablePeople'
import { useBoard } from '@/util/useBoard'

const SEARCH_DELAY_MS = 300

// The filter's two values that aren't a person's id. Only the second one is in the address.
const EVERYONE = 'all'
const UNASSIGNED = 'none'

/** The admin's board: every work order in the shop, and the ones completed today. */
export default function WorkOrderBoard() {
  const { people } = useAssignablePeople()
  // "?mechanic=2&plate=sk12", or "?mechanic=none" for the ones without a mechanic.
  const [mechanic, setMechanic] = useAddressParam('mechanic')
  const [plate, setPlate] = useAddressParam('plate')
  const [search, setSearch] = usePlateSearch(plate, setPlate)

  const find = useCallback(
    () =>
      workOrderRepository.findBoard({
        mechanicId: mechanic && mechanic !== UNASSIGNED ? mechanic : undefined,
        unassigned: mechanic === UNASSIGNED,
        plate,
      }),
    [mechanic, plate],
  )
  const board = useBoard(find)

  const [adding, setAdding] = useState(false)
  const [notice, setNotice] = useState('')

  const clearMessages = () => {
    setNotice('')
    board.clearRefusal()
  }

  const handleAdded = (vehicle) => {
    setAdding(false)
    setNotice(`Отворен е налог за ${vehicle.plate}.`)
    board.reload()
  }

  const chosen = mechanic || EVERYONE
  const known = [EVERYONE, UNASSIGNED].includes(chosen) || people.some((person) => String(person.id) === chosen)

  return (
    <section className="grid grid-cols-[minmax(0,1fr)] gap-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-semibold tracking-tight">Сервисни налози</h1>
        <div className="flex flex-wrap gap-2">
          <Button
            variant="outline"
            disabled={board.loading}
            onClick={() => {
              clearMessages()
              board.reload()
            }}
          >
            <RotateCw aria-hidden="true" />
            Освежи
          </Button>
          <Button
            onClick={() => {
              clearMessages()
              setAdding(true)
            }}
          >
            <Plus aria-hidden="true" />
            Нов налог
          </Button>
        </div>
      </div>

      <div className="flex flex-wrap items-start gap-3">
        <div className="grid w-full max-w-sm gap-2 md:w-64">
          <SearchInput
            label="Пребарај по табличка"
            placeholder="Табличка"
            autoComplete="off"
            autoCapitalize="characters"
            spellCheck={false}
            value={search}
            onChange={setSearch}
          />
          <div aria-live="polite" className="text-xs empty:hidden">
            {hasCyrillic(search) && <PlateWarning />}
          </div>
        </div>
        <Select value={chosen} onValueChange={(value) => setMechanic(value === EVERYONE ? '' : value)}>
          <SelectTrigger aria-label="Механичар" className="w-full max-w-sm md:w-56">
            <SelectValue />
          </SelectTrigger>
          <SelectContent position="popper" className="max-h-72">
            <SelectItem value={EVERYONE}>Сите налози</SelectItem>
            <SelectItem value={UNASSIGNED}>Недоделени</SelectItem>
            <SelectSeparator />
            {people.map((person) => (
              <SelectItem key={person.id} value={String(person.id)}>
                {person.name}
              </SelectItem>
            ))}
            {/* An older link can name someone who has been deactivated since. */}
            {!known && people.length > 0 && <SelectItem value={chosen}>Деактивиран механичар</SelectItem>}
          </SelectContent>
        </Select>
      </div>

      <FormMessage>{board.error}</FormMessage>
      <MoveRefusal refusal={board.refusal} />
      <StickyMessage kind="success">{!board.refusal && notice}</StickyMessage>

      {board.loaded ? (
        <KanbanBoard
          cards={board.cards}
          movingId={board.movingId}
          loading={board.loading}
          onMove={(card, status) => {
            setNotice('')
            board.move(card, status)
          }}
          renderPerson={(card) => <Mechanic mechanic={card.mechanic} />}
        />
      ) : (
        <p className="text-muted-foreground">Се вчитува…</p>
      )}

      <NewWalkInDialog open={adding} onClose={() => setAdding(false)} onSaved={handleAdded} />
    </section>
  )
}

function Mechanic({ mechanic }) {
  if (!mechanic) {
    return (
      <Badge variant="outline" className="border-dashed border-foreground/50">
        Недоделен
      </Badge>
    )
  }
  return (
    <span className="flex items-center gap-1.5 text-xs">
      <UserRound aria-hidden="true" className="size-3.5 shrink-0 text-muted-foreground" />
      <span className="wrap-anywhere">{mechanic.name}</span>
    </span>
  )
}

/** The text in the search box. It goes in the address once typing stops, and follows it when that changes. */
function usePlateSearch(plate, setPlate) {
  const [search, setSearch] = useState(plate)
  const [followed, setFollowed] = useState(plate)

  if (plate !== followed) {
    setFollowed(plate)
    if (plate !== search.trim()) {
      setSearch(plate)
    }
  }

  useEffect(() => {
    if (search.trim() === plate) {
      return undefined
    }
    const timer = setTimeout(() => setPlate(search.trim()), SEARCH_DELAY_MS)
    return () => clearTimeout(timer)
  }, [search, plate, setPlate])

  return [search, setSearch]
}
