import { useCallback } from 'react'
import { Link, matchPath, useLocation } from 'react-router'
import DetailList from '@/components/Common/DetailList/DetailList'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import ListPagination from '@/components/Common/ListPagination/ListPagination'
import PartList from '@/components/WorkOrders/PartList/PartList'
import { formatDate, formatMileage, fullName } from '@/util/format'
import { usePagedList } from '@/util/usePagedList'

/**
 * A car's completed visits in its side panel, the last one first.
 *
 * @param find     the repository function for the role: the admin's answer has the customers, the mechanics' doesn't
 * @param forAdmin adds the customer each visit was done for, and a link to its page, which a mechanic can open only
 *                 for their own jobs
 */
export default function VehicleHistory({ vehicleId, find, forAdmin }) {
  const { records, page, loading, error, setPage } = usePagedList(
    useCallback((query) => find(vehicleId, query), [find, vehicleId]),
  )

  return (
    <section aria-labelledby="vehicle-history-heading" className="grid gap-3">
      <h3 id="vehicle-history-heading" className="text-base font-medium">
        Сервисна историја
        {page?.totalElements > 0 && (
          <span className="font-normal text-muted-foreground tabular-nums"> ({page.totalElements})</span>
        )}
      </h3>
      <FormMessage>{error}</FormMessage>

      {records.length > 0 ? (
        <ol aria-busy={loading} className="grid gap-3">
          {records.map((visit) => (
            <Visit key={visit.id} visit={visit} forAdmin={forAdmin} />
          ))}
        </ol>
      ) : (
        !error && <p className="text-muted-foreground">{loading ? 'Се вчитува…' : 'Нема записи'}</p>
      )}

      {page?.totalPages > 1 && <ListPagination page={page} disabled={loading} onPageChange={setPage} />}
    </section>
  )
}

function Visit({ visit, forAdmin }) {
  const { pathname, state } = useLocation()
  const date = formatDate(visit.completedAt)

  // The panel can be open over a job's page, and that job can be one of the visits.
  const openJobId = matchPath('/work-orders/:id', pathname)?.params.id
  const isOpenJob = openJobId === String(visit.id)
  // The next job's page has a link back to the page under this panel, with the panel open again.
  const openedFrom = openJobId ? { from: state?.from, fromJob: true } : { from: pathname }

  return (
    <li className="grid gap-3 rounded-lg border bg-card p-3">
      <div className="flex flex-wrap items-baseline justify-between gap-x-3 font-medium tabular-nums">
        {forAdmin && !isOpenJob ? (
          <Link
            to={`/work-orders/${visit.id}`}
            state={openedFrom}
            className="rounded-sm text-primary outline-none hover:underline focus-visible:ring-3 focus-visible:ring-ring/50"
          >
            <span className="sr-only">Налог од </span>
            {date}
          </Link>
        ) : (
          <span>
            {date}
            {isOpenJob && <span className="font-normal text-muted-foreground"> · овој налог</span>}
          </span>
        )}
        {visit.mileageAtIntake !== null && <span>{formatMileage(visit.mileageAtIntake)}</span>}
      </div>
      <DetailList
        className="gap-y-2 sm:grid-cols-[7.5rem_minmax(0,1fr)]"
        items={[
          { label: 'Причина', value: visit.reason },
          { label: 'Извршена работа', value: visit.workDone },
          { label: 'Делови', value: visit.parts.length > 0 && <PartList parts={visit.parts} /> },
          { label: 'Забелешки', value: visit.internalNotes },
          { label: 'Механичар', value: visit.mechanic.name },
          ...(forAdmin ? [{ label: 'Клиент', value: fullName(visit.customer) }] : []),
        ]}
      />
    </li>
  )
}
