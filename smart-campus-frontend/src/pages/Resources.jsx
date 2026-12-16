/* eslint-disable react-hooks/immutability */
/* eslint-disable no-unused-vars */
import { useState, useEffect } from 'react';
import api from '../api/axiosConfig';
import toast from 'react-hot-toast';
import LoadingSpinner from '../components/common/LoadingSpinner';
import EmptyState from '../components/common/EmptyState';
import { extractList } from '../api/extractList';

const Resources = () => {
  const [resources, setResources] = useState([]);
  const [loading, setLoading] = useState(true);
  const [filters, setFilters] = useState({ type: '', location: '', minCapacity: '' });

  useEffect(() => {
    fetchResources();
  }, []);

  const fetchResources = async () => {
    try {
      const response = await api.get('/resources');
      setResources(extractList(response.data)); // backend may return a Page ({ content: [...] }) or a plain array
    } catch (error) {
      const message =
          error.response?.data?.message ||
          error.response?.data ||
          'Failed to fetch resources';

      toast.error(message);
    } finally {
      setLoading(false);
    }
  };

  const handleFilter = async () => {
    setLoading(true);
    try {
      const params = new URLSearchParams();
      if (filters.type) params.append('type', filters.type);
      if (filters.location) params.append('location', filters.location);
      // backend param එකේ නම "capacity" — "minCapacity" නෙවෙයි
      if (filters.minCapacity) params.append('capacity', filters.minCapacity);

      const response = await api.get(`/resources?${params.toString()}`);
      setResources(extractList(response.data));
    } catch (error) {
      const message =
          error.response?.data?.message ||
          error.response?.data ||
          'Failed to filter resources';

      toast.error(message);
    } finally {
      setLoading(false);
    }
  };

  const clearFilters = () => {
    setFilters({ type: '', location: '', minCapacity: '' });
    fetchResources();
  };

  return (
    <div className="mx-auto w-full max-w-6xl px-4 py-10 sm:px-6 lg:px-10">
      <div className="mb-8">
        <h1 className="text-2xl font-bold sm:text-3xl">Campus resources</h1>
        <p className="mt-1" style={{ color: 'var(--color-ink-muted)' }}>
          Browse and search available rooms and equipment
        </p>
      </div>

      <div className="card mb-6">
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
          <div>
            <label className="label">Type</label>
            <input type="text" value={filters.type}
              onChange={(e) => setFilters({ ...filters, type: e.target.value })}
              className="input-field" placeholder="e.g. Lecture hall" />
          </div>
          <div>
            <label className="label">Location</label>
            <input type="text" value={filters.location}
              onChange={(e) => setFilters({ ...filters, location: e.target.value })}
              className="input-field" placeholder="e.g. Building A" />
          </div>
          <div>
            <label className="label">Min capacity</label>
            <input type="number" value={filters.minCapacity}
              onChange={(e) => setFilters({ ...filters, minCapacity: e.target.value })}
              className="input-field" placeholder="e.g. 50" min="1" />
          </div>
        </div>
        <div className="mt-4 flex gap-3">
          <button onClick={handleFilter} className="btn btn-primary">Apply filters</button>
          <button onClick={clearFilters} className="btn btn-secondary">Clear</button>
        </div>
      </div>

      {loading ? (
        <LoadingSpinner />
      ) : resources.length === 0 ? (
        <EmptyState message="No resources available right now. Check back later." />
      ) : (
        <div className="grid grid-cols-1 gap-5 md:grid-cols-2 lg:grid-cols-3">
          {resources.map((resource) => (
            <div key={resource.id} className="card card-interactive">
              <h3 className="text-lg font-semibold">{resource.name}</h3>
              <p className="text-sm" style={{ color: 'var(--color-ink-muted)' }}>{resource.type}</p>
              <p className="text-sm" style={{ color: 'var(--color-ink-muted)' }}>Capacity {resource.capacity}</p>
              <p className="text-sm" style={{ color: 'var(--color-ink-muted)' }}>{resource.location}</p>
              {resource.availabilityWindows?.length > 0 && (
                <p className="mt-1 text-sm" style={{ color: 'var(--color-ink-faint)' }}>
                  Available: {resource.availabilityWindows.join(', ')}
                </p>
              )}
              <span className={`badge mt-3 ${resource.status === 'ACTIVE' ? 'badge-success' : 'badge-danger'}`}>
                {resource.status}
              </span>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};

export default Resources;