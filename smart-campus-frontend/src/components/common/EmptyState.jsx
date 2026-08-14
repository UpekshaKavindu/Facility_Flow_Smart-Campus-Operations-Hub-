const EmptyState = ({ title, message, actionButton }) => {
  return (
    <div className="card flex flex-col items-center gap-2 py-14 text-center">
      {title && <p className="font-semibold">{title}</p>}
      <p style={{ color: 'var(--color-ink-muted)' }}>{message || 'No items found.'}</p>
      {actionButton && <div className="mt-2">{actionButton}</div>}
    </div>
  );
};

export default EmptyState;