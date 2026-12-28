import { CarFront, Pencil, Plus, RotateCcw, Trash2, UserRoundPen } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { DropdownMenuItem, DropdownMenuSeparator } from '@/components/ui/dropdown-menu'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import GroupedList from '@/components/Common/GroupedList/GroupedList'
import InactiveSwitch from '@/components/Common/InactiveSwitch/InactiveSwitch'
import ListPagination from '@/components/Common/ListPagination/ListPagination'
import RowMenu from '@/components/Common/RowMenu/RowMenu'
import SearchInput from '@/components/Common/SearchInput/SearchInput'
import SortSelect from '@/components/Common/SortSelect/SortSelect'
import RecordPanels from '@/components/Records/RecordPanels/RecordPanels'
import { useRecords } from '@/components/Records/RecordPanels/useRecords'
import VehicleRow from '@/components/Vehicles/VehicleRow/VehicleRow'
import vehicleRepository from '@/repository/vehicleRepository'
import { formatPhone, fullName } from '@/util/format'
import { VEHICLE_HEADINGS } from '@/util/groups'
import { usePagedList } from '@/util/usePagedList'

const SORT_OPTIONS = [
  { field: 'plate', label: 'Табличка' },
  { field: 'make', label: 'Марка' },
  { field: 'model', label: 'Модел' },
  { field: 'year', label: 'Година' },
  { field: 'owner', label: 'Сопственик' },
]
const DEFAULT_SORT = { field: 'plate', direction: 'asc' }

/** The admin's vehicles screen: every vehicle with its owner, in groups, and a vehicle's detail in a side panel. */
export default function VehicleList() {
  const list = usePagedList(vehicleRepository.findAll, DEFAULT_SORT)
  const records = useRecords(list.reload)
  const { panel, message } = records

  return (
    <section className="mx-auto grid max-w-page gap-6">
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
        <SortSelect options={SORT_OPTIONS} sort={list.sort} onSortChange={list.setSort} />
        <InactiveSwitch checked={list.includeInactive} onCheckedChange={list.setIncludeInactive} />
      </div>

      <FormMessage>{list.error}</FormMessage>
      {!panel.record && <FormMessage kind={message?.kind}>{message?.text}</FormMessage>}

      <GroupedList
        records={list.records}
        headingOf={VEHICLE_HEADINGS[list.recordsSort?.field]}
        loading={list.loading}
      >
        {(vehicle) => (
          <VehicleRow
            key={vehicle.id}
            vehicle={vehicle}
            link={panel.linkTo('vehicle', vehicle.id)}
            menu={<VehicleMenu vehicle={vehicle} {...records.vehicleActions} />}
          >
            <Owner owner={vehicle.owner} />
          </VehicleRow>
        )}
      </GroupedList>

      <ListPagination page={list.page} disabled={list.loading} onPageChange={list.setPage} />

      <RecordPanels records={records} />
    </section>
  )
}

function VehicleMenu({ vehicle, onEdit, onChangeOwner, onDeactivate, onReactivate, onDelete }) {
  return (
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
  )
}

function Owner({ owner }) {
  return (
    <>
      <span className="flex flex-wrap items-center gap-x-2 gap-y-1 wrap-anywhere">
        {fullName(owner)}
        {!owner.active && <Badge variant="outline">Неактивен</Badge>}
      </span>
      <span className="block text-xs whitespace-nowrap text-muted-foreground">{formatPhone(owner.phone)}</span>
    </>
  )
}
