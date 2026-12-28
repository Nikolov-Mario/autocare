import { useEffect, useRef, useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router'
import { ArrowLeft, Ban, LogIn, RotateCcw, TriangleAlert, UserX } from 'lucide-react'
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
import RecordPanels from '@/components/Records/RecordPanels/RecordPanels'
import { useRecords } from '@/components/Records/RecordPanels/useRecords'
import LookupPanel from '@/components/Vehicles/LookupPanel/LookupPanel'
import BookingForm from '@/components/WorkOrders/BookingForm/BookingForm'
import MechanicSelect from '@/components/WorkOrders/MechanicSelect/MechanicSelect'
import PartList from '@/components/WorkOrders/PartList/PartList'
import PartsEditor from '@/components/WorkOrders/PartsEditor/PartsEditor'
import Plate from '@/components/WorkOrders/Plate/Plate'
import StatusBadge from '@/components/WorkOrders/StatusBadge/StatusBadge'
import StatusLog from '@/components/WorkOrders/StatusLog/StatusLog'
import * as bookingForm from '@/components/WorkOrders/WorkOrderPage/bookingForm'
import * as shopForm from '@/components/WorkOrders/WorkOrderPage/workOrderForm'
import { FUEL_TYPE_LABELS, WORK_ORDER_STATUS_LABELS } from '@/constants/labels'
import { STATUS_MOVES, UNFINISHED_STATUSES } from '@/constants/workOrderStatuses'
import workOrderRepository from '@/repository/workOrderRepository'
import { shopNow } from '@/util/dates'
import {
  formatBookingTime,
  formatDateTime,
  formatMileage,
  formatPhone,
  fullName,
  vehicleName,
} from '@/util/format'
import { toFormErrors } from '@/util/forms'
import { useRecordPanel } from '@/util/useRecordPanel'
import { useUnsavedChanges } from '@/util/useUnsavedChanges'

// The work order has changed since the page was loaded, so the message comes with a button that loads it again.
const OUTDATED = [
  'WORK_ORDER_EDITED',
  'WORK_ORDER_STATUS_CHANGED',
  'WORK_ORDER_READ_ONLY',
  'BOOKING_READ_ONLY',
  'PART_LINE_NOT_FOUND',
]

// The user can't open the work order (any more), so there's nothing left to show.
const CLOSED = [403, 404]

// After these, a booking never becomes a job.
const FINAL_BOOKING_MOVES = ['CANCELLED', 'NO_SHOW']

const FIX_FIELDS = 'Поправете ги означените полиња.'

/** One work order, a booking or a job in the shop: the car, the customer, what has been done, and what's next. */
export default function WorkOrderPage() {
  const { id } = useParams()
  return (
    <section className="mx-auto grid max-w-page grid-cols-[minmax(0,1fr)] gap-6">
      <BackLink />
      {/^\d+$/.test(id) ? <WorkOrder key={id} id={id} /> : <FormMessage>Сервисниот налог не е пронајден.</FormMessage>}
    </section>
  )
}

/**
 * Back to the page the user came from, as it was; from a copied link, to the board. Another job's page has no name in
 * the menu, so the link only says "Назад" then.
 */
function BackLink() {
  const { user } = useAuth()
  const location = useLocation()
  const navigate = useNavigate()
  const board = user.role === ROLES.ADMIN ? PAGES.workOrders : PAGES.myWork
  const openedFrom = Object.values(PAGES).find((page) => page.path === location.state?.from)
  const page = openedFrom ?? board

  const handleClick = (event) => {
    if (openedFrom || location.state?.fromBoard || location.state?.fromJob) {
      event.preventDefault()
      navigate(-1)
    }
  }

  return (
    <Link
      to={page.path}
      onClick={handleClick}
      className="-my-1 flex items-center gap-1.5 justify-self-start rounded-sm py-1 text-sm text-muted-foreground outline-none hover:text-foreground focus-visible:ring-3 focus-visible:ring-ring/50"
    >
      <ArrowLeft aria-hidden="true" className="size-4" />
      {location.state?.fromJob ? 'Назад' : page.label}
    </Link>
  )
}

function WorkOrder({ id }) {
  const { user } = useAuth()
  const isAdmin = user.role === ROLES.ADMIN
  const container = useRef(null)

  const [workOrder, setWorkOrder] = useState(null)
  // The form as it was loaded, a booking's or a job's, with the number the server gave it. Changing the mechanic
  // doesn't touch any of them.
  const [loaded, setLoaded] = useState(null)
  const [form, setForm] = useState(null)
  const [closed, setClosed] = useState('')
  const [fieldErrors, setFieldErrors] = useState({})
  // What was just done, or why it was refused: {kind, text, outdated}.
  const [message, setMessage] = useState(null)
  const [busy, setBusy] = useState(false)
  const [confirming, setConfirming] = useState(null)

  const booked = workOrder?.status === 'BOOKED'
  const editable = workOrder !== null && UNFINISHED_STATUSES.includes(workOrder.status)
  const changed = form !== null && loaded.kind.isChanged(form, loaded.form)
  const blocker = useUnsavedChanges(changed)
  const panel = useRecordPanel()

  const show = (data) => {
    const kind = data.status === 'BOOKED' ? bookingForm : shopForm
    const loadedForm = kind.toForm(data)
    setWorkOrder(data)
    setLoaded({ kind, form: loadedForm, editVersion: data.editVersion })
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

  /** After a change in the side panel, the car and the customer are loaded again. What's typed stays. */
  const reloadRecords = async () => {
    try {
      const { data } = await workOrderRepository.findById(id)
      setWorkOrder((current) => current && { ...current, vehicle: data.vehicle, customer: data.customer })
    } catch {
      // The change itself is saved; only the names on this page stay the old ones until it's opened again.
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
  const assignable = isAdmin && (booked || editable)
  // A booking that was cancelled or never came has no work to show.
  const wasInShop = editable || workOrder.statusLog.some((line) => line.toStatus === 'OPEN')
  const dropOffPassed = workOrder.scheduledAt !== null && workOrder.scheduledAt.slice(0, 16) <= shopNow()

  /** `errorField` is where the server's message is, when it isn't under the field's own name. */
  const setField = (field, value, errorField) => {
    // The answer to a save replaces the form, so anything typed until it comes would be lost.
    if (busy) return
    setForm((current) => ({ ...current, [field]: value }))
    for (const name of [field, errorField]) {
      if (fieldErrors[name]) {
        setFieldErrors((current) => ({ ...current, [name]: undefined }))
      }
    }
  }

  /** Shows why something was refused: under its fields, or above the page. Answers with the message. */
  const showError = (apiError) => {
    const { fieldErrors: refused, error } = toFormErrors(apiError)
    setFieldErrors(booked ? refused : shopForm.toLineErrors(refused, form))
    setMessage(
      error
        ? {
            kind: 'error',
            text: error,
            outdated: OUTDATED.includes(apiError.code),
            // The job that stands in the way of an arrival.
            jobId: apiError.code === 'VEHICLE_ALREADY_IN_SHOP' ? apiError.details.workOrderId : null,
          }
        : null,
    )
  }

  /** Saves the form and answers with the saved work order. Throws, like a refused request, when a field can't be read. */
  const saveForm = async () => {
    const { values, errors } = loaded.kind.readForm(form)
    if (Object.keys(errors).length > 0) {
      throw { message: FIX_FIELDS, fieldErrors: errors }
    }
    const { data } = booked
      ? await workOrderRepository.editBooking(id, values)
      : await workOrderRepository.edit(id, { ...values, editVersion: loaded.editVersion })
    show(data)
    return data
  }

  /** What's typed is saved first; if that's refused, the work order isn't moved. */
  const moveTo = async (status) => {
    const saved = changed ? await saveForm() : workOrder
    const { data } = await workOrderRepository.changeStatus(id, workOrder.status, status)
    // A booking that has arrived gets the form of a job.
    show({ ...saved, status: data.status, completedAt: data.completedAt })
    setMessage({
      kind: 'success',
      text: `${FINAL_BOOKING_MOVES.includes(status) && booked ? 'Терминот' : 'Налогот'} е сега „${WORK_ORDER_STATUS_LABELS[data.status]}“.`,
    })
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
      const what = booked ? 'Терминот' : 'Налогот'
      setMessage({ kind: 'success', text: mechanic ? `${what} е доделен: ${mechanic.name}.` : `${what} е недоделен.` })
    })

  /** Asks before a move that can't be undone. `texts` are the dialog's. */
  const askMove = (status, texts) => {
    setMessage(null)
    setConfirming({
      cancelLabel: 'Назад',
      ...texts,
      run: async () => {
        try {
          await moveTo(status)
        } catch (apiError) {
          // The dialog shows the message too, but the fields and the button that loads again are on the page.
          showError(apiError)
          throw apiError
        }
      },
    })
  }

  const askCancel = () =>
    askMove(
      'CANCELLED',
      booked
        ? {
            title: `Да се откаже терминот за ${vehicle.plate}?`,
            description: 'Откажан термин не може да се врати. За друг ден закажете нов термин.',
            confirmLabel: 'Откажи термин',
            savingLabel: 'Се откажува…',
            destructive: true,
          }
        : {
            title: `Да се откаже налогот за ${vehicle.plate}?`,
            description:
              'Возилото си оди без поправка. Откажан налог не влегува во сервисната историја и не може повторно да се отвори.',
            confirmLabel: 'Откажи налог',
            savingLabel: 'Се откажува…',
            destructive: true,
          },
    )

  const askNoShow = () =>
    askMove('NO_SHOW', {
      title: `Возилото ${vehicle.plate} не се појави?`,
      description: 'Ова не може да се врати. Ако возилото дојде подоцна, отворете нов налог или закажете нов термин.',
      confirmLabel: 'Не се појави',
      savingLabel: 'Се зачувува…',
      destructive: true,
    })

  const askArrived = () =>
    askMove('OPEN', {
      title: `Возилото ${vehicle.plate} пристигна?`,
      description: 'Терминот станува налог во „Отворен“ и не може да се врати во „Закажан“.',
      confirmLabel: 'Пристигна',
      savingLabel: 'Се зачувува…',
    })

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
      description: `Ќе се прикаже ${booked ? 'терминот' : 'налогот'} како што е сега зачуван, а внесеното на оваа страница ќе се изгуби. Ако ви треба, прво копирајте го.`,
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
          {isAdmin && (booked || editable) && (
            <Button variant="destructive" disabled={busy} onClick={askCancel}>
              <Ban aria-hidden="true" />
              {booked ? 'Откажи термин' : 'Откажи налог'}
            </Button>
          )}
          {isAdmin && booked && dropOffPassed && (
            <Button variant="outline" disabled={busy} onClick={askNoShow}>
              <UserX aria-hidden="true" />
              Не се појави
            </Button>
          )}
          {isAdmin && booked && (
            <Button disabled={busy} onClick={askArrived}>
              <LogIn aria-hidden="true" />
              Пристигна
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
            {message.jobId && (
              <>
                {' '}
                <Link to={`/work-orders/${message.jobId}`} className="font-medium text-primary">
                  Отвори го налогот
                </Link>
              </>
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
                // A booking's time and reason are in its own card.
                ...(wasInShop && workOrder.scheduledAt
                  ? [{ label: 'Закажан за', value: formatBookingTime(workOrder.scheduledAt) }]
                  : []),
                ...(wasInShop ? [{ label: 'Причина', value: workOrder.reason }] : []),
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
                ...(assignable ? [] : [{ label: 'Механичар', value: workOrder.mechanic?.name ?? 'Недоделен' }]),
              ]}
            />
            {assignable && (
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
            {/* The car's service history is there too. */}
            <Link {...panel.linkTo('vehicle', vehicle.id)} className="justify-self-start text-primary hover:underline">
              Отвори го возилото
            </Link>
          </CardContent>
        </Card>

        <Card className="lg:col-start-1 lg:row-span-2 lg:row-start-1">
          <CardHeader>
            <CardTitle>{wasInShop ? 'Работа на возилото' : 'Термин'}</CardTitle>
          </CardHeader>
          <CardContent>
            {!wasInShop && isAdmin && booked && (
              <>
                <BookingForm
                  form={form}
                  errors={fieldErrors}
                  changed={changed}
                  busy={busy}
                  onChange={setField}
                  onSubmit={handleSave}
                />
                {!dropOffPassed && (
                  <p className="mt-6 border-t pt-4 text-sm text-muted-foreground">
                    „Не се појави“ може да се означи од {formatBookingTime(workOrder.scheduledAt)}.
                  </p>
                )}
              </>
            )}
            {!wasInShop && !(isAdmin && booked) && (
              <DetailList
                items={[
                  { label: 'Закажан за', value: formatBookingTime(workOrder.scheduledAt) },
                  { label: 'Причина', value: workOrder.reason },
                ]}
              />
            )}
            {wasInShop && editable && (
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
            )}
            {wasInShop && !editable && (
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
      {isAdmin ? <JobRecords onChanged={reloadRecords} /> : <LookupPanel />}
    </div>
  )
}

/** The admin's side panel over the job: its car, the owner, and their other cars. */
function JobRecords({ onChanged }) {
  return <RecordPanels records={useRecords(onChanged)} />
}

/** Warns about a mileage below the last recorded one, which is usually a typing mistake, but can be saved. */
function MileageField({ value, lastRecorded, error, onChange }) {
  const mileage = shopForm.readMileage(value)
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
