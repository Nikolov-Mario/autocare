import { useCallback, useId } from 'react'
import { Label } from '@/components/ui/label'
import { Select, SelectContent, SelectItem, SelectSeparator, SelectTrigger, SelectValue } from '@/components/ui/select'
import DatePicker from '@/components/Common/DatePicker/DatePicker'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import GroupedList from '@/components/Common/GroupedList/GroupedList'
import ListPagination from '@/components/Common/ListPagination/ListPagination'
import ListRow from '@/components/Common/ListRow/ListRow'
import RowLink from '@/components/Common/RowLink/RowLink'
import SearchInput from '@/components/Common/SearchInput/SearchInput'
import SortSelect from '@/components/Common/SortSelect/SortSelect'
import { SORT_OPTIONS, useHistoryQuery } from '@/components/History/HistoryList/useHistoryQuery'
import { PAGES } from '@/components/Layout/menu'
import MechanicName from '@/components/WorkOrders/MechanicName/MechanicName'
import Plate from '@/components/WorkOrders/Plate/Plate'
import historyRepository from '@/repository/historyRepository'
import makeRepository from '@/repository/makeRepository'
import userRepository from '@/repository/userRepository'
import { shopDay, shopToday, weekdayName } from '@/util/dates'
import { formatDate, fullName } from '@/util/format'
import { HISTORY_HEADINGS } from '@/util/groups'
import { useLoaded } from '@/util/useLoaded'
import { useLoadedPage } from '@/util/useLoadedPage'
import { useSearchText } from '@/util/useSearchText'

// The job's page then has a link back to this list.
const FROM_HISTORY = { from: PAGES.serviceHistory.path }

/** The admin's list of every completed work order, in groups, with filters. A row opens the job's page. */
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
  const field = list.recordsSort?.field

  return (
    <section className="mx-auto grid max-w-page grid-cols-[minmax(0,1fr)] gap-6">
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
        <SortSelect options={SORT_OPTIONS} sort={query.sort} onSortChange={setSort} />
      </div>

      <FormMessage>{list.error || staff.error || makes.error}</FormMessage>

      <GroupedList records={list.records} headingOf={HISTORY_HEADINGS[field]} loading={list.loading}>
        {(job) => <JobRow key={job.id} job={job} underMonth={field === 'completedAt'} />}
      </GroupedList>

      <ListPagination page={list.page} disabled={list.loading} onPageChange={setPage} />
    </section>
  )
}

/** `underMonth`: the heading already has the month and the year, so the day is enough. */
function JobRow({ job, underMonth }) {
  return (
    <ListRow
      className={
        underMonth
          ? 'grid-cols-[2.25rem_minmax(0,1fr)] xl:grid-cols-[2.25rem_minmax(9.5rem,min-content)_minmax(0,1fr)_10rem]'
          : 'grid-cols-[5.25rem_minmax(0,1fr)] xl:grid-cols-[5.25rem_minmax(9.5rem,min-content)_minmax(0,1fr)_10rem]'
      }
    >
      <RowLink
        to={`/work-orders/${job.id}`}
        state={FROM_HISTORY}
        className="row-span-3 self-start tabular-nums xl:row-span-1 xl:self-center"
      >
        {underMonth ? <DayOfMonth moment={job.completedAt} /> : formatDate(job.completedAt)}
      </RowLink>
      <div className="flex flex-wrap items-center gap-x-2 gap-y-1 xl:grid xl:justify-items-start">
        <Plate>{job.plate}</Plate>
        <span className="text-xs wrap-anywhere text-muted-foreground">
          {job.make} {job.model}
        </span>
      </div>
      <div className="col-start-2 xl:col-start-auto">
        <span className="line-clamp-2 text-xs wrap-anywhere text-muted-foreground">{job.reason}</span>
        <span className="line-clamp-3 wrap-anywhere">{job.workDone}</span>
      </div>
      <div className="col-start-2 flex flex-wrap gap-x-4 gap-y-1 text-xs xl:col-start-auto xl:grid">
        <span className="wrap-anywhere">{fullName(job.customer)}</span>
        <MechanicName mechanic={job.mechanic} />
      </div>
    </ListRow>
  )
}

/** The day's number over its name, "28" and "пон". Screen readers get the whole date. */
function DayOfMonth({ moment }) {
  const day = shopDay(moment)
  return (
    <>
      <span className="sr-only">{formatDate(day)}</span>
      <span aria-hidden="true" className="grid justify-items-center leading-tight">
        <span className="text-xl font-semibold">{Number(day.slice(8))}</span>
        <span className="text-xs font-normal text-muted-foreground">{weekdayName(day).slice(0, 3)}</span>
      </span>
    </>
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
