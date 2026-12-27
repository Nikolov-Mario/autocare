import { Badge } from '@/components/ui/badge'
import ListRow from '@/components/Common/ListRow/ListRow'
import RowLink from '@/components/Common/RowLink/RowLink'
import Plate from '@/components/WorkOrders/Plate/Plate'
import { FUEL_TYPE_LABELS } from '@/constants/labels'
import { cn } from '@/lib/utils'

/**
 * A car in a list: its plate and the car itself, the same for both roles, then what only that list shows, in
 * `children`. `link` is what a <Link> to the car's panel needs.
 */
export default function VehicleRow({ vehicle, link, menu, children }) {
  return (
    <ListRow
      menu={menu}
      className={cn(
        'sm:grid-cols-[minmax(7.75rem,auto)_minmax(0,1fr)] xl:grid-cols-[minmax(7.75rem,auto)_minmax(0,1fr)_minmax(0,1fr)]',
        !vehicle.active && 'text-muted-foreground',
      )}
    >
      <RowLink {...link} className="flex justify-self-start">
        <Plate>{vehicle.plate}</Plate>
      </RowLink>
      <div>
        <div className="flex flex-wrap items-center gap-x-2 gap-y-1 font-medium wrap-anywhere">
          {vehicle.make} {vehicle.model}
          {!vehicle.active && <Badge variant="outline">Неактивно</Badge>}
        </div>
        <div className="text-xs text-muted-foreground">
          {[vehicle.year, FUEL_TYPE_LABELS[vehicle.fuelType]].filter(Boolean).join(' · ')}
        </div>
      </div>
      {children && <div className="sm:col-start-2 xl:col-start-auto">{children}</div>}
    </ListRow>
  )
}
