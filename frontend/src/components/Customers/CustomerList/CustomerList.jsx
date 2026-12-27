import { Pencil, Plus, Trash2, UserCheck, UserX } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { DropdownMenuItem, DropdownMenuSeparator } from '@/components/ui/dropdown-menu'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import GroupedList from '@/components/Common/GroupedList/GroupedList'
import InactiveSwitch from '@/components/Common/InactiveSwitch/InactiveSwitch'
import ListPagination from '@/components/Common/ListPagination/ListPagination'
import ListRow from '@/components/Common/ListRow/ListRow'
import RowLink from '@/components/Common/RowLink/RowLink'
import RowMenu from '@/components/Common/RowMenu/RowMenu'
import SearchInput from '@/components/Common/SearchInput/SearchInput'
import SortSelect from '@/components/Common/SortSelect/SortSelect'
import RecordPanels from '@/components/Records/RecordPanels/RecordPanels'
import { useRecords } from '@/components/Records/RecordPanels/useRecords'
import customerRepository from '@/repository/customerRepository'
import { formatPhone, fullName } from '@/util/format'
import { CUSTOMER_HEADINGS } from '@/util/groups'
import { usePagedList } from '@/util/usePagedList'
import { cn } from '@/lib/utils'

const SORT_OPTIONS = [
  { field: 'lastName', label: 'Презиме' },
  { field: 'firstName', label: 'Име' },
  { field: 'phone', label: 'Телефон' },
  { field: 'email', label: 'Е-пошта' },
]
const DEFAULT_SORT = { field: 'lastName', direction: 'asc' }

/** The customers screen: the list, in groups, and a customer's detail in a side panel over it. */
export default function CustomerList() {
  const list = usePagedList(customerRepository.findAll, DEFAULT_SORT)
  const records = useRecords(list.reload)
  const { panel, message } = records

  return (
    <section className="grid max-w-6xl gap-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-semibold tracking-tight">Клиенти</h1>
        <Button onClick={records.addCustomer}>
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
        <SortSelect options={SORT_OPTIONS} sort={list.sort} onSortChange={list.setSort} />
        <InactiveSwitch checked={list.includeInactive} onCheckedChange={list.setIncludeInactive} />
      </div>

      <FormMessage>{list.error}</FormMessage>
      {!panel.record && <FormMessage kind={message?.kind}>{message?.text}</FormMessage>}

      <GroupedList
        records={list.records}
        headingOf={CUSTOMER_HEADINGS[list.recordsSort?.field]}
        loading={list.loading}
      >
        {(customer) => (
          <CustomerRow
            key={customer.id}
            customer={customer}
            link={panel.linkTo('customer', customer.id)}
            menu={<CustomerMenu customer={customer} {...records.customerActions} />}
          />
        )}
      </GroupedList>

      <ListPagination page={list.page} disabled={list.loading} onPageChange={list.setPage} />

      <RecordPanels records={records} />
    </section>
  )
}

function CustomerRow({ customer, link, menu }) {
  return (
    <ListRow
      menu={menu}
      className={cn(
        'sm:grid-cols-[minmax(0,1fr)_8.75rem] xl:grid-cols-[minmax(0,1fr)_8.75rem_minmax(0,1.2fr)_6.25rem]',
        !customer.active && 'text-muted-foreground',
      )}
    >
      <div className="flex flex-wrap items-center gap-x-2 gap-y-1">
        <RowLink {...link} className="wrap-anywhere">
          {customer.lastName} {customer.firstName}
        </RowLink>
        {!customer.active && <Badge variant="outline">Неактивен</Badge>}
      </div>
      <div className="tabular-nums">{formatPhone(customer.phone)}</div>
      <div className="wrap-anywhere text-muted-foreground max-sm:empty:hidden">{customer.email}</div>
      <div className="text-muted-foreground">{vehicleCountText(customer.vehicleCount)}</div>
    </ListRow>
  )
}

function vehicleCountText(count) {
  if (count === 0) return 'Нема возила'
  return count === 1 ? '1 возило' : `${count} возила`
}

function CustomerMenu({ customer, onEdit, onDeactivate, onReactivate, onDelete }) {
  return (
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
  )
}
