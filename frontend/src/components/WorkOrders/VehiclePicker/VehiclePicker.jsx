import { Badge } from '@/components/ui/badge'
import RecordPicker from '@/components/Common/RecordPicker/RecordPicker'
import vehicleRepository from '@/repository/vehicleRepository'
import { fullName, vehicleName } from '@/util/format'

/**
 * Picks the vehicle a work order is for. Only active vehicles of active customers are offered, searched on the
 * server by plate or owner; the ones already in the shop are marked. The other props come from FormField.
 */
export default function VehiclePicker(props) {
  return (
    <RecordPicker
      find={vehicleRepository.findForWorkOrder}
      placeholder="Изберете возило"
      searchLabel="Табличка или сопственик"
      emptyText="Нема активно возило со таа табличка или сопственик."
      moreText="Внесете табличка или сопственик за да најдете друго."
      renderValue={(vehicle) => `${vehicle.plate}, ${vehicleName(vehicle)}`}
      renderItem={(vehicle) => (
        <>
          <span className="flex flex-wrap items-center gap-x-2 gap-y-1">
            <span className="font-medium">{vehicle.plate}</span>
            {vehicle.inShop && <Badge variant="outline">Во сервисот</Badge>}
          </span>
          <span className="block text-xs wrap-anywhere text-muted-foreground">
            {vehicleName(vehicle)}, {fullName(vehicle.owner)}
          </span>
        </>
      )}
      {...props}
    />
  )
}
