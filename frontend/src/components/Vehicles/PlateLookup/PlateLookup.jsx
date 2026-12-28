import FormMessage from '@/components/Common/FormMessage/FormMessage'
import GroupedList from '@/components/Common/GroupedList/GroupedList'
import InactiveSwitch from '@/components/Common/InactiveSwitch/InactiveSwitch'
import ListPagination from '@/components/Common/ListPagination/ListPagination'
import PlateWarning from '@/components/Common/PlateWarning/PlateWarning'
import SearchInput from '@/components/Common/SearchInput/SearchInput'
import LookupPanel from '@/components/Vehicles/LookupPanel/LookupPanel'
import VehicleRow from '@/components/Vehicles/VehicleRow/VehicleRow'
import vehicleRepository from '@/repository/vehicleRepository'
import { hasCyrillic } from '@/util/format'
import { plateHeading } from '@/util/groups'
import { usePagedList } from '@/util/usePagedList'
import { useRecordPanel } from '@/util/useRecordPanel'

/**
 * A mechanic's vehicles screen: finds vehicles by plate, grouped by town, and opens one with its service history in a
 * side panel. It never shows the owner or the admin's notes.
 */
export default function PlateLookup() {
  const list = usePagedList(vehicleRepository.lookup)
  const panel = useRecordPanel()
  // Spaces and dashes alone search for nothing, as on the server.
  const searching = /[^\s-]/.test(list.searched)
  const records = searching ? list.records : []

  return (
    <section className="mx-auto grid max-w-page gap-6">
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

      <GroupedList
        records={records}
        headingOf={plateHeading}
        loading={searching && list.loading}
        emptyText={searching ? undefined : 'Внесете табличка или дел од неа.'}
      >
        {(vehicle) => (
          <VehicleRow key={vehicle.id} vehicle={vehicle} link={panel.linkTo('vehicle', vehicle.id)}>
            {vehicle.vin && (
              <span className="text-xs wrap-anywhere text-muted-foreground">Шасија: {vehicle.vin}</span>
            )}
          </VehicleRow>
        )}
      </GroupedList>

      {searching && <ListPagination page={list.page} disabled={list.loading} onPageChange={list.setPage} />}

      <LookupPanel />
    </section>
  )
}
