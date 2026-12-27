import { CarFront, Pencil, Plus, RotateCcw, Trash2, UserRoundPen } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { DropdownMenuItem, DropdownMenuSeparator } from '@/components/ui/dropdown-menu'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import InactiveSwitch from '@/components/Common/InactiveSwitch/InactiveSwitch'
import ListPagination from '@/components/Common/ListPagination/ListPagination'
import RowMenu from '@/components/Common/RowMenu/RowMenu'
import SearchInput from '@/components/Common/SearchInput/SearchInput'
import SortableHead from '@/components/Common/SortableHead/SortableHead'
import SortSelect from '@/components/Common/SortSelect/SortSelect'
import RecordPanels from '@/components/Records/RecordPanels/RecordPanels'
import { useRecords } from '@/components/Records/RecordPanels/useRecords'
import { FUEL_TYPE_LABELS } from '@/constants/labels'
import vehicleRepository from '@/repository/vehicleRepository'
import { formatPhone, fullName, vehicleName } from '@/util/format'
import { usePagedList } from '@/util/usePagedList'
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
  const records = useRecords(list.reload)
  const { panel, message } = records
  const sortProps = { sort: list.sort, onSortChange: list.setSort }

  return (
    <section className="grid max-w-6xl gap-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-semibold tracking-tight">Возила</h1>
        <Button onClick={records.addVehicle}>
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
      {!panel.record && <FormMessage kind={message?.kind}>{message?.text}</FormMessage>}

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
              <VehicleRow
                key={vehicle.id}
                vehicle={vehicle}
                onOpen={(id) => panel.open('vehicle', id)}
                {...records.vehicleActions}
              />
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

      <RecordPanels records={records} />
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
