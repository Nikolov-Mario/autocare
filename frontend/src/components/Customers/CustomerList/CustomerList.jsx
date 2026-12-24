import { useState } from 'react'
import { useNavigate } from 'react-router'
import { Pencil, Plus, Trash2, UserCheck, UserX } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { DropdownMenuItem, DropdownMenuSeparator } from '@/components/ui/dropdown-menu'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import ConfirmDialog from '@/components/Common/ConfirmDialog/ConfirmDialog'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import InactiveSwitch from '@/components/Common/InactiveSwitch/InactiveSwitch'
import ListPagination from '@/components/Common/ListPagination/ListPagination'
import RowMenu from '@/components/Common/RowMenu/RowMenu'
import SearchInput from '@/components/Common/SearchInput/SearchInput'
import SortableHead from '@/components/Common/SortableHead/SortableHead'
import SortSelect from '@/components/Common/SortSelect/SortSelect'
import CustomerFormDialog from '@/components/Customers/CustomerFormDialog/CustomerFormDialog'
import CustomerPanel from '@/components/Customers/CustomerPanel/CustomerPanel'
import VehicleFormDialog from '@/components/Vehicles/VehicleFormDialog/VehicleFormDialog'
import customerRepository from '@/repository/customerRepository'
import { formatPhone, fullName } from '@/util/format'
import { usePagedList } from '@/util/usePagedList'
import { useRecordPanel, vehiclePanelPath } from '@/util/useRecordPanel'
import { cn } from '@/lib/utils'

const SORT_OPTIONS = [
  { field: 'lastName', label: 'Презиме' },
  { field: 'firstName', label: 'Име' },
  { field: 'phone', label: 'Телефон' },
  { field: 'email', label: 'Е-пошта' },
]
const DEFAULT_SORT = { field: 'lastName', direction: 'asc' }

/** The customers screen: the list, and a customer's detail in a side panel over it. */
export default function CustomerList() {
  const navigate = useNavigate()
  const list = usePagedList(customerRepository.findAll, DEFAULT_SORT)
  const panel = useRecordPanel('customer')
  // What was just done, or why it was refused: {kind, text}. Shown in the panel while it's open, else above the list.
  const [message, setMessage] = useState(null)

  // Which dialog is open, and for whom.
  const [form, setForm] = useState(null)
  const [vehicleForm, setVehicleForm] = useState(null)
  const [confirming, setConfirming] = useState(null)

  const succeed = (text) => {
    setMessage({ kind: 'success', text })
    list.reload()
  }

  const openPanel = (id) => {
    setMessage(null)
    panel.open(id)
  }

  const closePanel = () => {
    setMessage(null)
    panel.close()
  }

  const openForm = (customer) => {
    setMessage(null)
    setForm({ customer })
  }

  const handleSaved = (customer, created) => {
    setForm(null)
    succeed(created ? `Клиентот ${fullName(customer)} е додаден.` : `Промените за ${fullName(customer)} се зачувани.`)
    if (created) {
      panel.open(customer.id)
    }
  }

  // The phone belonged to another customer, who is opened instead, after reactivating them if needed.
  const handleOpenExisting = (id, reactivated) => {
    setForm(null)
    if (reactivated) {
      succeed(`Клиентот ${fullName(reactivated)} е повторно активен.`)
    }
    panel.open(id)
  }

  const askDeactivate = (customer) => {
    setMessage(null)
    setConfirming({
      title: `Да се деактивира ${fullName(customer)}?`,
      description:
        'Клиентот нема да се прикажува во листата и нема да може да се избере како сопственик, а за неговите возила нема да може да се закаже термин или да се отвори нов налог додека повторно не се активира. Ако има возило во сервисот, прво завршете го или откажете го налогот, а ако има закажан термин, прво откажете го.',
      confirmLabel: 'Деактивирај',
      savingLabel: 'Се деактивира…',
      destructive: true,
      run: async () => {
        await customerRepository.deactivate(customer.id)
        succeed(`Клиентот ${fullName(customer)} е деактивиран.`)
      },
    })
  }

  const askDelete = (customer) => {
    setMessage(null)
    setConfirming({
      title: `Да се избрише ${fullName(customer)}?`,
      description: 'Клиентот нема возила и сервисни налози. Бришењето не може да се врати.',
      confirmLabel: 'Избриши',
      savingLabel: 'Се брише…',
      destructive: true,
      run: async () => {
        await customerRepository.remove(customer.id)
        if (panel.id) {
          panel.close()
        }
        succeed(`Клиентот ${fullName(customer)} е избришан.`)
      },
    })
  }

  const handleReactivate = async (customer) => {
    setMessage(null)
    try {
      await customerRepository.reactivate(customer.id)
      succeed(`Клиентот ${fullName(customer)} е повторно активен.`)
    } catch (apiError) {
      setMessage({ kind: 'error', text: apiError.message })
    }
  }

  const openVehicleForm = (customer) => {
    setMessage(null)
    setVehicleForm({ owner: customer })
  }

  const handleVehicleSaved = (vehicle) => {
    setVehicleForm(null)
    succeed(`Возилото ${vehicle.plate} е додадено.`)
  }

  const actions = {
    onEdit: openForm,
    onDeactivate: askDeactivate,
    onReactivate: handleReactivate,
    onDelete: askDelete,
  }
  const sortProps = { sort: list.sort, onSortChange: list.setSort }

  return (
    <section className="grid max-w-6xl gap-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-semibold tracking-tight">Клиенти</h1>
        <Button onClick={() => openForm(null)}>
          <Plus aria-hidden="true" />
          Нов клиент
        </Button>
      </div>

      <div className="flex flex-wrap items-center gap-x-6 gap-y-3">
        <SearchInput
          label="Пребарај по име или телефон"
          placeholder="Име или телефон"
          value={list.search}
          onChange={list.setSearch}
        />
        <SortSelect options={SORT_OPTIONS} {...sortProps} />
        <InactiveSwitch checked={list.includeInactive} onCheckedChange={list.setIncludeInactive} />
      </div>

      <FormMessage>{list.error}</FormMessage>
      {!panel.id && <FormMessage kind={message?.kind}>{message?.text}</FormMessage>}

      <div className="overflow-hidden rounded-lg border bg-card">
        <Table>
          <TableHeader>
            <TableRow>
              <SortableHead field="lastName" label="Презиме" compactLabel="Клиент" className="px-4" {...sortProps} />
              <SortableHead field="firstName" label="Име" className="hidden lg:table-cell" {...sortProps} />
              <SortableHead field="phone" label="Телефон" className="hidden sm:table-cell" {...sortProps} />
              <SortableHead field="email" label="Е-пошта" className="hidden lg:table-cell" {...sortProps} />
              <TableHead>Возила</TableHead>
              <TableHead className="w-12">
                <span className="sr-only">Дејства</span>
              </TableHead>
            </TableRow>
          </TableHeader>
          <TableBody aria-busy={list.loading}>
            {list.records.map((customer) => (
              <CustomerRow key={customer.id} customer={customer} onOpen={openPanel} {...actions} />
            ))}
            {list.records.length === 0 && (
              <TableRow className="hover:bg-transparent">
                <TableCell colSpan={6} className="py-10 text-muted-foreground">
                  {list.loading ? 'Се вчитува…' : 'Нема записи'}
                </TableCell>
              </TableRow>
            )}
          </TableBody>
        </Table>
      </div>

      <ListPagination page={list.page} disabled={list.loading} onPageChange={list.setPage} />

      <CustomerPanel
        id={panel.id}
        version={list.version}
        message={message}
        onClose={closePanel}
        onAddVehicle={openVehicleForm}
        {...actions}
      />
      <CustomerFormDialog
        form={form}
        onClose={() => setForm(null)}
        onSaved={handleSaved}
        onOpenExisting={handleOpenExisting}
      />
      {/* For adding a vehicle from a customer's panel; a duplicate plate or VIN leads to that vehicle's panel. */}
      <VehicleFormDialog
        form={vehicleForm}
        onClose={() => setVehicleForm(null)}
        onSaved={handleVehicleSaved}
        onOpenExisting={(id) => navigate(vehiclePanelPath(id))}
      />
      <ConfirmDialog action={confirming} onClose={() => setConfirming(null)} />
    </section>
  )
}

function CustomerRow({ customer, onOpen, onEdit, onDeactivate, onReactivate, onDelete }) {
  return (
    <TableRow
      onClick={() => onOpen(customer.id)}
      className={cn('cursor-pointer', !customer.active && 'text-muted-foreground')}
    >
      <TableCell className="px-4 whitespace-normal">
        <div className="flex flex-wrap items-center justify-center gap-x-2 gap-y-1">
          {/* A click anywhere in the row opens the panel; the button makes that reachable with the keyboard. */}
          <button
            type="button"
            className="cursor-pointer rounded-sm font-medium wrap-anywhere outline-none hover:underline focus-visible:ring-3 focus-visible:ring-ring/50"
          >
            {customer.lastName}
            <span className="lg:sr-only"> {customer.firstName}</span>
          </button>
          {!customer.active && <Badge variant="outline">Неактивен</Badge>}
        </div>
        <div className="text-xs text-muted-foreground sm:hidden">{formatPhone(customer.phone)}</div>
      </TableCell>
      <TableCell className="hidden wrap-anywhere whitespace-normal lg:table-cell">{customer.firstName}</TableCell>
      <TableCell className="hidden sm:table-cell">{formatPhone(customer.phone)}</TableCell>
      <TableCell className="hidden max-w-60 truncate lg:table-cell">{customer.email}</TableCell>
      <TableCell className="tabular-nums">{customer.vehicleCount}</TableCell>
      <RowMenu name={fullName(customer)}>
        <DropdownMenuItem onSelect={() => onEdit(customer)}>
          <Pencil aria-hidden="true" />
          Уреди
        </DropdownMenuItem>
        <DropdownMenuSeparator />
        {customer.active ? (
          <DropdownMenuItem variant="destructive" onSelect={() => onDeactivate(customer)}>
            <UserX aria-hidden="true" />
            Деактивирај
          </DropdownMenuItem>
        ) : (
          <DropdownMenuItem onSelect={() => onReactivate(customer)}>
            <UserCheck aria-hidden="true" />
            Реактивирај
          </DropdownMenuItem>
        )}
        {customer.vehicleCount === 0 && customer.workOrderCount === 0 && (
          <DropdownMenuItem variant="destructive" onSelect={() => onDelete(customer)}>
            <Trash2 aria-hidden="true" />
            Избриши
          </DropdownMenuItem>
        )}
      </RowMenu>
    </TableRow>
  )
}
