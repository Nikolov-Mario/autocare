import { useState } from 'react'
import customerRepository from '@/repository/customerRepository'
import vehicleRepository from '@/repository/vehicleRepository'
import { fullName, vehicleName } from '@/util/format'
import { useRecordPanel } from '@/util/useRecordPanel'

/**
 * The customers and vehicles that an admin's page opens in the side panel, and everything that can be done with them.
 * RecordPanels draws the panel and the dialogs.
 *
 * @param onChanged called after a customer or a vehicle has changed, so the page can load its own data again
 * @returns `panel`: see useRecordPanel; `message`: what was just done, or why it was refused, {kind, text}, shown in
 *          the panel while it's open and otherwise by the page; `customerActions` and `vehicleActions`: what a row's
 *          menu and the panel offer; `addCustomer` and `addVehicle`: open an empty form; the rest is for RecordPanels
 */
export function useRecords(onChanged) {
  const panel = useRecordPanel()
  const [message, setMessage] = useState(null)
  // Which dialog is open, and for what: {customerForm}, {vehicleForm}, {changingOwner} or {confirming}.
  const [dialog, setDialog] = useState(null)
  // Changes after every change, so the open panel knows to load its record again.
  const [version, setVersion] = useState(0)

  // A message is about the record that was on screen, so it goes when another one is opened or the panel is closed.
  // One that comes together with such a move stays for it.
  const [messageRecord, setMessageRecord] = useState(panel.record)
  if (panel.record !== messageRecord) {
    setMessageRecord(panel.record)
    setMessage(message?.moving ? { ...message, moving: false } : null)
  }

  const succeed = (text, { moving = false } = {}) => {
    setMessage({ kind: 'success', text, moving })
    setVersion((count) => count + 1)
    onChanged()
  }

  const openDialog = (next) => {
    setMessage(null)
    setDialog(next)
  }

  const closeDialog = () => setDialog(null)

  const reactivate = async (action, text) => {
    setMessage(null)
    try {
      await action()
      succeed(text)
    } catch (apiError) {
      setMessage({ kind: 'error', text: apiError.message })
    }
  }

  /** After a delete, the panel has nothing to show; the record it was opened from may still be there. */
  const handleDeleted = (text) => {
    if (panel.record) {
      panel.goBack()
    }
    succeed(text, { moving: panel.record !== null })
  }

  const customerActions = {
    onEdit: (customer) => openDialog({ customerForm: { customer } }),
    onAddVehicle: (customer) => openDialog({ vehicleForm: { owner: customer } }),
    onReactivate: (customer) =>
      reactivate(() => customerRepository.reactivate(customer.id), `Клиентот ${fullName(customer)} е повторно активен.`),
    onDeactivate: (customer) =>
      openDialog({
        confirming: {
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
        },
      }),
    onDelete: (customer) =>
      openDialog({
        confirming: {
          title: `Да се избрише ${fullName(customer)}?`,
          description: 'Клиентот нема возила и сервисни налози. Бришењето не може да се врати.',
          confirmLabel: 'Избриши',
          savingLabel: 'Се брише…',
          destructive: true,
          run: async () => {
            await customerRepository.remove(customer.id)
            handleDeleted(`Клиентот ${fullName(customer)} е избришан.`)
          },
        },
      }),
  }

  const vehicleActions = {
    onEdit: (vehicle) => openDialog({ vehicleForm: { vehicle } }),
    onChangeOwner: (vehicle) => openDialog({ changingOwner: vehicle }),
    onReactivate: (vehicle) =>
      reactivate(() => vehicleRepository.reactivate(vehicle.id), `Возилото ${vehicle.plate} е повторно активно.`),
    onDeactivate: (vehicle) =>
      openDialog({
        confirming: {
          title: `Да се деактивира ${vehicle.plate}?`,
          description:
            'Возилото нема да се прикажува во листата и за него нема да може да се закаже термин или да се отвори нов налог додека повторно не се активира. Ако е во сервисот, прво завршете го или откажете го налогот, а ако има закажан термин, прво откажете го.',
          confirmLabel: 'Деактивирај',
          savingLabel: 'Се деактивира…',
          destructive: true,
          run: async () => {
            await vehicleRepository.deactivate(vehicle.id)
            succeed(`Возилото ${vehicle.plate} е деактивирано.`)
          },
        },
      }),
    onDelete: (vehicle) =>
      openDialog({
        confirming: {
          title: `Да се избрише ${vehicle.plate}?`,
          description: `${vehicleName(vehicle)}. Нема сервисни налози. Бришењето не може да се врати.`,
          confirmLabel: 'Избриши',
          savingLabel: 'Се брише…',
          destructive: true,
          run: async () => {
            await vehicleRepository.remove(vehicle.id)
            handleDeleted(`Возилото ${vehicle.plate} е избришано.`)
          },
        },
      }),
  }

  const handleCustomerSaved = (customer, created) => {
    closeDialog()
    if (created) {
      succeed(`Клиентот ${fullName(customer)} е додаден.`, { moving: true })
      panel.open('customer', customer.id)
    } else {
      succeed(`Промените за ${fullName(customer)} се зачувани.`)
    }
  }

  const handleVehicleSaved = (vehicle, created) => {
    // A vehicle added from its owner's panel is in the list there, so the panel stays.
    const opened = created && !dialog.vehicleForm.owner
    closeDialog()
    succeed(created ? `Возилото ${vehicle.plate} е додадено.` : `Промените за ${vehicle.plate} се зачувани.`, {
      moving: opened,
    })
    if (opened) {
      panel.open('vehicle', vehicle.id)
    }
  }

  const handleOwnerChanged = (vehicle) => {
    closeDialog()
    succeed(`${vehicle.plate} сега се води на ${fullName(vehicle.owner)}.`)
  }

  // The phone, plate or VIN belonged to another record, which is opened instead, after reactivating it if needed.
  const handleOpenExistingCustomer = (id, reactivated) => {
    closeDialog()
    if (reactivated) {
      succeed(`Клиентот ${fullName(reactivated)} е повторно активен.`, { moving: true })
    }
    panel.open('customer', id)
  }

  const handleOpenExistingVehicle = (id, reactivated) => {
    closeDialog()
    if (reactivated) {
      succeed(`Возилото ${reactivated.plate} е повторно активно.`, { moving: true })
    }
    panel.open('vehicle', id)
  }

  return {
    panel,
    message,
    version,
    dialog,
    closeDialog,
    customerActions,
    vehicleActions,
    addCustomer: () => openDialog({ customerForm: {} }),
    addVehicle: () => openDialog({ vehicleForm: {} }),
    handleCustomerSaved,
    handleVehicleSaved,
    handleOwnerChanged,
    handleOpenExistingCustomer,
    handleOpenExistingVehicle,
  }
}
