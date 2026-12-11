/** Stands in for a screen that a later phase builds. */
export default function PlaceholderPage({ title, phase }) {
  return (
    <section className="max-w-5xl">
      <h1 className="text-2xl font-semibold tracking-tight">{title}</h1>
      <p className="mt-6 rounded-lg border border-dashed bg-card px-6 py-12 text-center text-muted-foreground">
        Овој екран ќе биде изработен во фаза {phase}.
      </p>
    </section>
  )
}
