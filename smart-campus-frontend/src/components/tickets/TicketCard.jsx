import { Link } from 'react-router-dom';

const statusBadge = {
  OPEN: 'badge-neutral',
  IN_PROGRESS: 'badge-warning',
  RESOLVED: 'badge-success',
  CLOSED: 'badge-neutral',
  REJECTED: 'badge-danger',
};

const priorityColor = {
  HIGH: 'var(--color-danger)',
  MEDIUM: 'var(--color-warning)',
  LOW: 'var(--color-success)',
};

const TicketCard = ({ ticket }) => {
  return (
    <Link to={`/tickets/${ticket.id}`} className="card card-interactive block">
      <div className="flex flex-col items-start justify-between gap-4 sm:flex-row sm:items-center">
        <div className="min-w-0">
          <h3 className="text-lg font-semibold">{ticket.category}</h3>
          <p className="mt-1 line-clamp-2 text-sm" style={{ color: 'var(--color-ink-muted)' }}>
            {ticket.description}
          </p>
          <div className="mt-2 flex flex-wrap items-center gap-2">
            <span className="text-xs font-semibold" style={{ color: priorityColor[ticket.priority] || 'var(--color-ink-muted)' }}>
              {ticket.priority}
            </span>
            <span className={`badge ${statusBadge[ticket.status] || 'badge-neutral'}`}>{ticket.status}</span>
          </div>
        </div>
        <div className="data-mono shrink-0 text-sm" style={{ color: 'var(--color-ink-faint)' }}>
          {new Date(ticket.createdAt).toLocaleDateString()}
        </div>
      </div>
    </Link>
  );
};

export default TicketCard;