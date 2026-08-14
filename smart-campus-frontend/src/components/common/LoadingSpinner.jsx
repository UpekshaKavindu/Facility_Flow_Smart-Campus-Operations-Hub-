const LoadingSpinner = () => {
  return (
    <div className="flex justify-center py-12">
      <div
        className="h-9 w-9 animate-spin rounded-full border-2"
        style={{ borderColor: 'var(--color-border)', borderTopColor: 'var(--color-primary)' }}
      />
    </div>
  );
};

export default LoadingSpinner;