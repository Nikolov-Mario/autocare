import { useEffect, useState } from 'react'
import { Pencil, Plus, Trash2 } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { DropdownMenuItem, DropdownMenuSeparator } from '@/components/ui/dropdown-menu'
import ConfirmDialog from '@/components/Common/ConfirmDialog/ConfirmDialog'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import GroupedList from '@/components/Common/GroupedList/GroupedList'
import ListRow from '@/components/Common/ListRow/ListRow'
import RowMenu from '@/components/Common/RowMenu/RowMenu'
import MakeFormDialog from '@/components/Makes/MakeFormDialog/MakeFormDialog'
import makeRepository from '@/repository/makeRepository'
import { formatVehicleCount } from '@/util/format'
import { makeHeading } from '@/util/groups'

/** The car makes screen: every make by its first letter, not paginated, so the vehicle form has all of them too. */
export default function MakeList() {
  const [makes, setMakes] = useState(null)
  const [version, setVersion] = useState(0)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [form, setForm] = useState(null)
  const [confirming, setConfirming] = useState(null)

  const reload = () => setVersion((count) => count + 1)

  useEffect(() => {
    let current = true
    makeRepository
      .findAll()
      .then((response) => {
        if (!current) return
        setMakes(response.data)
        setError('')
      })
      .catch((apiError) => current && setError(apiError.message))
    return () => {
      current = false
    }
  }, [version])

  const openForm = (make) => {
    setNotice('')
    setForm({ make })
  }

  const handleSaved = (saved, previous) => {
    setForm(null)
    setNotice(
      previous ? `Марката „${previous.name}“ сега се вика „${saved.name}“.` : `Марката „${saved.name}“ е додадена.`,
    )
    reload()
  }

  const askDelete = (make) => {
    setNotice('')
    setConfirming({
      title: `Да се избрише марката „${make.name}“?`,
      description: 'Ниту едно возило не ја користи. Бришењето не може да се врати.',
      confirmLabel: 'Избриши',
      savingLabel: 'Се брише…',
      destructive: true,
      run: async () => {
        await makeRepository.remove(make.id)
        setNotice(`Марката „${make.name}“ е избришана.`)
        reload()
      },
    })
  }

  return (
    <section className="mx-auto grid max-w-page gap-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-semibold tracking-tight">Марки</h1>
        <Button onClick={() => openForm(null)}>
          <Plus aria-hidden="true" />
          Нова марка
        </Button>
      </div>

      <FormMessage>{error}</FormMessage>
      <FormMessage kind="success">{notice}</FormMessage>

      <GroupedList records={makes ?? []} headingOf={makeHeading} loading={!makes && !error}>
        {(make) => (
          <MakeRow
            key={make.id}
            make={make}
            menu={<MakeMenu make={make} onRename={openForm} onDelete={askDelete} />}
          />
        )}
      </GroupedList>

      <MakeFormDialog form={form} onClose={() => setForm(null)} onSaved={handleSaved} />
      <ConfirmDialog action={confirming} onClose={() => setConfirming(null)} />
    </section>
  )
}

/** From lg the number of vehicles is next to the name: at the end of a wide row it would be too far from it. */
function MakeRow({ make, menu }) {
  return (
    <ListRow menu={menu} className="grid-cols-[minmax(0,1fr)_6.25rem] lg:grid-cols-[minmax(0,22rem)_minmax(0,1fr)]">
      <div className="font-medium wrap-anywhere">{make.name}</div>
      <div className="text-muted-foreground">{formatVehicleCount(make.vehicleCount)}</div>
    </ListRow>
  )
}

function MakeMenu({ make, onRename, onDelete }) {
  return (
    <RowMenu name={make.name}>
      <DropdownMenuItem onSelect={() => onRename(make)}>
        <Pencil aria-hidden="true" />
        Преименувај
      </DropdownMenuItem>
      <DropdownMenuSeparator />
      {/* A used make can't be deleted; the item stays, greyed out, to say why. */}
      <DropdownMenuItem variant="destructive" disabled={make.vehicleCount > 0} onSelect={() => onDelete(make)}>
        <Trash2 aria-hidden="true" />
        {make.vehicleCount > 0 ? `Избриши (${usedBy(make.vehicleCount)})` : 'Избриши'}
      </DropdownMenuItem>
    </RowMenu>
  )
}

/** Why a make can't be deleted: "ја користи 1 возило", "ја користат 12 возила". */
function usedBy(vehicleCount) {
  return vehicleCount === 1 ? 'ја користи 1 возило' : `ја користат ${vehicleCount} возила`
}
