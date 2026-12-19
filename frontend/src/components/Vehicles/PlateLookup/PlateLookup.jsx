import { TriangleAlert } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import InactiveSwitch from '@/components/Common/InactiveSwitch/InactiveSwitch'
import ListPagination from '@/components/Common/ListPagination/ListPagination'
import SearchInput from '@/components/Common/SearchInput/SearchInput'
import { FUEL_TYPE_LABELS } from '@/constants/labels'
import vehicleRepository from '@/repository/vehicleRepository'
import { vehicleName } from '@/util/format'
import { usePagedList } from '@/util/usePagedList'
import { cn } from '@/lib/utils'

const CYRILLIC = /\p{Script=Cyrillic}/u

/** A mechanic's vehicles screen: finds vehicles by plate. It never shows the owner or the admin's notes. */
export default function PlateLookup() {
  const list = usePagedList(vehicleRepository.lookup)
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
            {CYRILLIC.test(list.search) ? (
              <p className="flex gap-1.5 text-destructive">
                <TriangleAlert aria-hidden="true" className="mt-px size-3.5 shrink-0" />
                Внесовте кирилични букви. Сменете ја тастатурата на латиница, на пр. SK 1234 AB.
              </p>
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
              <TableHead className="pl-4">Табличка</TableHead>
              <TableHead className="hidden sm:table-cell">Возило</TableHead>
              <TableHead className="hidden sm:table-cell">Гориво</TableHead>
              <TableHead className="hidden pr-4 lg:table-cell">Број на шасија</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody aria-busy={list.loading}>
            {records.map((vehicle) => (
              <LookupRow key={vehicle.id} vehicle={vehicle} />
            ))}
            {records.length === 0 && (
              <TableRow className="hover:bg-transparent">
                <TableCell colSpan={4} className="py-10 text-center whitespace-normal text-muted-foreground">
                  {!searching && 'Внесете табличка или дел од неа.'}
                  {searching && (list.loading ? 'Се вчитува…' : 'Нема записи')}
                </TableCell>
              </TableRow>
            )}
          </TableBody>
        </Table>
      </div>

      {searching && <ListPagination page={list.page} disabled={list.loading} onPageChange={list.setPage} />}
    </section>
  )
}

function LookupRow({ vehicle }) {
  const fuelType = FUEL_TYPE_LABELS[vehicle.fuelType]

  return (
    <TableRow className={cn(!vehicle.active && 'text-muted-foreground')}>
      <TableCell className="pl-4 align-top whitespace-normal">
        <div className="flex flex-wrap items-center gap-x-2 gap-y-1">
          <span className="font-medium whitespace-nowrap">{vehicle.plate}</span>
          {!vehicle.active && <Badge variant="outline">Неактивно</Badge>}
        </div>
        <div className="text-xs wrap-anywhere text-muted-foreground sm:hidden">
          {[vehicleName(vehicle), fuelType].filter(Boolean).join(' · ')}
        </div>
        {vehicle.vin && (
          <div className="text-xs text-muted-foreground lg:hidden">Шасија: {vehicle.vin}</div>
        )}
      </TableCell>
      <TableCell className="hidden align-top wrap-anywhere whitespace-normal sm:table-cell">{vehicleName(vehicle)}</TableCell>
      <TableCell className="hidden align-top sm:table-cell">{fuelType}</TableCell>
      <TableCell className="hidden pr-4 align-top lg:table-cell">{vehicle.vin}</TableCell>
    </TableRow>
  )
}
