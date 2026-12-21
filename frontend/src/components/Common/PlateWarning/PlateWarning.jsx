import { TriangleAlert } from 'lucide-react'

/** Shown under a plate search when Cyrillic letters are typed, because they never match a plate. */
export default function PlateWarning() {
  return (
    <p className="flex gap-1.5 text-destructive">
      <TriangleAlert aria-hidden="true" className="mt-px size-3.5 shrink-0" />
      Внесовте кирилични букви. Сменете ја тастатурата на латиница, на пр. SK 1234 AB.
    </p>
  )
}
