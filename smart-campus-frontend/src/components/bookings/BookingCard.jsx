const statusBadge = {
  PENDING: 'badge-warning',
  APPROVED: 'badge-success',
  REJECTED: 'badge-danger',
  CANCELLED: 'badge-neutral',
};

const BookingCard = ({ booking, resourceName, onCancel }) => {
  const canCancel = booking.status === 'APPROVED' || booking.status === 'PENDING';
  return (
      <div className="card card-interactive">
        <div className="flex flex-col items-start justify-between gap-4 sm:flex-row sm:items-center">
          <div>
            <h3 className="text-lg font-semibold">{booking.purpose}</h3>
            <p className="mt-1 text-sm" style={{ color: 'var(--color-ink-muted)' }}>
              Resource: <span className="font-medium">{resourceName}</span>
            </p>
            <p className="text-sm" style={{ color: 'var(--color-ink-muted)' }}>
              {new Date(booking.startTime).toLocaleString()} – {new Date(booking.endTime).toLocaleString()}
            </p>
            <p className="text-sm" style={{ color: 'var(--color-ink-muted)' }}>
              {booking.attendees} attendee{booking.attendees === 1 ? '' : 's'}
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-3">
            <span className={`badge ${statusBadge[booking.status] || 'badge-neutral'}`}>{booking.status}</span>
            {canCancel && (
                <button onClick={() => onCancel(booking.id)} className="btn btn-danger text-sm">
                  Cancel
                </button>
            )}
          </div>
        </div>
        {booking.rejectionReason && (
            <p className="mt-3 text-sm" style={{ color: 'var(--color-danger)' }}>
              Reason: {booking.rejectionReason}
            </p>
        )}
      </div>
  );
};

export default BookingCard;