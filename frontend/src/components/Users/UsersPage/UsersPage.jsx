import { useEffect, useState } from 'react'
import { EllipsisVertical, KeyRound, Pencil, Plus, Search, ShieldCheck, UserCheck, UserX } from 'lucide-react'
import { useAuth } from '@/auth/AuthContext'
import { ROLES } from '@/auth/roles'
import { ROLE_LABELS } from '@/constants/labels'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { Input } from '@/components/ui/input'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import ListPagination from '@/components/Common/ListPagination/ListPagination'
import DeactivateUserDialog from '@/components/Users/DeactivateUserDialog/DeactivateUserDialog'
import PasswordResetDialog from '@/components/Users/PasswordResetDialog/PasswordResetDialog'
import UserFormDialog from '@/components/Users/UserFormDialog/UserFormDialog'
import userRepository from '@/repository/userRepository'
import { cn } from '@/lib/utils'

const SEARCH_DELAY_MS = 300

/** The users screen: the admin creates mechanics, edits names, sets new passwords and deactivates accounts. */
export default function UsersPage() {
  const { refresh } = useAuth()
  const [search, setSearch] = useState('')
  const [query, setQuery] = useState({ search: '', page: 0 })
  const [reloads, setReloads] = useState(0)
  const [result, setResult] = useState(null)
  const [answered, setAnswered] = useState(null)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  // Which dialog is open, and for whom.
  const [formOpen, setFormOpen] = useState(false)
  const [editing, setEditing] = useState(null)
  const [resetting, setResetting] = useState(null)
  const [deactivating, setDeactivating] = useState(null)

  // Waits until typing stops before searching, and starts again from the first page.
  useEffect(() => {
    const timer = setTimeout(() => {
      setQuery((current) => (current.search === search.trim() ? current : { search: search.trim(), page: 0 }))
    }, SEARCH_DELAY_MS)
    return () => clearTimeout(timer)
  }, [search])

  // The list is loading until the request for the current search, page and reload has answered.
  const request = JSON.stringify([query, reloads])
  const loading = answered !== request
  const load = () => setReloads((count) => count + 1)

  useEffect(() => {
    let current = true
    userRepository
      .findAll(query)
      .then((response) => {
        if (!current) return
        setResult(response.data)
        setError('')
      })
      .catch((apiError) => current && setError(apiError.message))
      .finally(() => current && setAnswered(request))
    return () => {
      current = false
    }
  }, [query, request])

  const openCreate = () => {
    setEditing(null)
    setNotice('')
    setFormOpen(true)
  }

  const openEdit = (user) => {
    setEditing(user)
    setNotice('')
    setFormOpen(true)
  }

  const handleSaved = (user, created) => {
    setFormOpen(false)
    setNotice(created ? `Механичарот ${user.name} е создаден.` : `Промените за ${user.name} се зачувани.`)
    load()
    // The admin may have changed their own name, which the header shows.
    refresh()
  }

  const handlePasswordSet = (user) => {
    setResetting(null)
    setNotice(`Новата лозинка за ${user.name} е поставена.`)
  }

  const handleDeactivated = (user) => {
    setDeactivating(null)
    setNotice(`Сметката на ${user.name} е деактивирана.`)
    load()
  }

  const handleReactivate = async (user) => {
    setNotice('')
    setError('')
    try {
      const response = await userRepository.reactivate(user.id)
      setNotice(`Сметката на ${response.data.name} е повторно активна.`)
      load()
    } catch (apiError) {
      setError(apiError.message)
    }
  }

  const users = result?.content ?? []

  return (
    <section className="grid max-w-5xl gap-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-semibold tracking-tight">Корисници</h1>
        <Button onClick={openCreate}>
          <Plus aria-hidden="true" />
          Нов механичар
        </Button>
      </div>

      <div className="relative max-w-sm">
        <Search
          aria-hidden="true"
          className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground"
        />
        <Input
          type="search"
          aria-label="Пребарај по име или корисничко име"
          placeholder="Име или корисничко име"
          value={search}
          onChange={(event) => setSearch(event.target.value)}
          className="pl-9"
        />
      </div>

      <FormMessage>{error}</FormMessage>
      <FormMessage kind="success">{notice}</FormMessage>

      <div className="overflow-hidden rounded-lg border bg-card">
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead className="pl-4">Име</TableHead>
              <TableHead className="hidden sm:table-cell">Корисничко име</TableHead>
              {/* From md up the menu takes the left side, so the role column waits for lg. */}
              <TableHead className="hidden lg:table-cell">Улога</TableHead>
              <TableHead>Статус</TableHead>
              <TableHead className="w-12 pr-4">
                <span className="sr-only">Дејства</span>
              </TableHead>
            </TableRow>
          </TableHeader>
          <TableBody aria-busy={loading}>
            {users.map((user) => (
              <UserRow
                key={user.id}
                user={user}
                onEdit={openEdit}
                onResetPassword={(target) => {
                  setNotice('')
                  setResetting(target)
                }}
                onDeactivate={(target) => {
                  setNotice('')
                  setDeactivating(target)
                }}
                onReactivate={handleReactivate}
              />
            ))}
            {users.length === 0 && (
              <TableRow className="hover:bg-transparent">
                <TableCell colSpan={5} className="py-10 text-center text-muted-foreground">
                  {loading ? 'Се вчитува…' : 'Нема записи'}
                </TableCell>
              </TableRow>
            )}
          </TableBody>
        </Table>
      </div>

      <ListPagination
        page={result?.page}
        disabled={loading}
        onPageChange={(page) => setQuery((current) => ({ ...current, page }))}
      />

      <UserFormDialog open={formOpen} user={editing} onOpenChange={setFormOpen} onSaved={handleSaved} />
      <PasswordResetDialog
        user={resetting}
        onOpenChange={(open) => !open && setResetting(null)}
        onSaved={handlePasswordSet}
      />
      <DeactivateUserDialog
        user={deactivating}
        onOpenChange={(open) => !open && setDeactivating(null)}
        onDone={handleDeactivated}
      />
    </section>
  )
}

function UserRow({ user, onEdit, onResetPassword, onDeactivate, onReactivate }) {
  const isAdmin = user.role === ROLES.ADMIN

  return (
    <TableRow className={cn(!user.active && 'text-muted-foreground')}>
      <TableCell className="pl-4 whitespace-normal">
        <div className="flex items-center gap-1.5 font-medium">
          {user.name}
          {isAdmin && (
            <span className="lg:hidden">
              <ShieldCheck aria-hidden="true" className="size-4 text-primary" />
              <span className="sr-only">{ROLE_LABELS[user.role]}</span>
            </span>
          )}
        </div>
        <div className="text-xs text-muted-foreground sm:hidden">{user.username}</div>
      </TableCell>
      <TableCell className="hidden sm:table-cell">{user.username}</TableCell>
      <TableCell className="hidden lg:table-cell">
        <span className="inline-flex items-center gap-1.5">
          {isAdmin && <ShieldCheck aria-hidden="true" className="size-4 text-primary" />}
          {ROLE_LABELS[user.role]}
        </span>
      </TableCell>
      <TableCell>
        {user.active ? <Badge variant="secondary">Активен</Badge> : <Badge variant="outline">Неактивен</Badge>}
      </TableCell>
      <TableCell className="pr-4 text-right">
        <DropdownMenu>
          <DropdownMenuTrigger asChild>
            <Button variant="ghost" size="icon-sm">
              <EllipsisVertical aria-hidden="true" />
              <span className="sr-only">Дејства за {user.name}</span>
            </Button>
          </DropdownMenuTrigger>
          <DropdownMenuContent align="end" className="min-w-48">
            <DropdownMenuItem onSelect={() => onEdit(user)}>
              <Pencil aria-hidden="true" />
              Уреди
            </DropdownMenuItem>
            {!isAdmin && (
              <>
                <DropdownMenuItem onSelect={() => onResetPassword(user)}>
                  <KeyRound aria-hidden="true" />
                  Нова лозинка
                </DropdownMenuItem>
                <DropdownMenuSeparator />
                {user.active ? (
                  <DropdownMenuItem variant="destructive" onSelect={() => onDeactivate(user)}>
                    <UserX aria-hidden="true" />
                    Деактивирај
                  </DropdownMenuItem>
                ) : (
                  <DropdownMenuItem onSelect={() => onReactivate(user)}>
                    <UserCheck aria-hidden="true" />
                    Реактивирај
                  </DropdownMenuItem>
                )}
              </>
            )}
          </DropdownMenuContent>
        </DropdownMenu>
      </TableCell>
    </TableRow>
  )
}
