export default function LoadingState({ label = 'Loading...' }) {
  return (
    <div className="loading-state" role="status">
      <span className="spinner-border spinner-border-sm" aria-hidden="true"></span>
      <span>{label}</span>
    </div>
  )
}
