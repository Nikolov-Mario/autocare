import { useAuth } from '@/auth/AuthContext'
import { ROLES } from '@/auth/roles'
import PlateLookup from '@/components/Vehicles/PlateLookup/PlateLookup'
import VehicleList from '@/components/Vehicles/VehicleList/VehicleList'

/** Возила: the admin gets the full list with owners, a mechanic only the search by plate. */
export default function VehiclesPage() {
  const { user } = useAuth()
  return user.role === ROLES.ADMIN ? <VehicleList /> : <PlateLookup />
}
