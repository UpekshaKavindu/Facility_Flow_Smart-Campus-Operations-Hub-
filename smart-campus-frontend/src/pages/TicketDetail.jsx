/* eslint-disable react-hooks/exhaustive-deps */
/* eslint-disable react-hooks/immutability */
/* eslint-disable no-unused-vars */
import { useState, useEffect } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import api from '../api/axiosConfig';
import toast from 'react-hot-toast';
import { useAuth } from '../context/AuthContext';
import LoadingSpinner from '../components/common/LoadingSpinner';
import useNames from '../hooks/useNames';
import { ArrowLeftIcon, PaperClipIcon, TrashIcon } from '@heroicons/react/24/outline';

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

const TicketDetail = () => {
  const { id } = useParams();
  const navigate = useNavigate();
  const { user, hasRole } = useAuth();
  const { userName, resourceName, technicians, loading: namesLoading } = useNames();
  const [ticket, setTicket] = useState(null);
  const [comments, setComments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [comment, setComment] = useState('');
  const [posting, setPosting] = useState(false);
  const [statusSaving, setStatusSaving] = useState(false);
  const [assignId, setAssignId] = useState('');
  const [assigning, setAssigning] = useState(false);

  const canManage = hasRole('ROLE_TECHNICIAN') || hasRole('ROLE_ADMIN');
  const isAdmin = hasRole('ROLE_ADMIN');

  useEffect(() => {
    fetchTicket();
    fetchComments();
  }, [id]);

  const fetchTicket = async () => {
    try {
      const response = await api.get(`/tickets/${id}`);
      setTicket(response.data);
    } catch (error) {
      const message =
          error.response?.data?.message ||
          error.response?.data ||
          'Failed to load tickets';
      toast.error(message);
      navigate('/my-tickets');
    } finally {
      setLoading(false);
    }
  };

  const fetchComments = async () => {
    try {
      const response = await api.get(`/tickets/${id}/comments`);
      setComments(response.data || []);
    } catch (error) {
      const message =
          error.response?.data?.message ||
          error.response?.data ||
          'Failed to load comments';

      toast.error(message);
    }
  };

  const handleStatusChange = async (newStatus) => {
    setStatusSaving(true);
    try {
      await api.put(
          `/tickets/${id}/status`,
          null,
          {
            params: {
              status: newStatus
            }
          }
      );
      toast.success('Status updated');
      fetchTicket();
    } catch (error) {
      const message =
          error.response?.data?.message ||
          error.response?.data ||
          'Failed to update status';

      toast.error(message);
    } finally {
      setStatusSaving(false);
    }
  };

  const handleAssign = async (e) => {
    e.preventDefault();
    if (!assignId) return;
    setAssigning(true);
    try {
      await api.put(
          `/tickets/${id}/assign`,
          null,
          {
            params: {
              technicianId: assignId
            }
          }
      );
      toast.success('Ticket assigned');
      setAssignId('');
      fetchTicket();
    } catch (error) {
      const message =
          error.response?.data?.message ||
          error.response?.data ||
          'Failed to assign ticket';

      toast.error(message);
    } finally {
      setAssigning(false);
    }
  };

  const handleAddComment = async (e) => {
    e.preventDefault();
    if (!comment.trim()) return;
    setPosting(true);
    try {
      await api.post(`/tickets/${id}/comments`, { content: comment });
      setComment('');
      fetchComments();
    } catch (error) {
      const message =
          error.response?.data?.message ||
          error.response?.data ||
          'Failed to add comment';

      toast.error(message);
    } finally {
      setPosting(false);
    }
  };

  const handleDeleteComment = async (commentId) => {
    if (!confirm('Delete this comment?')) return;
    try {
      await api.delete(`/tickets/comments/${commentId}`);
      fetchComments();
    } catch (error) {
      const message =
          error.response?.data?.message ||
          error.response?.data ||
          'Failed to delete comment';

      toast.error(message);
    }
  };

  if (loading) {
    return (
        <div className="mx-auto w-full max-w-3xl px-4 py-10 sm:px-6 lg:px-10">
          <LoadingSpinner />
        </div>
    );
  }

  if (!ticket) return null;

  return (
      <div className="mx-auto w-full max-w-3xl px-4 py-10 sm:px-6 lg:px-10">
        <Link
            to="/my-tickets"
            className="mb-6 inline-flex items-center gap-1.5 text-sm font-medium"
            style={{ color: 'var(--color-ink-muted)' }}
        >
          <ArrowLeftIcon className="h-4 w-4" />
          Back to my tickets
        </Link>

        <div className="card mb-6">
          <div className="flex flex-col items-start justify-between gap-4 sm:flex-row sm:items-center">
            <div>
              <h1 className="text-2xl font-bold">{ticket.category}</h1>
            </div>
            <div className="flex items-center gap-2">
            <span className="text-xs font-semibold" style={{ color: priorityColor[ticket.priority] || 'var(--color-ink-muted)' }}>
              {ticket.priority} priority
            </span>
              <span className={`badge ${statusBadge[ticket.status] || 'badge-neutral'}`}>{ticket.status}</span>
            </div>
          </div>

          <p className="mt-4 whitespace-pre-wrap text-sm" style={{ color: 'var(--color-ink)' }}>
            {ticket.description}
          </p>

          <div className="mt-5 grid grid-cols-1 gap-3 border-t pt-4 text-sm sm:grid-cols-2" style={{ borderColor: 'var(--color-border)' }}>
            <div>
              <span style={{ color: 'var(--color-ink-faint)' }}>Reported by</span>
              <p className="font-medium">{ticket.userName || userName(ticket.userId)}</p>
            </div>
            <div>
              <span style={{ color: 'var(--color-ink-faint)' }}>Assigned to</span>
              <p className="font-medium">{ticket.assignedToName || (ticket.assignedToId ? userName(ticket.assignedToId) : 'Unassigned')}</p>
            </div>
            {ticket.resourceId && (
                <div>
                  <span style={{ color: 'var(--color-ink-faint)' }}>Resource</span>
                  <p className="font-medium">{resourceName(ticket.resourceId)}</p>
                </div>
            )}
            {ticket.contactDetails && (
                <div>
                  <span style={{ color: 'var(--color-ink-faint)' }}>Contact</span>
                  <p className="font-medium">{ticket.contactDetails}</p>
                </div>
            )}
            <div>
              <span style={{ color: 'var(--color-ink-faint)' }}>Created</span>
              <p className="font-medium">{new Date(ticket.createdAt).toLocaleString()}</p>
            </div>
            <div>
              <span style={{ color: 'var(--color-ink-faint)' }}>Last updated</span>
              <p className="font-medium">{new Date(ticket.updatedAt).toLocaleString()}</p>
            </div>
          </div>

          {ticket.attachments && ticket.attachments.length > 0 && (
              <div className="mt-5 border-t pt-4" style={{ borderColor: 'var(--color-border)' }}>
                <p className="mb-2 text-xs font-semibold uppercase tracking-wider" style={{ color: 'var(--color-ink-faint)' }}>
                  Attachments
                </p>
                <div className="flex flex-wrap gap-2">
                  {ticket.attachments.map((att) => (
                      <a
                          key={att.id}
                          href={att.filePath}
                          target="_blank"
                          rel="noreferrer"
                          className="flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-sm font-medium transition-colors duration-150"
                          style={{ background: 'var(--color-bg)', border: '1px solid var(--color-border)' }}
                      >
                        <PaperClipIcon className="h-3.5 w-3.5" />
                        {att.fileName}
                      </a>
                  ))}
                </div>
              </div>
          )}

          {canManage && (
              <div className="mt-5 flex flex-wrap items-center gap-3 border-t pt-4" style={{ borderColor: 'var(--color-border)' }}>
                <label className="text-sm font-medium" style={{ color: 'var(--color-ink-muted)' }}>
                  Update status
                </label>
                <select
                    value={ticket.status}
                    onChange={(e) => handleStatusChange(e.target.value)}
                    disabled={statusSaving}
                    className="input-field max-w-[10rem]"
                >
                  <option value="OPEN">Open</option>
                  <option value="IN_PROGRESS">In progress</option>
                  <option value="RESOLVED">Resolved</option>
                  <option value="CLOSED">Closed</option>
                  <option value="REJECTED">Rejected</option>
                </select>
              </div>
          )}

          {isAdmin && (
              <form onSubmit={handleAssign} className="mt-4 flex flex-wrap items-center gap-3 border-t pt-4" style={{ borderColor: 'var(--color-border)' }}>
                <label className="text-sm font-medium" style={{ color: 'var(--color-ink-muted)' }}>
                  Assign to technician
                </label>
                <select
                    value={assignId}
                    onChange={(e) => setAssignId(e.target.value)}
                    disabled={namesLoading}
                    className="input-field max-w-[14rem]"
                >
                  <option value="">
                    {namesLoading
                        ? 'Loading technicians…'
                        : technicians.length === 0
                            ? 'No technicians found'
                            : 'Select a technician'}
                  </option>
                  {technicians.map((t) => (
                      <option key={t.id} value={t.id}>{t.name}</option>
                  ))}
                </select>
                <button type="submit" disabled={assigning || !assignId} className="btn btn-secondary text-sm">
                  {assigning ? 'Assigning…' : 'Assign'}
                </button>
              </form>
          )}
        </div>

        <div className="card">
          <h2 className="mb-4 text-lg font-semibold">Comments</h2>

          {comments.length === 0 && (
              <p className="text-sm" style={{ color: 'var(--color-ink-muted)' }}>
                No comments yet.
              </p>
          )}

          <div className="space-y-4">
            {comments.map((c) => (
                <div key={c.id} className="status-rail" style={{ '--rail-color': 'var(--color-border-strong)' }}>
                  <div className="flex items-start justify-between gap-2">
                    <div>
                      <p className="text-sm font-semibold">{c.userName || userName(c.userId)}</p>
                      <p className="mt-0.5 text-sm">{c.content}</p>
                      <p className="mt-1 text-xs" style={{ color: 'var(--color-ink-faint)' }}>
                        {new Date(c.createdAt).toLocaleString()}
                      </p>
                    </div>
                    {(c.userId === user?.id || isAdmin) && (
                        <button onClick={() => handleDeleteComment(c.id)} className="shrink-0 p-1">
                          <TrashIcon className="h-4 w-4" style={{ color: 'var(--color-ink-faint)' }} />
                        </button>
                    )}
                  </div>
                </div>
            ))}
          </div>

          <form onSubmit={handleAddComment} className="mt-5 flex gap-2 border-t pt-4" style={{ borderColor: 'var(--color-border)' }}>
            <input
                type="text"
                value={comment}
                onChange={(e) => setComment(e.target.value)}
                className="input-field"
                placeholder="Add a comment…"
            />
            <button type="submit" disabled={posting || !comment.trim()} className="btn btn-primary shrink-0">
              {posting ? 'Posting…' : 'Post'}
            </button>
          </form>
        </div>
      </div>
  );
};

export default TicketDetail;