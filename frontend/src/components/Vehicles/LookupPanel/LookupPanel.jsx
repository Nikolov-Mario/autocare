import { Badge } from '@/components/ui/badge'
import { SheetHeader, SheetTitle } from '@/components/ui/sheet'
import DetailList from '@/components/Common/DetailList/DetailList'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import RecordPanel from '@/components/Common/RecordPanel/RecordPanel'
import VehicleHistory from '@/components/Vehicles/VehicleHistory/VehicleHistory'
import { vehicleFields } from '@/components/Vehicles/vehicleFields'
import vehicleRepository from '@/repository/vehicleRepository'
import { useRecord } from '@/util/useRecord'

/** A vehicle's detail in a side panel, for a mechanic: its fields and service history, without any customer. */
export default function LookupPanel({ id, onClose }) {
  return (
    <RecordPanel id={id} onClose={onClose}>
      {(shownId) => <LookupDetail key={shownId} id={shownId} />}
    </RecordPanel>
  )
}

function LookupDetail({ id }) {
  const { record: vehicle, error } = useRecord(vehicleRepository.lookupById, id)

  return (
    <>
      <SheetHeader className="p-0 pr-10">
        <SheetTitle className="flex flex-wrap items-center gap-2 text-lg">
          {vehicle ? vehicle.plate : 'Возило'}
          {vehicle && !vehicle.active && <Badge variant="outline">Неактивно</Badge>}
        </SheetTitle>
      </SheetHeader>

      <FormMessage>{error}</FormMessage>
      {!vehicle && !error && <p className="text-muted-foreground">Се вчитува…</p>}

      {vehicle && (
        <>
          <DetailList items={vehicleFields(vehicle)} />
          <VehicleHistory vehicleId={vehicle.id} find={vehicleRepository.lookupHistory} />
        </>
      )}
    </>
  )
}
