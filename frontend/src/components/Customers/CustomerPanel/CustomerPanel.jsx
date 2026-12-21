import { Link } from 'react-router'
import { ChevronRight, Pencil, Plus, Trash2, UserCheck, UserX } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { SheetHeader, SheetTitle } from '@/components/ui/sheet'
import DetailList from '@/components/Common/DetailList/DetailList'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import RecordPanel from '@/components/Common/RecordPanel/RecordPanel'
import customerRepository from '@/repository/customerRepository'
import { formatPhone, fullName, vehicleName } from '@/util/format'
import { useRecord } from '@/util/useRecord'
import { vehiclePanelPath } from '@/util/useRecordPanel'

/** A customer's detail in a side panel: their fields, what can be done with them, and all their vehicles. */
export default function CustomerPanel({ id, onClose, ...detailProps }) {
  return (
    <RecordPanel id={id} onClose={onClose}>
      {(shownId) => <CustomerDetail key={shownId} id={shownId} {...detailProps} />}
    </RecordPanel>
  )
}

function CustomerDetail({ id, version, message, onEdit, onDeactivate, onReactivate, onDelete, onAddVehicle }) {
  const { record: customer, error } = useRecord(customerRepository.findById, id, version)

  return (
    <>
      <SheetHeader className="p-0 pr-10">
        <SheetTitle className="flex flex-wrap items-center gap-2 text-lg wrap-anywhere">
          {customer ? fullName(customer) : 'Клиент'}
          {customer && !customer.active && <Badge variant="outline">Неактивен</Badge>}
        </SheetTitle>
      </SheetHeader>

      <FormMessage>{error}</FormMessage>
      <FormMessage kind={message?.kind}>{message?.text}</FormMessage>
      {!customer && !error && <p className="text-muted-foreground">Се вчитува…</p>}

      {customer && (
        <>
          <div className="flex flex-wrap gap-2">
            <Button variant="outline" size="sm" onClick={() => onEdit(customer)}>
              <Pencil aria-hidden="true" />
              Уреди
            </Button>
            {customer.active ? (
              <Button variant="destructive" size="sm" onClick={() => onDeactivate(customer)}>
                <UserX aria-hidden="true" />
                Деактивирај
              </Button>
            ) : (
              <Button variant="outline" size="sm" onClick={() => onReactivate(customer)}>
                <UserCheck aria-hidden="true" />
                Реактивирај
              </Button>
            )}
            {customer.vehicles.length === 0 && customer.workOrderCount === 0 && (
              <Button variant="destructive" size="sm" onClick={() => onDelete(customer)}>
                <Trash2 aria-hidden="true" />
                Избриши
              </Button>
            )}
          </div>

          <DetailList
            items={[
              {
                label: 'Телефон',
                value: (
                  <a href={`tel:${customer.phone}`} className="text-primary hover:underline">
                    {formatPhone(customer.phone)}
                  </a>
                ),
              },
              {
                label: 'Е-пошта',
                value: customer.email && (
                  <a href={`mailto:${customer.email}`} className="text-primary hover:underline">
                    {customer.email}
                  </a>
                ),
              },
              { label: 'Адреса', value: customer.address },
              { label: 'Забелешки', value: customer.notes },
            ]}
          />

          <section aria-labelledby="customer-vehicles" className="grid gap-3">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <h3 id="customer-vehicles" className="text-base font-medium">
                Возила ({customer.vehicles.length})
              </h3>
              {customer.active && (
                <Button size="sm" onClick={() => onAddVehicle(customer)}>
                  <Plus aria-hidden="true" />
                  Додади возило
                </Button>
              )}
            </div>
            {!customer.active && (
              <p className="text-muted-foreground">За да додадете возило, прво активирајте го клиентот повторно.</p>
            )}
            {customer.vehicles.length === 0 ? (
              <p className="rounded-lg border border-dashed px-4 py-6 text-center text-muted-foreground">Нема возила</p>
            ) : (
              <ul className="divide-y overflow-hidden rounded-lg border">
                {customer.vehicles.map((vehicle) => (
                  <li key={vehicle.id}>
                    <Link
                      to={vehiclePanelPath(vehicle.id)}
                      className="flex items-center gap-3 px-3 py-2.5 outline-none hover:bg-muted/50 focus-visible:bg-muted"
                    >
                      <span className="min-w-0 flex-1">
                        <span className="flex flex-wrap items-center gap-2 font-medium">
                          {vehicle.plate}
                          {!vehicle.active && <Badge variant="outline">Неактивно</Badge>}
                        </span>
                        <span className="block wrap-anywhere text-muted-foreground">{vehicleName(vehicle)}</span>
                      </span>
                      <ChevronRight aria-hidden="true" className="size-4 shrink-0 text-muted-foreground" />
                    </Link>
                  </li>
                ))}
              </ul>
            )}
          </section>
        </>
      )}
    </>
  )
}
