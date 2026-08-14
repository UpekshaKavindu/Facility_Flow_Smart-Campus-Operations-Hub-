import { PencilIcon, TrashIcon } from '@heroicons/react/24/outline';

const ResourceCard = ({ resource, onEdit, onDelete }) => {
  const isActive = resource.status === 'ACTIVE';
  return (
    <div className="card card-interactive">
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <h3 className="text-lg font-semibold">{resource.name}</h3>
          <p className="text-sm" style={{ color: 'var(--color-ink-muted)' }}>{resource.type}</p>
          <p className="text-sm" style={{ color: 'var(--color-ink-muted)' }}>Capacity {resource.capacity}</p>
          <p className="text-sm" style={{ color: 'var(--color-ink-muted)' }}>{resource.location}</p>
          <span className={`badge mt-2 ${isActive ? 'badge-success' : 'badge-danger'}`}>{resource.status}</span>
        </div>
        <div className="flex shrink-0 gap-1">
          <button onClick={() => onEdit(resource)} className="btn-ghost rounded-lg p-2" title="Edit">
            <PencilIcon className="h-4 w-4" />
          </button>
          <button
            onClick={() => onDelete(resource.id)}
            className="rounded-lg p-2 transition-colors duration-150 hover:bg-red-50"
            style={{ color: 'var(--color-danger)' }}
            title="Delete"
          >
            <TrashIcon className="h-4 w-4" />
          </button>
        </div>
      </div>
    </div>
  );
};

export default ResourceCard;