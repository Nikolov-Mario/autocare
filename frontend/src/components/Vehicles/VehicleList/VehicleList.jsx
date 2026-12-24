import { useState } from 'react'
import { CarFront, Pencil, Plus, RotateCcw, Trash2, UserRoundPen } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { DropdownMenuItem, DropdownMenuSeparator } from '@/components/ui/dropdown-menu'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import ConfirmDialog from '@/components/Common/ConfirmDialog/ConfirmDialog'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import InactiveSwitch from '@/components/Common/InactiveSwitch/InactiveSwitch'
import ListPagination from '@/components/Common/ListPagination/ListPagination'
import RowMenu from '@/components/Common/RowMenu/RowMenu'
import SearchInput from '@/components/Common/SearchInput/SearchInput'
import SortableHead from '@/components/Common/SortableHead/SortableHead'
import SortSelect from '@/components/Common/SortSelect/SortSelect'
import ChangeOwnerDialog from '@/components/Vehicles/ChangeOwnerDialog/ChangeOwnerDialog'
import VehicleFormDialog from '@/components/Vehicles/VehicleFormDialog/VehicleFormDialog'
import VehiclePanel from '@/components/Vehicles/VehiclePanel/VehiclePanel'
import { FUEL_TYPE_LABELS } from '@/constants/labels'
import vehicleRepository from '@/repository/vehicleRepository'
import { formatPhone, fullName, vehicleName } from '@/util/format'
import { usePagedList } from '@/util/usePagedList'
import { useRecordPanel } from '@/util/useRecordPanel'
import { cn } from '@/lib/utils'

const SORT_OPTIONS = [
  { field: 'plate', label: 'Табличка' },
  { field: 'make', label: 'Марка' },
  { field: 'model', label: 'Модел' },
  { field: 'year', label: 'Година' },
  { field: 'owner', label: 'Сопственик' },
]
const DEFAULT_SORT = { field: 'plate', direction: 'asc' }

/** The admin's vehicles screen: every vehicle with its owner, and a vehicle's detail in a side panel over the list. */
export default function VehicleList() {
  const list = usePagedList(vehicleRepository.findAll, DEFAULT_SORT)
  const panel = useRecordPanel('vehicle')
  // What was just done, or why it was refused: {kind, text}. Shown in the panel while it's open, else above the list.
  const [message, setMessage] = useState(null)

  // Which dialog is open, and for which vehicle.
  const [form, setForm] = useState(null)
  const [changingOwner, setChangingOwner] = useState(null)
  const [confirming, setConfirming] = useState(null)

  const succeed = (text) => {
    setMessage({ kind: 'success', text })
    list.reload()
  }

  const openPanel = (id) => {
    setMessage(null)
    panel.open(id)
  }

  const closePanel = () => {
    setMessage(null)
    panel.close()
  }

  const openCreate = () => {
    setMessage(null)
    setForm({})
  }

  const openEdit = (vehicle) => {
    setMessage(null)
    setForm({ vehicle })
  }

  const handleSaved = (vehicle, created) => {
    setForm(null)
    succeed(created ? `Возилото ${vehicle.plate} е додадено.` : `Промените за ${vehicle.plate} се зачувани.`)
    if (created) {
      panel.open(vehicle.id)
    }
  }

  // The plate or VIN belonged to another vehicle, which is opened instead, after reactivating it if needed.
  const handleOpenExisting = (id, reactivated) => {
    setForm(null)
    if (reactivated) {
      succeed(`Возилото ${reactivated.plate} е повторно активно.`)
    }
    panel.open(id)
  }

  const openChangeOwner = (vehicle) => {
    setMessage(null)
    setChangingOwner(vehicle)
  }

  const handleOwnerChanged = (vehicle) => {
    setChangingOwner(null)
    succeed(`${vehicle.plate} сега се води на ${fullName(vehicle.owner)}.`)
  }

  const askDeactivate = (vehicle) => {
    setMessage(null)
    setConfirming({
      title: `Да се деактивира ${vehicle.plate}?`,
      description:
        'Возилото нема да се прикажува во листата и за него нема да може да се закаже термин или да се отвори нов налог додека повторно не се активира. Ако е во сервисот, прво завршете го или откажете го налогот, а ако има закажан термин, прво откажете го.',
      confirmLabel: 'Деактивирај',
      savingLabel: 'Се деактивира…',
      destructive: true,
      run: async () => {
        await vehicleRepository.deactivate(vehicle.id)
        succeed(`Возилото ${vehicle.plate} е деактивирано.`)
      },
    })
  }

  const askDelete = (vehicle) => {
    setMessage(null)
    setConfirming({
      title: `Да се избрише ${vehicle.plate}?`,
      description: `${vehicleName(vehicle)}. Нема сервисни налози. Бришењето не може да се врати.`,
      confirmLabel: 'Избриши',
      savingLabel: 'Се брише…',
      destructive: true,
      run: async () => {
        await vehicleRepository.remove(vehicle.id)
        if (panel.id) {
          panel.close()
        }
        succeed(`Возилото ${vehicle.plate} е избришано.`)
      },
    })
  }

  const handleReactivate = async (vehicle) => {
    setMessage(null)
    try {
      await vehicleRepository.reactivate(vehicle.id)
      succeed(`Возилото ${vehicle.plate} е повторно активно.`)
    } catch (apiError) {
      setMessage({ kind: 'error', text: apiError.message })
    }
  }

  const actions = {
    onEdit: openEdit,
    onChangeOwner: openChangeOwner,
    onDeactivate: askDeactivate,
    onReactivate: handleReactivate,
    onDelete: askDelete,
  }
  const sortProps = { sort: list.sort, onSortChange: list.setSort }

  return (
    <section className="grid max-w-6xl gap-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-semibold tracking-tight">Возила</h1>
        <Button onClick={openCreate}>
          <Plus aria-hidden="true" />
          Ново возило
        </Button>
      </div>

      <div className="flex flex-wrap items-center gap-x-6 gap-y-3">
        <SearchInput
          label="Пребарај по табличка или сопственик"
          placeholder="Табличка или сопственик"
          value={list.search}
          onChange={list.setSearch}
        />
        <SortSelect options={SORT_OPTIONS} {...sortProps} />
        <InactiveSwitch checked={list.includeInactive} onCheckedChange={list.setIncludeInactive} />
      </div>

      <FormMessage>{list.error}</FormMessage>
      {!panel.id && <FormMessage kind={message?.kind}>{message?.text}</FormMessage>}

      <div className="overflow-hidden rounded-lg border bg-card">
        <Table>
          <TableHeader>
            <TableRow>
              <SortableHead field="plate" label="Табличка" compactLabel="Возило" className="px-4" {...sortProps} />
              <SortableHead field="make" label="Марка" className="hidden lg:table-cell" {...sortProps} />
              <SortableHead field="model" label="Модел" className="hidden lg:table-cell" {...sortProps} />
              <SortableHead field="year" label="Година" className="hidden lg:table-cell" {...sortProps} />
              <TableHead className="hidden lg:table-cell">Гориво</TableHead>
              <SortableHead field="owner" label="Сопственик" className="hidden sm:table-cell" {...sortProps} />
              <TableHead className="w-12">
                <span className="sr-only">Дејства</span>
              </TableHead>
            </TableRow>
          </TableHeader>
          <TableBody aria-busy={list.loading}>
            {list.records.map((vehicle) => (
              <VehicleRow key={vehicle.id} vehicle={vehicle} onOpen={openPanel} {...actions} />
            ))}
            {list.records.length === 0 && (
              <TableRow className="hover:bg-transparent">
                <TableCell colSpan={7} className="py-10 text-muted-foreground">
                  {list.loading ? 'Се вчитува…' : 'Нема записи'}
                </TableCell>
              </TableRow>
            )}
          </TableBody>
        </Table>
      </div>

      <ListPagination page={list.page} disabled={list.loading} onPageChange={list.setPage} />

      <VehiclePanel id={panel.id} version={list.version} message={message} onClose={closePanel} {...actions} />
      <VehicleFormDialog
        form={form}
        onClose={() => setForm(null)}
        onSaved={handleSaved}
        onOpenExisting={handleOpenExisting}
      />
      <ChangeOwnerDialog vehicle={changingOwner} onClose={() => setChangingOwner(null)} onSaved={handleOwnerChanged} />
      <ConfirmDialog action={confirming} onClose={() => setConfirming(null)} />
    </section>
  )
}

function VehicleRow({ vehicle, onOpen, onEdit, onChangeOwner, onDeactivate, onReactivate, onDelete }) {
  const fuelType = FUEL_TYPE_LABELS[vehicle.fuelType]

  return (
    <TableRow
      onClick={() => onOpen(vehicle.id)}
      className={cn('cursor-pointer', !vehicle.active && 'text-muted-foreground')}
    >
      <TableCell className="px-4 whitespace-normal">
        <div className="flex flex-wrap items-center justify-center gap-x-2 gap-y-1">
          {/* A click anywhere in the row opens the panel; the button makes that reachable with the keyboard. */}
          <button
            type="button"
            className="cursor-pointer rounded-sm font-medium whitespace-nowrap outline-none hover:underline focus-visible:ring-3 focus-visible:ring-ring/50"
          >
            {vehicle.plate}
          </button>
          {!vehicle.active && <Badge variant="outline">Неактивно</Badge>}
        </div>
        <div className="text-xs wrap-anywhere text-muted-foreground lg:hidden">
          {[vehicleName(vehicle), fuelType].filter(Boolean).join(' · ')}
        </div>
        <div className="mt-1 text-xs sm:hidden">
          <Owner owner={vehicle.owner} />
        </div>
      </TableCell>
      <TableCell className="hidden wrap-anywhere whitespace-normal lg:table-cell">{vehicle.make}</TableCell>
      <TableCell className="hidden wrap-anywhere whitespace-normal lg:table-cell">{vehicle.model}</TableCell>
      <TableCell className="hidden tabular-nums lg:table-cell">{vehicle.year}</TableCell>
      <TableCell className="hidden lg:table-cell">{fuelType}</TableCell>
      <TableCell className="hidden whitespace-normal sm:table-cell">
        <Owner owner={vehicle.owner} />
      </TableCell>
      <RowMenu name={vehicle.plate}>
        <DropdownMenuItem onSelect={() => onEdit(vehicle)}>
          <Pencil aria-hidden="true" />
          Уреди
        </DropdownMenuItem>
        <DropdownMenuItem onSelect={() => onChangeOwner(vehicle)}>
          <UserRoundPen aria-hidden="true" />
          Промени сопственик
        </DropdownMenuItem>
        <DropdownMenuSeparator />
        {vehicle.active ? (
          <DropdownMenuItem variant="destructive" onSelect={() => onDeactivate(vehicle)}>
            <CarFront aria-hidden="true" />
            Деактивирај
          </DropdownMenuItem>
        ) : (
          <DropdownMenuItem onSelect={() => onReactivate(vehicle)}>
            <RotateCcw aria-hidden="true" />
            Реактивирај
          </DropdownMenuItem>
        )}
        {vehicle.workOrderCount === 0 && (
          <DropdownMenuItem variant="destructive" onSelect={() => onDelete(vehicle)}>
            <Trash2 aria-hidden="true" />
            Избриши
          </DropdownMenuItem>
        )}
      </RowMenu>
    </TableRow>
  )
}

function Owner({ owner }) {
  return (
    <>
      <span className="flex flex-wrap items-center justify-center gap-x-2 gap-y-1 wrap-anywhere">
        {fullName(owner)}
        {!owner.active && <Badge variant="outline">Неактивен</Badge>}
      </span>
      <span className="block text-xs whitespace-nowrap text-muted-foreground">{formatPhone(owner.phone)}</span>
    </>
  )
}
