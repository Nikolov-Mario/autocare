import { useEffect, useRef, useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router'
import { ArrowLeft, Ban, RotateCcw, TriangleAlert } from 'lucide-react'
import { useAuth } from '@/auth/AuthContext'
import { ROLES } from '@/auth/roles'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Textarea } from '@/components/ui/textarea'
import ConfirmDialog from '@/components/Common/ConfirmDialog/ConfirmDialog'
import DetailList from '@/components/Common/DetailList/DetailList'
import FormField from '@/components/Common/FormField/FormField'
import FormMessage from '@/components/Common/FormMessage/FormMessage'
import LeaveDialog from '@/components/Common/LeaveDialog/LeaveDialog'
import OptionalMark from '@/components/Common/OptionalMark/OptionalMark'
import StickyMessage from '@/components/Common/StickyMessage/StickyMessage'
import { PAGES } from '@/components/Layout/menu'
import MechanicSelect from '@/components/WorkOrders/MechanicSelect/MechanicSelect'
import PartsEditor from '@/components/WorkOrders/PartsEditor/PartsEditor'
import Plate from '@/components/WorkOrders/Plate/Plate'
import StatusBadge from '@/components/WorkOrders/StatusBadge/StatusBadge'
import StatusLog from '@/components/WorkOrders/StatusLog/StatusLog'
import {
  formatQuantity,
  isChanged,
  readForm,
  readMileage,
  toForm,
  toLineErrors,
} from '@/components/WorkOrders/WorkOrderPage/workOrderForm'
import { FUEL_TYPE_LABELS, WORK_ORDER_STATUS_LABELS } from '@/constants/labels'
import { STATUS_MOVES, UNFINISHED_STATUSES } from '@/constants/workOrderStatuses'
import workOrderRepository from '@/repository/workOrderRepository'
import { formatDateTime, formatMileage, formatPhone, fullName, vehicleName } from '@/util/format'
import { toFormErrors } from '@/util/forms'
import { vehiclePanelPath } from '@/util/useRecordPanel'
import { useUnsavedChanges } from '@/util/useUnsavedChanges'

// The work order has changed since the page was loaded, so the message comes with a button that loads it again.
const OUTDATED = ['WORK_ORDER_EDITED', 'WORK_ORDER_STATUS_CHANGED', 'WORK_ORDER_READ_ONLY', 'PART_LINE_NOT_FOUND']

// The user can't open the work order (any more), so there's nothing left to show.
const CLOSED = [403, 404]

const FIX_FIELDS = 'Поправете ги означените полиња.'

/** One work order: the car, the customer, what has been done, and what can be done next. */
export default function WorkOrderPage() {
  const { id } = useParams()
  return (
    <section className="grid max-w-6xl grid-cols-[minmax(0,1fr)] gap-6">
      <BackLink />
      {/^\d+$/.test(id) ? <WorkOrder key={id} id={id} /> : <FormMessage>Сервисниот налог не е пронајден.</FormMessage>}
    </section>
  )
}

/** Back to the board the user came from, as it was; from a copied link, to the board itself. */
function BackLink() {
  const { user } = useAuth()
  const location = useLocation()
  const navigate = useNavigate()
  const board = user.role === ROLES.ADMIN ? PAGES.workOrders : PAGES.myWork

  const handleClick = (event) => {
    if (location.state?.fromBoard) {
      event.preventDefault()
      navigate(-1)
    }
  }

  return (
    <Link
      to={board.path}
      onClick={handleClick}
      className="-my-1 flex items-center gap-1.5 justify-self-start rounded-sm py-1 text-sm text-muted-foreground outline-none hover:text-foreground focus-visible:ring-3 focus-visible:ring-ring/50"
    >
      <ArrowLeft aria-hidden="true" className="size-4" />
      {board.label}
    </Link>
  )
}

function WorkOrder({ id }) {
  const { user } = useAuth()
  const isAdmin = user.role === ROLES.ADMIN
  const container = useRef(null)

  const [workOrder, setWorkOrder] = useState(null)
  // The form as it was loaded, with the number the server gave it. Changing the mechanic doesn't touch either.
  const [loaded, setLoaded] = useState(null)
  const [form, setForm] = useState(null)
  const [closed, setClosed] = useState('')
  const [fieldErrors, setFieldErrors] = useState({})
  // What was just done, or why it was refused: {kind, text, outdated}.
  const [message, setMessage] = useState(null)
  const [busy, setBusy] = useState(false)
  const [confirming, setConfirming] = useState(null)

  const editable = workOrder !== null && UNFINISHED_STATUSES.includes(workOrder.status)
  const changed = form !== null && isChanged(form, loaded.form)
  const blocker = useUnsavedChanges(changed)

  const show = (data) => {
    const loadedForm = toForm(data)
    setWorkOrder(data)
    setLoaded({ form: loadedForm, editVersion: data.editVersion })
    setForm(loadedForm)
    setFieldErrors({})
  }

  const load = async () => {
    try {
      show((await workOrderRepository.findById(id)).data)
    } catch (apiError) {
      if (CLOSED.includes(apiError.status)) {
        setWorkOrder(null)
        setForm(null)
        setClosed(apiError.message)
      } else {
        setMessage({ kind: 'error', text: apiError.message })
      }
    }
  }

  useEffect(() => {
    let current = true
    workOrderRepository
      .findById(id)
      .then((response) => current && show(response.data))
      .catch((apiError) => current && setClosed(apiError.message))
    return () => {
      current = false
    }
  }, [id])

  // The first field with a message may be off the screen, so it gets the focus.
  useEffect(() => {
    if (Object.values(fieldErrors).some(Boolean)) {
      container.current?.querySelector('[aria-invalid=true]')?.focus()
    }
  }, [fieldErrors])

  if (closed) {
    return <FormMessage>{closed}</FormMessage>
  }
  if (!workOrder) {
    return message ? (
      <FormMessage kind={message.kind}>{message.text}</FormMessage>
    ) : (
      <p className="text-muted-foreground">Се вчитува…</p>
    )
  }

  const { vehicle, customer } = workOrder

  const setField = (field, value, errorField = field) => {
    // The answer to a save replaces the form, so anything typed until it comes would be lost.
    if (busy) return
    setForm((current) => ({ ...current, [field]: value }))
    if (fieldErrors[errorField]) {
      setFieldErrors((current) => ({ ...current, [errorField]: undefined }))
    }
  }

  /** Shows why something was refused: under its fields, or above the page. Answers with the message. */
  const showError = (apiError) => {
    const { fieldErrors: refused, error } = toFormErrors(apiError)
    setFieldErrors(toLineErrors(refused, form))
    setMessage(error ? { kind: 'error', text: error, outdated: OUTDATED.includes(apiError.code) } : null)
  }

  /** Saves the form. Throws, like a refused request, when a field can't be read. */
  const saveForm = async () => {
    const { values, errors } = readForm(form)
    if (Object.keys(errors).length > 0) {
      throw { message: FIX_FIELDS, fieldErrors: errors }
    }
    show((await workOrderRepository.edit(id, { ...values, editVersion: loaded.editVersion })).data)
  }

  /** What's typed is saved first; if that's refused, the work order isn't moved. */
  const moveTo = async (status) => {
    if (changed) {
      await saveForm()
    }
    const { data } = await workOrderRepository.changeStatus(id, workOrder.status, status)
    setWorkOrder((current) => ({ ...current, status: data.status, completedAt: data.completedAt }))
    setMessage({ kind: 'success', text: `Налогот е сега „${WORK_ORDER_STATUS_LABELS[data.status]}“.` })
    // The status log has a new line.
    await load()
  }

  const run = async (action) => {
    setBusy(true)
    setMessage(null)
    setFieldErrors({})
    try {
      await action()
    } catch (apiError) {
      showError(apiError)
    } finally {
      setBusy(false)
    }
  }

  const handleSave = (event) => {
    event.preventDefault()
    run(async () => {
      await saveForm()
      setMessage({ kind: 'success', text: 'Промените се зачувани.' })
    })
  }

  const handleAssign = (mechanic) =>
    run(async () => {
      const { data } = await workOrderRepository.assign(id, mechanic?.id ?? null)
      if (changed) {
        // What's typed stays, and so does the number it was loaded with.
        setWorkOrder(data)
      } else {
        show(data)
      }
      setMessage({ kind: 'success', text: mechanic ? `Налогот е доделен: ${mechanic.name}.` : 'Налогот е недоделен.' })
    })

  const askCancel = () => {
    setMessage(null)
    setConfirming({
      title: `Да се откаже налогот за ${vehicle.plate}?`,
      description:
        'Возилото си оди без поправка. Откажан налог не влегува во сервисната историја и не може повторно да се отвори.',
      confirmLabel: 'Откажи налог',
      savingLabel: 'Се откажува…',
      cancelLabel: 'Назад',
      destructive: true,
      run: async () => {
        try {
          await moveTo('CANCELLED')
        } catch (apiError) {
          // The dialog shows the message too, but the fields and the button that loads again are on the page.
          showError(apiError)
          throw apiError
        }
      },
    })
  }

  const loadAgain = async () => {
    setMessage(null)
    await load()
  }

  const askLoadAgain = () => {
    if (!changed) {
      run(loadAgain)
      return
    }
    setConfirming({
      title: 'Да се вчита повторно?',
      description:
        'Ќе се прикаже налогот како што е сега зачуван, а внесеното на оваа страница ќе се изгуби. Ако ви треба, прво копирајте го.',
      confirmLabel: 'Вчитај повторно',
      savingLabel: 'Се вчитува…',
      cancelLabel: 'Назад',
      destructive: true,
      run: loadAgain,
    })
  }

  return (
    <div ref={container} className="grid grid-cols-[minmax(0,1fr)] gap-6">
      <div className="flex flex-wrap items-start justify-between gap-x-6 gap-y-4">
        <div className="grid gap-1.5">
          <h1 className="flex flex-wrap items-center gap-3 text-2xl">
            <Plate>{vehicle.plate}</Plate>
            <StatusBadge status={workOrder.status} />
          </h1>
          <p className="wrap-anywhere text-muted-foreground">{vehicleName(vehicle)}</p>
        </div>
        <div className="flex flex-wrap gap-2">
          {isAdmin && editable && (
            <Button variant="destructive" disabled={busy} onClick={askCancel}>
              <Ban aria-hidden="true" />
              Откажи налог
            </Button>
          )}
          {isAdmin && workOrder.status === 'COMPLETED' && (
            <Button variant="outline" disabled={busy} onClick={() => run(() => moveTo('IN_PROGRESS'))}>
              <RotateCcw aria-hidden="true" />
              Отвори повторно
            </Button>
          )}
          {STATUS_MOVES[workOrder.status]?.map((move, index, moves) => (
            <Button
              key={move.status}
              variant={index === moves.length - 1 ? 'default' : 'outline'}
              disabled={busy}
              onClick={() => run(() => moveTo(move.status))}
            >
              {move.label}
            </Button>
          ))}
        </div>
      </div>

      <StickyMessage kind={message?.kind}>
        {message && (
          <>
            {message.text}
            {message.outdated && (
              <Button variant="outline" size="sm" className="mt-2 flex text-foreground" onClick={askLoadAgain}>
                Вчитај повторно
              </Button>
            )}
          </>
        )}
      </StickyMessage>

      <div className="grid grid-cols-[minmax(0,1fr)] items-start gap-6 lg:grid-cols-[minmax(0,1fr)_22rem] lg:grid-rows-[auto_1fr]">
        <Card className="lg:col-start-2">
          <CardHeader>
            <CardTitle>Податоци</CardTitle>
          </CardHeader>
          <CardContent className="grid gap-5">
            <DetailList
              className="sm:grid-cols-[6.5rem_minmax(0,1fr)]"
              items={[
                { label: 'Причина', value: workOrder.reason },
                { label: 'Клиент', value: fullName(customer) },
                {
                  label: 'Телефон',
                  value: (
                    <a href={`tel:${customer.phone}`} className="text-primary hover:underline">
                      {formatPhone(customer.phone)}
                    </a>
                  ),
                },
                { label: 'Гориво', value: FUEL_TYPE_LABELS[vehicle.fuelType] },
                { label: 'Број на шасија', value: vehicle.vin },
                ...(workOrder.completedAt
                  ? [{ label: 'Завршен на', value: formatDateTime(workOrder.completedAt) }]
                  : []),
                ...(isAdmin && editable ? [] : [{ label: 'Механичар', value: workOrder.mechanic?.name ?? 'Недоделен' }]),
              ]}
            />
            {isAdmin && editable && (
              <FormField id="work-order-mechanic" label="Механичар" error={fieldErrors.mechanicId}>
                {(fieldProps) => (
                  <MechanicSelect
                    value={workOrder.mechanic}
                    onChange={handleAssign}
                    disabled={busy}
                    {...fieldProps}
                  />
                )}
              </FormField>
            )}
            {isAdmin && (
              <Link to={vehiclePanelPath(vehicle.id)} className="justify-self-start text-primary hover:underline">
                Отвори го возилото
              </Link>
            )}
          </CardContent>
        </Card>

        <Card className="lg:col-start-1 lg:row-span-2 lg:row-start-1">
          <CardHeader>
            <CardTitle>Работа на возилото</CardTitle>
          </CardHeader>
          <CardContent>
            {editable ? (
              <form onSubmit={handleSave} noValidate className="grid gap-6">
                <FormField
                  id="work-order-work-done"
                  label="Извршена работа"
                  error={fieldErrors.workDone}
                  hint="Потребна е за да се заврши налогот."
                >
                  <Textarea
                    className="min-h-28"
                    value={form.workDone}
                    onChange={(event) => setField('workDone', event.target.value)}
                  />
                </FormField>

                <PartsEditor
                  parts={form.parts}
                  errors={fieldErrors}
                  onChange={(parts, errorField) => setField('parts', parts, errorField)}
                />

                <MileageField
                  value={form.mileage}
                  lastRecorded={workOrder.lastRecordedMileage}
                  error={fieldErrors.mileageAtIntake}
                  onChange={(value) => setField('mileage', value, 'mileageAtIntake')}
                />

                <FormField
                  id="work-order-notes"
                  label="Забелешки"
                  labelAside={<OptionalMark />}
                  error={fieldErrors.internalNotes}
                >
                  <Textarea
                    value={form.internalNotes}
                    onChange={(event) => setField('internalNotes', event.target.value)}
                  />
                </FormField>

                <div className="flex flex-wrap items-center gap-3">
                  <Button type="submit" disabled={busy || !changed}>
                    {busy ? 'Се зачувува…' : 'Зачувај'}
                  </Button>
                  {changed && <p className="text-sm text-muted-foreground">Имате незачувани промени.</p>}
                </div>
              </form>
            ) : (
              <DetailList
                items={[
                  { label: 'Извршена работа', value: workOrder.workDone },
                  { label: 'Делови', value: workOrder.parts.length > 0 && <PartList parts={workOrder.parts} /> },
                  {
                    label: 'Километража',
                    value: workOrder.mileageAtIntake !== null && formatMileage(workOrder.mileageAtIntake),
                  },
                  { label: 'Забелешки', value: workOrder.internalNotes },
                ]}
              />
            )}
          </CardContent>
        </Card>

        <Card className="lg:col-start-2">
          <CardHeader>
            <CardTitle>Промени на статусот</CardTitle>
          </CardHeader>
          <CardContent>
            <StatusLog lines={workOrder.statusLog} />
          </CardContent>
        </Card>
      </div>

      <ConfirmDialog action={confirming} onClose={() => setConfirming(null)} />
      <LeaveDialog blocker={blocker} />
    </div>
  )
}

/** Warns about a mileage below the last recorded one, which is usually a typing mistake, but can be saved. */
function MileageField({ value, lastRecorded, error, onChange }) {
  const mileage = readMileage(value)
  const lower = lastRecorded !== null && typeof mileage === 'number' && mileage < lastRecorded

  return (
    <div className="grid gap-2">
      <FormField
        id="work-order-mileage"
        label="Километража при прием"
        labelAside={<OptionalMark />}
        error={error}
        hint={!lower && lastRecorded !== null && `Последна запишана: ${formatMileage(lastRecorded)}.`}
      >
        <Input
          inputMode="numeric"
          autoComplete="off"
          className="max-w-48 tabular-nums"
          value={value}
          onChange={(event) => onChange(event.target.value)}
        />
      </FormField>
      <div aria-live="polite" className="empty:hidden">
        {lower && !error && (
          <p className="flex gap-1.5 text-sm">
            <TriangleAlert aria-hidden="true" className="mt-0.5 size-4 shrink-0 text-status-waiting" />
            Помалку е од последната запишана километража, {formatMileage(lastRecorded)}. Проверете ја; може и вака да
            се зачува.
          </p>
        )}
      </div>
    </div>
  )
}

function PartList({ parts }) {
  return (
    <ul className="grid gap-1">
      {parts.map((part) => (
        <li key={part.id} className="flex justify-between gap-4">
          <span className="wrap-anywhere">{part.name}</span>
          <span className="tabular-nums">{formatQuantity(part.quantity)}</span>
        </li>
      ))}
    </ul>
  )
}
