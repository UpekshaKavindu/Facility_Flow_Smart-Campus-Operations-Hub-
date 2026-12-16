/* eslint-disable react-hooks/immutability */
/* eslint-disable no-unused-vars */
import { useState, useEffect } from 'react';
import api from '../api/axiosConfig';
import { PlusIcon } from '@heroicons/react/24/outline';
import toast from 'react-hot-toast';
import LoadingSpinner from '../components/common/LoadingSpinner';
import EmptyState from '../components/common/EmptyState';
import ResourceCard from '../components/admin/ResourceCard';
import ResourceForm from '../components/admin/ResourceForm';
import { extractList } from '../api/extractList';

const AdminResources = ({ createMode = false }) => {
  const [resources, setResources] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showModal, setShowModal] = useState(createMode);
  const [formLoading, setFormLoading] = useState(false);
  const [editing, setEditing] = useState(null);
  const [formData, setFormData] = useState({
    name: '',
    type: '',
    capacity: '',
    location: '',
    status: 'ACTIVE',
    availabilityWindows: '',
  });

  useEffect(() => {
    fetchResources();
  }, []);

  const fetchResources = async () => {
    try {
      const response = await api.get('/resources');
      setResources(extractList(response.data)); // backend returns a Page ({ content: [...] })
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

  const resetForm = () => {
    setShowModal(false);
    setEditing(null);
    setFormData({
      name: '',
      type: '',
      capacity: '',
      location: '',
      status: 'ACTIVE',
      availabilityWindows: '',
    });
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setFormLoading(true);
    try {
      const payload = {
        name: formData.name,
        type: formData.type,
        capacity: parseInt(formData.capacity),
        location: formData.location,
        status: formData.status,
        availabilityWindows: formData.availabilityWindows
          .split(',')
          .map(s => s.trim())
          .filter(Boolean),
      };

      if (editing) {
        await api.put(`/resources/${editing.id}`, payload);
        toast.success('Resource updated successfully!');
      } else {
        await api.post('/resources', payload);
        toast.success('Resource created successfully!');
      }

      await fetchResources();
      resetForm();
    } catch (error) {
      const message =
          error.response?.data?.message ||
          error.response?.data ||
          'Failed to save resource';

      toast.error(message);
    } finally {
      setFormLoading(false);
    }
  };

  const handleDelete = async (id) => {
    if (!confirm('Are you sure you want to delete this resource?')) return;
    try {
      await api.delete(`/resources/${id}`);
      toast.success('Resource deleted');
      fetchResources();
    } catch (error) {
      const message =
          error.response?.data?.message ||
          error.response?.data ||
          'Failed to delete resource';

      toast.error(message);
    }
  };

  const handleEdit = (resource) => {
    setEditing(resource);
    setFormData({
      name: resource.name,
      type: resource.type,
      capacity: resource.capacity,
      location: resource.location,
      status: resource.status,
      availabilityWindows: resource.availabilityWindows?.join(', ') || '',
    });
    setShowModal(true);
  };

  return (
    <div className="mx-auto w-full max-w-6xl px-4 py-10 sm:px-6 lg:px-10">
      <div className="mb-8 flex items-center justify-between">
        <h1 className="text-2xl font-bold sm:text-3xl">Manage resources</h1>
        <button onClick={() => setShowModal(true)} className="btn btn-primary">
          <PlusIcon className="h-4 w-4" />
          Add resource
        </button>
      </div>

      {loading ? (
        <LoadingSpinner />
      ) : resources.length === 0 ? (
        <EmptyState message="No resources yet. Create your first one." />
      ) : (
        <div className="grid grid-cols-1 gap-5 md:grid-cols-2 lg:grid-cols-3">
          {resources.map((resource) => (
            <ResourceCard
              key={resource.id}
              resource={resource}
              onEdit={handleEdit}
              onDelete={handleDelete}
            />
          ))}
        </div>
      )}

      <ResourceForm
        isOpen={showModal}
        onClose={resetForm}
        onSubmit={handleSubmit}
        formData={formData}
        setFormData={setFormData}
        editing={editing}
        loading={formLoading}
      />
    </div>
  );
};

export default AdminResources;