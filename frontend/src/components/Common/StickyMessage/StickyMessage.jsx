import FormMessage from '@/components/Common/FormMessage/FormMessage'

/** A message that stays in view under the header while the page scrolls, for long pages such as the boards. */
export default function StickyMessage({ kind, children }) {
  if (!children) {
    return null
  }
  return (
    <div className="sticky top-18 z-20 rounded-lg shadow-md">
      <FormMessage kind={kind}>{children}</FormMessage>
    </div>
  )
}
