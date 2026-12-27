import { useEffect, useState } from 'react'
import { Pencil, Plus, Trash2 } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { DropdownMenuItem, DropdownMenuSeparator } from '@/components/ui/dropdown-menu'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import ConfirmDialog from '@/components/Common/ConfirmDialog/ConfirmDialog'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import RowMenu from '@/components/Common/RowMenu/RowMenu'
import MakeFormDialog from '@/components/Makes/MakeFormDialog/MakeFormDialog'
import makeRepository from '@/repository/makeRepository'

/** The car makes screen: one list sorted by name, not paginated, so the vehicle form has every make. */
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
    <section className="grid max-w-2xl gap-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-semibold tracking-tight">Марки</h1>
        <Button onClick={() => openForm(null)}>
          <Plus aria-hidden="true" />
          Нова марка
        </Button>
      </div>

      <FormMessage>{error}</FormMessage>
      <FormMessage kind="success">{notice}</FormMessage>

      <div className="overflow-hidden rounded-lg border bg-card">
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead className="px-4">Марка</TableHead>
              <TableHead>Возила</TableHead>
              <TableHead className="w-12">
                <span className="sr-only">Дејства</span>
              </TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {makes?.map((make) => (
              <TableRow key={make.id}>
                <TableCell className="px-4 font-medium wrap-anywhere whitespace-normal">{make.name}</TableCell>
                <TableCell className="tabular-nums">{make.vehicleCount}</TableCell>
                <TableCell className="w-12">
                  <RowMenu name={make.name}>
                    <DropdownMenuItem onSelect={() => openForm(make)}>
                      <Pencil aria-hidden="true" />
                      Преименувај
                    </DropdownMenuItem>
                    <DropdownMenuSeparator />
                    {/* A used make can't be deleted; the item stays, greyed out, to say why. */}
                    <DropdownMenuItem
                      variant="destructive"
                      disabled={make.vehicleCount > 0}
                      onSelect={() => askDelete(make)}
                    >
                      <Trash2 aria-hidden="true" />
                      {make.vehicleCount > 0 ? `Избриши (${usedBy(make.vehicleCount)})` : 'Избриши'}
                    </DropdownMenuItem>
                  </RowMenu>
                </TableCell>
              </TableRow>
            ))}
            {!makes?.length && (
              <TableRow className="hover:bg-transparent">
                <TableCell colSpan={3} className="py-10 text-muted-foreground">
                  {makes || error ? 'Нема записи' : 'Се вчитува…'}
                </TableCell>
              </TableRow>
            )}
          </TableBody>
        </Table>
      </div>

      <MakeFormDialog form={form} onClose={() => setForm(null)} onSaved={handleSaved} />
      <ConfirmDialog action={confirming} onClose={() => setConfirming(null)} />
    </section>
  )
}

/** Why a make can't be deleted: "ја користи 1 возило", "ја користат 12 возила". */
function usedBy(vehicleCount) {
  return vehicleCount === 1 ? 'ја користи 1 возило' : `ја користат ${vehicleCount} возила`
}
