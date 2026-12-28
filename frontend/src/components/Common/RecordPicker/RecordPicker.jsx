import { useState } from 'react'
import { ChevronsUpDown } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Command, CommandGroup, CommandInput, CommandItem, CommandList } from '@/components/ui/command'
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover'
import { usePagedList } from '@/util/usePagedList'

/**
 * Picks one record from a list that is searched on the server. The first page is shown; typing searches all of them.
 *
 * @param value        the chosen record, or null
 * @param find         the repository function for the list, see usePagedList
 * @param sort         the list's order, or nothing when it has only one
 * @param renderValue  what the closed field shows for the chosen record
 * @param renderItem   what a record looks like in the list
 * @param placeholder  the closed field with nothing chosen
 * @param searchLabel  the placeholder of the search box
 * @param emptyText    shown when nothing matches
 * @param moreText     what to type to find a record that isn't on the first page
 * The other props come from FormField.
 */
export default function RecordPicker({ value, onChange, renderValue, placeholder, ...props }) {
  const { find, sort, renderItem, searchLabel, emptyText, moreText, ...fieldProps } = props
  const [open, setOpen] = useState(false)

  return (
    // Modal, so the list scrolls although the dialog around it blocks scrolling outside itself.
    <Popover modal open={open} onOpenChange={setOpen}>
      <PopoverTrigger asChild>
        <Button
          type="button"
          variant="outline"
          role="combobox"
          aria-expanded={open}
          className="w-full min-w-0 justify-between bg-transparent font-normal"
          {...fieldProps}
        >
          {value ? (
            <span className="truncate">{renderValue(value)}</span>
          ) : (
            <span className="text-muted-foreground">{placeholder}</span>
          )}
          <ChevronsUpDown aria-hidden="true" className="text-muted-foreground" />
        </Button>
      </PopoverTrigger>
      <PopoverContent align="start" className="w-(--radix-popover-trigger-width) gap-0 p-0">
        <Matches
          selectedId={value?.id}
          onPick={(record) => {
            onChange(record)
            setOpen(false)
          }}
          {...{ find, sort, renderItem, searchLabel, emptyText, moreText }}
        />
      </PopoverContent>
    </Popover>
  )
}

function Matches({ selectedId, onPick, find, sort, renderItem, searchLabel, emptyText, moreText }) {
  const { records, page, loading, error, search, setSearch } = usePagedList(find, sort)

  return (
    // The server does the matching, so Command only handles the keyboard.
    <Command shouldFilter={false}>
      <CommandInput
        value={search}
        onValueChange={setSearch}
        placeholder={searchLabel}
        className="text-base md:text-sm"
      />
      <CommandList label={searchLabel} className="max-h-60">
        {records.length > 0 ? (
          <CommandGroup>
            {records.map((record) => (
              <CommandItem
                key={record.id}
                value={String(record.id)}
                data-checked={record.id === selectedId}
                onSelect={() => onPick(record)}
              >
                <span className="min-w-0">{renderItem(record)}</span>
              </CommandItem>
            ))}
          </CommandGroup>
        ) : (
          <p className="px-3 py-6 text-center text-sm text-muted-foreground">
            {error || (loading ? 'Се вчитува…' : emptyText)}
          </p>
        )}
      </CommandList>
      {page && page.totalElements > records.length && (
        <p className="border-t px-3 py-2 text-xs text-muted-foreground">
          Прикажани се {records.length} од {page.totalElements}. {moreText}
        </p>
      )}
    </Command>
  )
}
