/* eslint-disable react-hooks/exhaustive-deps */
/* eslint-disable no-unused-vars */
/* eslint-disable react-hooks/immutability */
import { useState, useEffect } from 'react';
import api from '../api/axiosConfig';
import toast from 'react-hot-toast';
import LoadingSpinner from '../components/common/LoadingSpinner';
import EmptyState from '../components/common/EmptyState';
import { extractList } from '../api/extractList';
import useNames from '../hooks/useNames';

const statusBadge = {
  PENDING: 'badge-warning',
  APPROVED: 'badge-success',
  REJECTED: 'badge-danger',
  CANCELLED: 'badge-neutral',
};

const AdminBookings = () => {
  const [bookings, setBookings] = useState([]);
  const [loading, setLoading] = useState(true);
  const [statusFilter, setStatusFilter] = useState('');
  const [rejectingId, setRejectingId] = useState(null);
  const [reason, setReason] = useState('');
  const { userName, resourceName } = useNames();

  useEffect(() => {
    fetchBookings();
  }, [statusFilter]);

  const fetchBookings = async () => {
    setLoading(true);
    try {
      const params = statusFilter ? `?status=${statusFilter}` : '';
      const response = await api.get(`/bookings${params}`);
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

  const handleApprove = async (id) => {
    try {
      await api.put(`/bookings/${id}/approve`);
      toast.success('Booking approved');
      fetchBookings();
    } catch (error) {
      const message =
          error.response?.data?.message ||
          error.response?.data ||
          'Failed to approve bookings';

      toast.error(message);
    }
  };

  const submitReject = async (id) => {
    if (!reason.trim()) {
      toast.error('Please provide a rejection reason');
      return;
    }
    try {
      await api.put(`/bookings/${id}/reject`, null, { params: { reason } });
      toast.success('Booking rejected');
      setRejectingId(null);
      setReason('');
      fetchBookings();
    } catch (error) {
      const message =
          error.response?.data?.message ||
          error.response?.data ||
          'Failed to reject booking';
      toast.error(message);
    }
  };

  return (
      <div className="mx-auto w-full max-w-6xl px-4 py-10 sm:px-6 lg:px-10">
        <div className="mb-8 flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h1 className="text-2xl font-bold sm:text-3xl">Booking requests</h1>
            <p className="mt-1" style={{ color: 'var(--color-ink-muted)' }}>
              Review, approve, or reject resource bookings
            </p>
          </div>
          <select
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
              className="input-field sm:w-48"
          >
            <option value="">All statuses</option>
            <option value="PENDING">Pending</option>
            <option value="APPROVED">Approved</option>
            <option value="REJECTED">Rejected</option>
            <option value="CANCELLED">Cancelled</option>
          </select>
        </div>

        {loading ? (
            <LoadingSpinner />
        ) : bookings.length === 0 ? (
            <EmptyState message="No bookings match this filter." />
        ) : (
            <div className="space-y-4">
              {bookings.map((b) => (
                  <div key={b.id} className="card">
                    <div className="flex flex-col items-start justify-between gap-4 sm:flex-row sm:items-center">
                      <div>
                        <h3 className="text-lg font-semibold">{b.purpose}</h3>
                        <p className="text-sm" style={{ color: 'var(--color-ink-muted)' }}>
                          Resource: <span className="font-medium">{resourceName(b.resourceId)}</span> • Requested by{' '}
                          <span className="font-medium">{userName(b.userId)}</span>
                        </p>
                        <p className="text-sm" style={{ color: 'var(--color-ink-muted)' }}>
                          {new Date(b.startTime).toLocaleString()} – {new Date(b.endTime).toLocaleString()}
                        </p>
                        <p className="text-sm" style={{ color: 'var(--color-ink-muted)' }}>
                          {b.attendees} attendee{b.attendees === 1 ? '' : 's'}
                        </p>
                      </div>
                      <span className={`badge ${statusBadge[b.status] || 'badge-neutral'}`}>{b.status}</span>
                    </div>

                    {b.status === 'PENDING' && (
                        <div className="mt-4 border-t pt-4" style={{ borderColor: 'var(--color-border)' }}>
                          {rejectingId === b.id ? (
                              <div className="flex flex-col gap-3 sm:flex-row">
                                <input
                                    type="text"
                                    value={reason}
                                    onChange={(e) => setReason(e.target.value)}
                                    className="input-field"
                                    placeholder="Reason for rejection"
                                />
                                <div className="flex gap-2">
                                  <button onClick={() => submitReject(b.id)} className="btn btn-danger">Confirm</button>
                                  <button onClick={() => { setRejectingId(null); setReason(''); }} className="btn btn-secondary">
                                    Cancel
                                  </button>
                                </div>
                              </div>
                          ) : (
                              <div className="flex gap-3">
                                <button onClick={() => handleApprove(b.id)} className="btn btn-primary">Approve</button>
                                <button onClick={() => setRejectingId(b.id)} className="btn btn-danger">Reject</button>
                              </div>
                          )}
                        </div>
                    )}

                    {b.rejectionReason && (
                        <p className="mt-3 text-sm" style={{ color: 'var(--color-danger)' }}>
                          Reason: {b.rejectionReason}
                        </p>
                    )}
                  </div>
              ))}
            </div>
        )}
      </div>
  );
};

export default AdminBookings;