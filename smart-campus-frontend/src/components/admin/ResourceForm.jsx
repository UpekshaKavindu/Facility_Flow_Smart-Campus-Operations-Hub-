import { XMarkIcon } from '@heroicons/react/24/outline';

const ResourceForm = ({ isOpen, onClose, onSubmit, formData, setFormData, editing, loading }) => {
  if (!isOpen) return null;

  const handleSubmit = (e) => {
    e.preventDefault();
    onSubmit(e);
  };

  return (
    <div className="modal-overlay">
      <div className="modal-content">
        <div className="mb-5 flex items-center justify-between">
          <h2 className="text-lg font-bold">{editing ? 'Edit resource' : 'Create resource'}</h2>
          <button onClick={onClose} className="btn-ghost rounded-lg p-1.5">
            <XMarkIcon className="h-5 w-5" />
          </button>
        </div>
        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="label">Name</label>
            <input
              type="text"
              value={formData.name}
              onChange={(e) => setFormData({ ...formData, name: e.target.value })}
              className="input-field"
              required
            />
          </div>
          <div>
            <label className="label">Type</label>
            <input
              type="text"
              value={formData.type}
              onChange={(e) => setFormData({ ...formData, type: e.target.value })}
              className="input-field"
              required
            />
          </div>
          <div>
            <label className="label">Capacity</label>
            <input
              type="number"
              value={formData.capacity}
              onChange={(e) => setFormData({ ...formData, capacity: e.target.value })}
              className="input-field"
              min="1"
              required
            />
          </div>
          <div>
            <label className="label">Location</label>
            <input
              type="text"
              value={formData.location}
              onChange={(e) => setFormData({ ...formData, location: e.target.value })}
              className="input-field"
              required
            />
          </div>
          <div>
            <label className="label">Status</label>
            <select
              value={formData.status}
              onChange={(e) => setFormData({ ...formData, status: e.target.value })}
              className="input-field"
            >
              <option value="ACTIVE">Active</option>
              <option value="OUT_OF_SERVICE">Out of service</option>
            </select>
          </div>
          <div>
            <label className="label">Availability (comma separated)</label>
            <input
              type="text"
              value={formData.availabilityWindows}
              onChange={(e) => setFormData({ ...formData, availabilityWindows: e.target.value })}
              className="input-field"
              placeholder="Mon-Fri 9-17, Sat 10-15"
            />
          </div>
          <div className="flex gap-3 pt-2">
            <button type="submit" className="btn btn-primary flex-1" disabled={loading}>
              {loading ? 'Saving…' : (editing ? 'Update' : 'Create')}
            </button>
            <button type="button" onClick={onClose} className="btn btn-secondary">
              Cancel
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};

export default ResourceForm;