import { useState } from 'react';
import api from '../api/axiosConfig';
import toast from 'react-hot-toast';

const AiAssistant = () => {
    const [message, setMessage] = useState('');
    const [loading, setLoading] = useState(false);
    const [reply, setReply] = useState(null);

    const send = async (e) => {
        e.preventDefault();
        if (!message.trim()) return;
        setLoading(true);
        try {
            const res = await api.post('/ai/assistant/messages', { message });
            setReply(res.data);
            toast.success('AI replied');
        } catch (err) {
            toast.error(err.response?.data?.message || 'AI request failed');
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className="mx-auto w-full max-w-3xl px-4 py-10 sm:px-6 lg:px-10">
            <div className="mb-6">
                <h1 className="text-2xl font-bold sm:text-3xl">AI assistant</h1>
                <p className="mt-1" style={{ color: 'var(--color-ink-muted)' }}>
                    Ask about bookings, resources, tickets, or campus policies.
                </p>
            </div>
            <form onSubmit={send} className="card flex gap-2">
                <input
                    className="input-field"
                    value={message}
                    onChange={(e) => setMessage(e.target.value)}
                    placeholder="e.g. Find a computer lab for 40 students next Monday"
                />
                <button className="btn btn-primary shrink-0" disabled={loading || !message.trim()}>
                    {loading ? 'Thinking…' : 'Send'}
                </button>
            </form>
            {reply && (
                <div className="card mt-4">
                    <p className="text-sm font-semibold">AI response</p>
                    <p className="mt-1 text-sm" style={{ color: 'var(--color-ink-muted)' }}>
                        Status: <span className="font-medium">{reply.status}</span>
                    </p>
                    <p className="mt-2 whitespace-pre-wrap text-sm">{reply.message}</p>
                    {reply.requiredFields?.length > 0 && (
                        <p className="mt-2 text-xs" style={{ color: 'var(--color-warning)' }}>
                            Missing: {reply.requiredFields.join(', ')}
                        </p>
                    )}
                    {reply.suggestions?.length > 0 && (
                        <pre className="mt-2 data-mono text-xs">{JSON.stringify(reply.suggestions, null, 2)}</pre>
                    )}
                </div>
            )}
        </div>
    );
};

export default AiAssistant;