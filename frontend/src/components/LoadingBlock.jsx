export default function LoadingBlock({ lines = 3 }) {
  return (
    <div className="space-y-3" aria-busy="true" aria-live="polite">
      <span className="sr-only">Loading</span>
      {Array.from({ length: lines }, (_, index) => (
        <div
          key={index}
          className="h-12 animate-pulse rounded-xl bg-[#ebe4d8]"
          style={{ width: index === lines - 1 ? '70%' : '100%' }}
        />
      ))}
    </div>
  )
}
