export default function ErrorState({ message, onRetry }) {
  return (
    <div className="rounded-2xl border border-red-200 bg-red-50 px-4 py-4 text-red-800">
      <p className="font-semibold">Request failed</p>
      <p className="mt-1 text-sm">{message}</p>
      {onRetry && (
        <button
          type="button"
          onClick={onRetry}
          className="mt-3 rounded-full bg-red-800 px-4 py-1.5 text-sm font-semibold text-white"
        >
          Retry
        </button>
      )}
    </div>
  )
}
