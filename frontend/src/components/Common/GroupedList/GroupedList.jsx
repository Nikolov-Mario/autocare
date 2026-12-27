import ListGroup from '@/components/Common/ListGroup/ListGroup'
import { groupRecords } from '@/util/groups'

/**
 * A list as rows under headings.
 *
 * @param headingOf a record's heading, from util/groups
 * @param inline    puts a group's records next to each other, for ones as short as a name
 * @param emptyText shown instead of the groups when there's nothing to show and nothing is loading
 * @param children  draws one record's row
 */
export default function GroupedList({ records, headingOf, loading, inline, emptyText = 'Нема записи', children }) {
  return (
    <div aria-busy={loading} className="grid gap-5">
      {groupRecords(records, headingOf).map((group) => (
        <ListGroup key={group.id} title={group.title} detail={group.detail} inline={inline}>
          {group.records.map(children)}
        </ListGroup>
      ))}
      {records.length === 0 && (
        <p className="rounded-lg border bg-card px-4 py-10 text-center text-sm text-muted-foreground">
          {loading ? 'Се вчитува…' : emptyText}
        </p>
      )}
    </div>
  )
}
