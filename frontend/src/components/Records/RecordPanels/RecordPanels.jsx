import ConfirmDialog from '@/components/Common/ConfirmDialog/ConfirmDialog'
import RecordPanel from '@/components/Common/RecordPanel/RecordPanel'
import CustomerDetail from '@/components/Customers/CustomerDetail/CustomerDetail'
import CustomerFormDialog from '@/components/Customers/CustomerFormDialog/CustomerFormDialog'
import ChangeOwnerDialog from '@/components/Vehicles/ChangeOwnerDialog/ChangeOwnerDialog'
import VehicleDetail from '@/components/Vehicles/VehicleDetail/VehicleDetail'
import VehicleFormDialog from '@/components/Vehicles/VehicleFormDialog/VehicleFormDialog'

/**
 * The admin's side panel, which changes from a car to its owner and to their other cars over the same page, and the
 * dialogs of what can be done with them. `records` is what useRecords returns.
 */
export default function RecordPanels({ records }) {
  const { panel, message, version, dialog, closeDialog } = records
  const detailProps = { version, message, linkTo: panel.linkTo }

  return (
    <>
      <RecordPanel record={panel.record} onClose={panel.close}>
        {({ type, id }) =>
          type === 'vehicle' ? (
            <VehicleDetail key={`vehicle-${id}`} id={id} {...detailProps} {...records.vehicleActions} />
          ) : (
            <CustomerDetail key={`customer-${id}`} id={id} {...detailProps} {...records.customerActions} />
          )
        }
      </RecordPanel>

      <CustomerFormDialog
        form={dialog?.customerForm}
        onClose={closeDialog}
        onSaved={records.handleCustomerSaved}
        onOpenExisting={records.handleOpenExistingCustomer}
      />
      <VehicleFormDialog
        form={dialog?.vehicleForm}
        onClose={closeDialog}
        onSaved={records.handleVehicleSaved}
        onOpenExisting={records.handleOpenExistingVehicle}
      />
      <ChangeOwnerDialog
        vehicle={dialog?.changingOwner}
        onClose={closeDialog}
        onSaved={records.handleOwnerChanged}
      />
      <ConfirmDialog action={dialog?.confirming} onClose={closeDialog} />
    </>
  )
}
