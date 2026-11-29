export default function EmptyState({ title, detail }) {
  return (
    <div className="rounded-2xl border border-dashed border-line bg-card px-4 py-8 text-center">
      <p className="font-semibold text-ink">{title}</p>
      {detail && <p className="mt-1 text-sm text-mute">{detail}</p>}
    </div>
  )
}
