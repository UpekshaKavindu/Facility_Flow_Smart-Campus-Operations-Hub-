 
/* eslint-disable react-hooks/immutability */
/* eslint-disable no-unused-vars */
import { useState, useEffect } from 'react';
import api from '../api/axiosConfig';
import { PlusIcon } from '@heroicons/react/24/outline';
import toast from 'react-hot-toast';
import LoadingSpinner from '../components/common/LoadingSpinner';
import EmptyState from '../components/common/EmptyState';
import BookingCard from '../components/bookings/BookingCard';
import BookingForm from '../components/bookings/BookingForm';
import { extractList } from '../api/extractList';

const MyBookings = ({ createMode = false }) => {
  const [bookings, setBookings] = useState([]);
  const [resources, setResources] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showModal, setShowModal] = useState(createMode);
  const [formLoading, setFormLoading] = useState(false);
  const [formData, setFormData] = useState({
    resourceId: '',
    startTime: '',
    endTime: '',
    purpose: '',
    attendees: 1,
  });

  useEffect(() => {
    fetchBookings();
    fetchResources();
  }, []);

  const fetchBookings = async () => {
    setLoading(true);
    try {
      const response = await api.get('/bookings/my');
      setBookings(extractList(response.data));
    } catch (error) {
      const message =
          error.response?.data?.message ||
          error.response?.data ||
          'Failed to fetch bookings';

      toast.error(message);
    } finally {
      setLoading(false);
    }
  };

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
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setFormLoading(true);
    try {
      await api.post('/bookings', formData);
      toast.success('Booking created successfully');
      setShowModal(false);
      fetchBookings();
      setFormData({ resourceId: '', startTime: '', endTime: '', purpose: '', attendees: 1 });
    } catch (error) {

      const message =
          error.response?.data?.message ||
          error.response?.data ||
          'Failed to create booking';

      toast.error(message);
      
    } finally {
      setFormLoading(false);
    }
  };

  const handleCancel = async (id) => {
    if (!confirm('Are you sure you want to cancel this booking?')) return;
    try {
      await api.put(`/bookings/${id}/cancel`);
      toast.success('Booking cancelled');
      fetchBookings();
    } catch (error) {
      const message =
          error.response?.data?.message ||
          error.response?.data ||
          'Failed to cancel booking';

      toast.error(message);
    }
  };

  return (
    <div className="mx-auto w-full max-w-6xl px-4 py-10 sm:px-6 lg:px-10">
      <div className="mb-8 flex items-center justify-between">
        <h1 className="text-2xl font-bold sm:text-3xl">My bookings</h1>
        <button onClick={() => setShowModal(true)} className="btn btn-primary">
          <PlusIcon className="h-4 w-4" />
          New booking
        </button>
      </div>

      {loading ? (
        <LoadingSpinner />
      ) : bookings.length === 0 ? (
        <EmptyState message="No bookings yet. Reserve a resource to get started." />
      ) : (
        <div className="space-y-4">
          {bookings.map((booking) => (
            <BookingCard key={booking.id} booking={booking} onCancel={handleCancel} />
          ))}
        </div>
      )}

      <BookingForm
        isOpen={showModal}
        onClose={() => setShowModal(false)}
        onSubmit={handleSubmit}
        resources={resources}
        formData={formData}
        setFormData={setFormData}
        loading={formLoading}
      />
    </div>
  );
};

export default MyBookings;