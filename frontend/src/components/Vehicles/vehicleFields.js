import { FUEL_TYPE_LABELS } from '@/constants/labels'

/** A vehicle's own fields for its side panel, the ones that both roles see. */
export function vehicleFields(vehicle) {
  return [
    { label: 'Марка', value: vehicle.make },
    { label: 'Модел', value: vehicle.model },
    { label: 'Година', value: vehicle.year },
    { label: 'Гориво', value: FUEL_TYPE_LABELS[vehicle.fuelType] },
    { label: 'Број на шасија', value: vehicle.vin },
  ]
}
