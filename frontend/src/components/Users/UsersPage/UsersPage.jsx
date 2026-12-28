import { useEffect, useState } from 'react'
import { KeyRound, Pencil, Plus, Search, UserCheck, UserX } from 'lucide-react'
import { useAuth } from '@/auth/AuthContext'
import { ROLES } from '@/auth/roles'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { DropdownMenuItem, DropdownMenuSeparator } from '@/components/ui/dropdown-menu'
import { Input } from '@/components/ui/input'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import GroupedList from '@/components/Common/GroupedList/GroupedList'
import ListPagination from '@/components/Common/ListPagination/ListPagination'
import ListRow from '@/components/Common/ListRow/ListRow'
import RowMenu from '@/components/Common/RowMenu/RowMenu'
import DeactivateUserDialog from '@/components/Users/DeactivateUserDialog/DeactivateUserDialog'
import PasswordResetDialog from '@/components/Users/PasswordResetDialog/PasswordResetDialog'
import UserFormDialog from '@/components/Users/UserFormDialog/UserFormDialog'
import userRepository from '@/repository/userRepository'
import { userHeading } from '@/util/groups'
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

  return (
    <section className="mx-auto grid max-w-page gap-6">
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

      <GroupedList records={result?.content ?? []} headingOf={userHeading} loading={loading}>
        {(user) => (
          <UserRow
            key={user.id}
            user={user}
            menu={
              <UserMenu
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
            }
          />
        )}
      </GroupedList>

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

function UserRow({ user, menu }) {
  return (
    <ListRow
      menu={menu}
      className={cn(
        'grid-cols-[minmax(0,1fr)_auto] sm:grid-cols-[minmax(0,1fr)_minmax(0,1fr)_5.5rem]',
        !user.active && 'text-muted-foreground',
      )}
    >
      {/* On phones the username is under the name; from sm it has a column of its own. */}
      <div className="sm:contents">
        <div className="font-medium wrap-anywhere">{user.name}</div>
        <div className="wrap-anywhere text-muted-foreground max-sm:text-xs">{user.username}</div>
      </div>
      <Badge variant={user.active ? 'secondary' : 'outline'}>{user.active ? 'Активен' : 'Неактивен'}</Badge>
    </ListRow>
  )
}

function UserMenu({ user, onEdit, onResetPassword, onDeactivate, onReactivate }) {
  return (
    <RowMenu name={user.name}>
      <DropdownMenuItem onSelect={() => onEdit(user)}>
        <Pencil aria-hidden="true" />
        Уреди
      </DropdownMenuItem>
      {user.role !== ROLES.ADMIN && (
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
    </RowMenu>
  )
}
