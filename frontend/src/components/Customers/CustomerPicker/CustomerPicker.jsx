import { useState } from 'react'
import { ChevronsUpDown } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Command, CommandGroup, CommandInput, CommandItem, CommandList } from '@/components/ui/command'
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover'
import customerRepository from '@/repository/customerRepository'
import { formatPhone, fullName } from '@/util/format'
import { usePagedList } from '@/util/usePagedList'

const BY_LAST_NAME = { field: 'lastName', direction: 'asc' }

/**
 * Picks a vehicle's owner. Only active customers are offered, searched on the server by name or phone.
 * `value` is the chosen customer, {id, firstName, lastName, phone}; the other props come from FormField.
 */
export default function CustomerPicker({ value, onChange, ...fieldProps }) {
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
            <span className="truncate">
              {fullName(value)}, {formatPhone(value.phone)}
            </span>
          ) : (
            <span className="text-muted-foreground">Изберете сопственик</span>
          )}
          <ChevronsUpDown aria-hidden="true" className="text-muted-foreground" />
        </Button>
      </PopoverTrigger>
      <PopoverContent align="start" className="w-(--radix-popover-trigger-width) gap-0 p-0">
        <CustomerMatches
          selectedId={value?.id}
          onPick={(customer) => {
            onChange(customer)
            setOpen(false)
          }}
        />
      </PopoverContent>
    </Popover>
  )
}

function CustomerMatches({ selectedId, onPick }) {
  const { records, page, loading, error, search, setSearch } = usePagedList(customerRepository.findAll, BY_LAST_NAME)

  return (
    // The server does the matching, so Command only handles the keyboard.
    <Command shouldFilter={false}>
      <CommandInput
        value={search}
        onValueChange={setSearch}
        placeholder="Име или телефон"
        className="text-base md:text-sm"
      />
      <CommandList className="max-h-60">
        {records.length > 0 ? (
          <CommandGroup>
            {records.map((customer) => (
              <CommandItem
                key={customer.id}
                value={String(customer.id)}
                data-checked={customer.id === selectedId}
                onSelect={() => onPick(customer)}
              >
                <span className="min-w-0">
                  <span className="block wrap-anywhere">
                    {customer.lastName} {customer.firstName}
                  </span>
                  <span className="block text-xs text-muted-foreground">{formatPhone(customer.phone)}</span>
                </span>
              </CommandItem>
            ))}
          </CommandGroup>
        ) : (
          <p className="px-3 py-6 text-center text-sm text-muted-foreground">
            {error || (loading ? 'Се вчитува…' : 'Нема активен клиент со тоа име или телефон.')}
          </p>
        )}
      </CommandList>
      {page && page.totalElements > records.length && (
        <p className="border-t px-3 py-2 text-xs text-muted-foreground">
          Прикажани се {records.length} од {page.totalElements}. Внесете име или телефон за да најдете друг.
        </p>
      )}
    </Command>
  )
}
