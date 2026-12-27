import { Badge } from '@/components/ui/badge'
import { SheetHeader, SheetTitle } from '@/components/ui/sheet'
import DetailList from '@/components/Common/DetailList/DetailList'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import RecordPanel from '@/components/Common/RecordPanel/RecordPanel'
import VehicleHistory from '@/components/Vehicles/VehicleHistory/VehicleHistory'
import { vehicleFields } from '@/components/Vehicles/vehicleFields'
import vehicleRepository from '@/repository/vehicleRepository'
import { useRecord } from '@/util/useRecord'
import { useRecordPanel } from '@/util/useRecordPanel'

/**
 * The side panel for a mechanic: a vehicle's fields and service history, without any customer. It's opened with
 * useRecordPanel.
 */
export default function LookupPanel() {
  const { record, close } = useRecordPanel()
  // A mechanic can't open a customer, whatever the address says.
  return (
    <RecordPanel record={record?.type === 'vehicle' ? record : null} onClose={close}>
      {({ id }) => <LookupDetail key={id} id={id} />}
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
