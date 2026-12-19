const labels = {
  PENDING: 'Pending',
  CONFIRMED: 'Accepted',
  IN_PROGRESS: 'In progress',
  COMPLETED: 'Completed',
  CANCELLED: 'Cancelled',
  REJECTED: 'Rejected',
  EXPIRED: 'Expired',
}

export default function StatusBadge({ status }) {
  const normalized = String(status || 'PENDING').toUpperCase()
  return (
    <span className={`status-badge status-${normalized.toLowerCase()}`}>
      {labels[normalized] || status}
    </span>
  )
}
