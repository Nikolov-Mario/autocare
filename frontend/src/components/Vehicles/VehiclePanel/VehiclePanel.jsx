import { Link } from 'react-router'
import { CarFront, ChevronRight, Pencil, RotateCcw, Trash2, UserRoundPen } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { SheetHeader, SheetTitle } from '@/components/ui/sheet'
import DetailList from '@/components/Common/DetailList/DetailList'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import RecordPanel from '@/components/Common/RecordPanel/RecordPanel'
import { FUEL_TYPE_LABELS } from '@/constants/labels'
import vehicleRepository from '@/repository/vehicleRepository'
import { formatPhone, fullName } from '@/util/format'
import { useRecord } from '@/util/useRecord'
import { customerPanelPath } from '@/util/useRecordPanel'

/** A vehicle's detail in a side panel, for the admin: its fields, its owner, and what can be done with it. */
export default function VehiclePanel({ id, onClose, ...detailProps }) {
  return (
    <RecordPanel id={id} onClose={onClose}>
      {(shownId) => <VehicleDetail key={shownId} id={shownId} {...detailProps} />}
    </RecordPanel>
  )
}

function VehicleDetail({ id, version, message, onEdit, onChangeOwner, onDeactivate, onReactivate, onDelete }) {
  const { record: vehicle, error } = useRecord(vehicleRepository.findById, id, version)

  return (
    <>
      <SheetHeader className="p-0 pr-10">
        <SheetTitle className="flex flex-wrap items-center gap-2 text-lg">
          {vehicle ? vehicle.plate : 'Возило'}
          {vehicle && !vehicle.active && <Badge variant="outline">Неактивно</Badge>}
        </SheetTitle>
      </SheetHeader>

      <FormMessage>{error}</FormMessage>
      <FormMessage kind={message?.kind}>{message?.text}</FormMessage>
      {!vehicle && !error && <p className="text-muted-foreground">Се вчитува…</p>}

      {vehicle && (
        <>
          <div className="flex flex-wrap gap-2">
            <Button variant="outline" size="sm" onClick={() => onEdit(vehicle)}>
              <Pencil aria-hidden="true" />
              Уреди
            </Button>
            {vehicle.active ? (
              <Button variant="destructive" size="sm" onClick={() => onDeactivate(vehicle)}>
                <CarFront aria-hidden="true" />
                Деактивирај
              </Button>
            ) : (
              <Button variant="outline" size="sm" onClick={() => onReactivate(vehicle)}>
                <RotateCcw aria-hidden="true" />
                Реактивирај
              </Button>
            )}
            {vehicle.workOrderCount === 0 && (
              <Button variant="destructive" size="sm" onClick={() => onDelete(vehicle)}>
                <Trash2 aria-hidden="true" />
                Избриши
              </Button>
            )}
          </div>

          <DetailList
            items={[
              { label: 'Марка', value: vehicle.make },
              { label: 'Модел', value: vehicle.model },
              { label: 'Година', value: vehicle.year },
              { label: 'Гориво', value: FUEL_TYPE_LABELS[vehicle.fuelType] },
              { label: 'Број на шасија', value: vehicle.vin },
              { label: 'Забелешки', value: vehicle.notes },
            ]}
          />

          <section aria-labelledby="vehicle-owner-heading" className="grid gap-3">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <h3 id="vehicle-owner-heading" className="text-base font-medium">
                Сопственик
              </h3>
              <Button variant="outline" size="sm" onClick={() => onChangeOwner(vehicle)}>
                <UserRoundPen aria-hidden="true" />
                Промени сопственик
              </Button>
            </div>
            <Link
              to={customerPanelPath(vehicle.owner.id)}
              className="flex items-center gap-3 rounded-lg border px-3 py-2.5 outline-none hover:bg-muted/50 focus-visible:bg-muted"
            >
              <span className="min-w-0 flex-1">
                <span className="flex flex-wrap items-center gap-2 font-medium wrap-anywhere">
                  {fullName(vehicle.owner)}
                  {!vehicle.owner.active && <Badge variant="outline">Неактивен</Badge>}
                </span>
                <span className="block text-muted-foreground">{formatPhone(vehicle.owner.phone)}</span>
              </span>
              <ChevronRight aria-hidden="true" className="size-4 shrink-0 text-muted-foreground" />
            </Link>
          </section>
        </>
      )}
    </>
  )
}
