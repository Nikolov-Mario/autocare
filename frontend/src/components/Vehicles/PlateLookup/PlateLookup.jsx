import { Badge } from '@/components/ui/badge'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import InactiveSwitch from '@/components/Common/InactiveSwitch/InactiveSwitch'
import ListPagination from '@/components/Common/ListPagination/ListPagination'
import PlateWarning from '@/components/Common/PlateWarning/PlateWarning'
import SearchInput from '@/components/Common/SearchInput/SearchInput'
import LookupPanel from '@/components/Vehicles/LookupPanel/LookupPanel'
import { FUEL_TYPE_LABELS } from '@/constants/labels'
import vehicleRepository from '@/repository/vehicleRepository'
import { hasCyrillic, vehicleName } from '@/util/format'
import { usePagedList } from '@/util/usePagedList'
import { useRecordPanel } from '@/util/useRecordPanel'
import { cn } from '@/lib/utils'

/**
 * A mechanic's vehicles screen: finds vehicles by plate, and opens one with its service history in a side panel. It
 * never shows the owner or the admin's notes.
 */
export default function PlateLookup() {
  const list = usePagedList(vehicleRepository.lookup)
  const panel = useRecordPanel('vehicle')
  // Spaces and dashes alone search for nothing, as on the server.
  const searching = /[^\s-]/.test(list.searched)
  const records = searching ? list.records : []

  return (
    <section className="grid max-w-5xl gap-6">
      <h1 className="text-2xl font-semibold tracking-tight">Возила</h1>

      <div className="flex flex-wrap items-start gap-x-6 gap-y-3">
        <div className="grid w-full max-w-sm gap-2">
          <SearchInput
            label="Пребарај по табличка"
            placeholder="Табличка"
            autoComplete="off"
            autoCapitalize="characters"
            spellCheck={false}
            aria-describedby="plate-hint"
            value={list.search}
            onChange={list.setSearch}
          />
          <div id="plate-hint" aria-live="polite" className="text-xs">
            {hasCyrillic(list.search) ? (
              <PlateWarning />
            ) : (
              <p className="text-muted-foreground">Табличките се пишуваат со латинични букви, на пр. SK 1234 AB.</p>
            )}
          </div>
        </div>
        <InactiveSwitch checked={list.includeInactive} onCheckedChange={list.setIncludeInactive} />
      </div>

      <FormMessage>{list.error}</FormMessage>

      <div className="overflow-hidden rounded-lg border bg-card">
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead className="px-4">Табличка</TableHead>
              <TableHead className="hidden sm:table-cell">Возило</TableHead>
              <TableHead className="hidden sm:table-cell">Гориво</TableHead>
              <TableHead className="hidden px-4 lg:table-cell">Број на шасија</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody aria-busy={list.loading}>
            {records.map((vehicle) => (
              <LookupRow key={vehicle.id} vehicle={vehicle} onOpen={panel.open} />
            ))}
            {records.length === 0 && (
              <TableRow className="hover:bg-transparent">
                <TableCell colSpan={4} className="py-10 whitespace-normal text-muted-foreground">
                  {!searching && 'Внесете табличка или дел од неа.'}
                  {searching && (list.loading ? 'Се вчитува…' : 'Нема записи')}
                </TableCell>
              </TableRow>
            )}
          </TableBody>
        </Table>
      </div>

      {searching && <ListPagination page={list.page} disabled={list.loading} onPageChange={list.setPage} />}

      <LookupPanel id={panel.id} onClose={panel.close} />
    </section>
  )
}

function LookupRow({ vehicle, onOpen }) {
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
        <div className="text-xs wrap-anywhere text-muted-foreground sm:hidden">
          {[vehicleName(vehicle), fuelType].filter(Boolean).join(' · ')}
        </div>
        {vehicle.vin && (
          <div className="text-xs text-muted-foreground lg:hidden">Шасија: {vehicle.vin}</div>
        )}
      </TableCell>
      <TableCell className="hidden wrap-anywhere whitespace-normal sm:table-cell">{vehicleName(vehicle)}</TableCell>
      <TableCell className="hidden sm:table-cell">{fuelType}</TableCell>
      <TableCell className="hidden px-4 lg:table-cell">{vehicle.vin}</TableCell>
    </TableRow>
  )
}
