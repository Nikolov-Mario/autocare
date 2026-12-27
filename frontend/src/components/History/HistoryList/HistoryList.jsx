import { useCallback, useId } from 'react'
import { Link } from 'react-router'
import { Label } from '@/components/ui/label'
import { Select, SelectContent, SelectItem, SelectSeparator, SelectTrigger, SelectValue } from '@/components/ui/select'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import DatePicker from '@/components/Common/DatePicker/DatePicker'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import LinkRow from '@/components/Common/LinkRow/LinkRow'
import ListPagination from '@/components/Common/ListPagination/ListPagination'
import SearchInput from '@/components/Common/SearchInput/SearchInput'
import SortableHead from '@/components/Common/SortableHead/SortableHead'
import SortSelect from '@/components/Common/SortSelect/SortSelect'
import { SORT_OPTIONS, useHistoryQuery } from '@/components/History/HistoryList/useHistoryQuery'
import { PAGES } from '@/components/Layout/menu'
import MechanicName from '@/components/WorkOrders/MechanicName/MechanicName'
import historyRepository from '@/repository/historyRepository'
import makeRepository from '@/repository/makeRepository'
import userRepository from '@/repository/userRepository'
import { shopToday } from '@/util/dates'
import { formatDate, fullName } from '@/util/format'
import { useLoaded } from '@/util/useLoaded'
import { useLoadedPage } from '@/util/useLoadedPage'
import { useSearchText } from '@/util/useSearchText'

// The job's page then has a link back to this list.
const FROM_HISTORY = { from: PAGES.serviceHistory.path }

/** The admin's list of every completed work order, with filters. A row opens the job's page. */
export default function HistoryList() {
  const { query, change, setPage } = useHistoryQuery()
  const list = useLoadedPage(historyRepository.findAll, query, setPage)
  const [search, setSearch] = useSearchText(
    query.search,
    useCallback((text) => change({ search: text }), [change]),
  )
  const staff = useLoaded(userRepository.findStaff)
  const makes = useLoaded(makeRepository.findAll)

  // By date, the newest are first to begin with; everything else starts from А.
  const setSort = (next) =>
    change({
      sort: next.field === 'completedAt' && query.sort.field !== 'completedAt' ? { ...next, direction: 'desc' } : next,
    })
  const sortProps = { sort: query.sort, onSortChange: setSort }

  return (
    <section className="grid max-w-6xl grid-cols-[minmax(0,1fr)] gap-6">
      <h1 className="text-2xl font-semibold tracking-tight">Сервисна историја</h1>

      <div className="flex flex-wrap items-center gap-x-4 gap-y-3">
        <SearchInput
          label="Пребарај по табличка, причина, извршена работа или дел"
          placeholder="Табличка, причина, работа или дел"
          value={search}
          onChange={setSearch}
        />
        <FilterSelect
          label="Механичар"
          allLabel="Сите механичари"
          value={query.mechanicId}
          onChange={(mechanicId) => change({ mechanicId })}
          options={staff.data?.map(({ id, name, active }) => ({ id, name: active ? name : `${name} (деактивиран)` }))}
        />
        <FilterSelect
          label="Марка"
          allLabel="Сите марки"
          value={query.makeId}
          onChange={(makeId) => change({ makeId })}
          options={makes.data}
        />
        <div className="flex w-full max-w-sm gap-3 sm:w-auto sm:max-w-none">
          <DateFilter
            label="Од"
            value={query.from}
            onChange={(from) => change({ from })}
            max={query.to || shopToday()}
          />
          <DateFilter
            label="До"
            value={query.to}
            onChange={(to) => change({ to })}
            min={query.from}
            max={shopToday()}
          />
        </div>
        <SortSelect options={SORT_OPTIONS} label="Подреди по" className="lg:hidden" {...sortProps} />
      </div>

      <FormMessage>{list.error || staff.error || makes.error}</FormMessage>

      <div className="overflow-hidden rounded-lg border bg-card">
        <Table>
          <TableHeader>
            <TableRow>
              <SortableHead field="completedAt" label="Датум" compactLabel="Налог" className="px-4" {...sortProps} />
              <SortableHead field="plate" label="Табличка" className="hidden lg:table-cell" {...sortProps} />
              <SortableHead field="make" label="Возило" className="hidden lg:table-cell" {...sortProps} />
              <SortableHead field="customer" label="Клиент" className="hidden lg:table-cell" {...sortProps} />
              <SortableHead field="mechanic" label="Механичар" className="hidden sm:table-cell" {...sortProps} />
              <TableHead className="px-4 whitespace-normal">Причина и извршена работа</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody aria-busy={list.loading}>
            {list.records.map((job) => (
              <JobRow key={job.id} job={job} />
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

      <ListPagination page={list.page} disabled={list.loading} onPageChange={setPage} />
    </section>
  )
}

function JobRow({ job }) {
  const to = `/work-orders/${job.id}`
  const car = `${job.make} ${job.model}`

  return (
    <LinkRow to={to} state={FROM_HISTORY}>
      <TableCell className="px-4 whitespace-normal">
        <Link
          to={to}
          state={FROM_HISTORY}
          className="rounded-sm font-medium whitespace-nowrap tabular-nums outline-none hover:underline focus-visible:ring-3 focus-visible:ring-ring/50"
        >
          {formatDate(job.completedAt)}
        </Link>
        <div className="mt-0.5 grid gap-0.5 text-xs wrap-anywhere lg:hidden">
          <span className="font-medium whitespace-nowrap">{job.plate}</span>
          <span>{car}</span>
          <span className="text-muted-foreground">{fullName(job.customer)}</span>
          <span className="flex justify-center sm:hidden">
            <MechanicName mechanic={job.mechanic} />
          </span>
        </div>
      </TableCell>
      <TableCell className="hidden font-medium lg:table-cell">{job.plate}</TableCell>
      {/* Names go on another line as whole words, also where the columns are narrow. */}
      <TableCell className="hidden wrap-break-word whitespace-normal lg:table-cell">{car}</TableCell>
      <TableCell className="hidden wrap-break-word whitespace-normal lg:table-cell">{fullName(job.customer)}</TableCell>
      <TableCell className="hidden wrap-break-word whitespace-normal sm:table-cell">{job.mechanic.name}</TableCell>
      <TableCell className="px-4 whitespace-normal">
        <span className="line-clamp-2 text-xs wrap-anywhere text-muted-foreground">{job.reason}</span>
        <span className="line-clamp-3 wrap-anywhere">{job.workDone}</span>
      </TableCell>
    </LinkRow>
  )
}

// Select can't have an item with an empty value, so "all of them" has its own.
const ALL = 'all'

/** Narrows the list to one record, or to none in particular. `options` are {id, name}, or nothing until they've loaded. */
function FilterSelect({ label, allLabel, value, onChange, options }) {
  // An old link can name a record that's gone.
  const unknown = value && options && !options.some((option) => String(option.id) === value)

  return (
    <Select value={value || ALL} onValueChange={(chosen) => onChange(chosen === ALL ? '' : chosen)}>
      <SelectTrigger aria-label={label} className="w-full max-w-sm sm:w-64">
        <SelectValue />
      </SelectTrigger>
      <SelectContent position="popper" className="max-h-72">
        <SelectItem value={ALL}>{allLabel}</SelectItem>
        <SelectSeparator />
        {options?.map((option) => (
          <SelectItem key={option.id} value={String(option.id)}>
            {option.name}
          </SelectItem>
        ))}
        {unknown && <SelectItem value={value}>Не постои</SelectItem>}
      </SelectContent>
    </Select>
  )
}

function DateFilter({ label, ...pickerProps }) {
  const id = useId()
  return (
    <div className="flex min-w-0 flex-1 items-center gap-2 sm:flex-none">
      <Label htmlFor={id} className="font-normal">
        {label}
      </Label>
      <DatePicker id={id} clearable placeholder="Датум" className="min-w-0 shrink sm:w-36" {...pickerProps} />
    </div>
  )
}
