import RecordPicker from '@/components/Common/RecordPicker/RecordPicker'
import customerRepository from '@/repository/customerRepository'
import { formatPhone, fullName } from '@/util/format'

const BY_LAST_NAME = { field: 'lastName', direction: 'asc' }

/**
 * Picks a vehicle's owner. Only active customers are offered, searched on the server by name or phone.
 * `value` is the chosen customer, {id, firstName, lastName, phone}; the other props come from FormField.
 */
export default function CustomerPicker(props) {
  return (
    <RecordPicker
      find={customerRepository.findAll}
      sort={BY_LAST_NAME}
      placeholder="Изберете сопственик"
      searchLabel="Име или телефон"
      emptyText="Нема активен клиент со тоа име или телефон."
      moreText="Внесете име или телефон за да најдете друг."
      renderValue={(customer) => `${fullName(customer)}, ${formatPhone(customer.phone)}`}
      renderItem={(customer) => (
        <>
          <span className="block wrap-anywhere">
            {customer.lastName} {customer.firstName}
          </span>
          <span className="block text-xs text-muted-foreground">{formatPhone(customer.phone)}</span>
        </>
      )}
      {...props}
    />
  )
}
