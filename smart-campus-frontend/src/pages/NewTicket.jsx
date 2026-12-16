/* eslint-disable no-unused-vars */
/* eslint-disable react-hooks/immutability */
import { useState, useEffect } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import api from '../api/axiosConfig';
import { extractList } from '../api/extractList';
import toast from 'react-hot-toast';
import {
  ArrowLeftIcon,
  PaperClipIcon,
  XMarkIcon,
} from '@heroicons/react/24/outline';

const NewTicket = () => {
  const navigate = useNavigate();

  const [loading, setLoading] = useState(false);
  const [files, setFiles] = useState([]);
  const [resources, setResources] = useState([]);

  const [formData, setFormData] = useState({
    resourceId: '',
    category: '',
    description: '',
    priority: 'LOW',
    contactDetails: '',
  });

  useEffect(() => {
    fetchResources();
  }, []);

  const fetchResources = async () => {
    try {
      const response = await api.get('/resources');
      setResources(extractList(response.data));
    } catch (error) {
      const message =
          error.response?.data?.message ||
          error.response?.data ||
          'Failed to load resources';

      toast.error(message);
    }
  };

  const handleChange = (e) => {
    setFormData({
      ...formData,
      [e.target.name]: e.target.value,
    });
  };

  const handleFileChange = (e) => {
    setFiles([...files, ...Array.from(e.target.files)]);
    e.target.value = '';
  };

  const removeFile = (index) => {
    setFiles(files.filter((_, i) => i !== index));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setLoading(true);

    try {
      const payload = new FormData();

      payload.append(
        'ticket',
        new Blob([JSON.stringify(formData)], {
          type: 'application/json',
        })
      );

      files.forEach((file) => {
        payload.append('files', file);
      });

      await api.post('/tickets', payload);

      toast.success('Ticket submitted successfully');

      navigate('/my-tickets');
    } catch (error) {
      toast.error(
        error.response?.data?.message ||
          error.response?.data ||
          'Failed to submit ticket'
      );
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="mx-auto w-full max-w-2xl px-4 py-10 sm:px-6 lg:px-10">
      <Link
        to="/my-tickets"
        className="mb-6 inline-flex items-center gap-1.5 text-sm font-medium"
        style={{ color: 'var(--color-ink-muted)' }}
      >
        <ArrowLeftIcon className="h-4 w-4" />
        Back to my tickets
      </Link>

      <div className="mb-8">
        <h1 className="text-2xl font-bold sm:text-3xl">
          Report an issue
        </h1>

        <p
          className="mt-1"
          style={{ color: 'var(--color-ink-muted)' }}
        >
          Let facilities know what needs attention
        </p>
      </div>

      <div className="card">
        <form onSubmit={handleSubmit} className="space-y-4">

          <div>
            <label className="label">
              Category
            </label>

            <input
              type="text"
              name="category"
              value={formData.category}
              onChange={handleChange}
              className="input-field"
              placeholder="e.g. Electrical, Plumbing, IT"
              required
            />
          </div>

          <div>
            <label className="label">
              Related Resource (Optional)
            </label>

            <select
              name="resourceId"
              value={formData.resourceId}
              onChange={handleChange}
              className="input-field"
            >
              <option value="">
                Select a resource
              </option>

              {resources.map((resource) => (
                <option
                  key={resource.id}
                  value={resource.id}
                >
                  {resource.name} ({resource.type})
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="label">
              Description
            </label>

            <textarea
              name="description"
              value={formData.description}
              onChange={handleChange}
              className="input-field"
              rows={5}
              placeholder="Describe the issue in detail"
              required
            />
          </div>

          <div>
            <label className="label">
              Priority
            </label>

            <select
              name="priority"
              value={formData.priority}
              onChange={handleChange}
              className="input-field"
            >
              <option value="LOW">Low</option>
              <option value="MEDIUM">Medium</option>
              <option value="HIGH">High</option>
            </select>
          </div>

          <div>
            <label className="label">
              Contact details
            </label>

            <input
              type="text"
              name="contactDetails"
              value={formData.contactDetails}
              onChange={handleChange}
              className="input-field"
              placeholder="Phone number or alternate email"
            />
          </div>

          <div>
            <label className="label">
              Attachments (optional)
            </label>

            <label
              className="flex cursor-pointer items-center justify-center gap-2 rounded-lg border border-dashed py-4 text-sm font-medium transition-colors duration-150"
              style={{
                borderColor: 'var(--color-border-strong)',
                color: 'var(--color-ink-muted)',
              }}
            >
              <PaperClipIcon className="h-4 w-4" />

              Attach photos or files

              <input
                type="file"
                multiple
                onChange={handleFileChange}
                className="hidden"
              />
            </label>

            {files.length > 0 && (
              <ul className="mt-3 space-y-2">
                {files.map((file, index) => (
                  <li
                    key={index}
                    className="flex items-center justify-between rounded-lg px-3 py-2 text-sm"
                    style={{
                      background: 'var(--color-bg)',
                      border: '1px solid var(--color-border)',
                    }}
                  >
                    <span className="truncate">
                      {file.name}
                    </span>

                    <button
                      type="button"
                      onClick={() => removeFile(index)}
                      className="shrink-0 p-1"
                    >
                      <XMarkIcon
                        className="h-4 w-4"
                        style={{
                          color: 'var(--color-ink-faint)',
                        }}
                      />
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </div>

          <button
            type="submit"
            disabled={loading}
            className="btn btn-primary w-full py-3 text-base"
          >
            {loading
              ? 'Submitting...'
              : 'Submit ticket'}
          </button>

        </form>
      </div>
    </div>
  );
};

export default NewTicket;