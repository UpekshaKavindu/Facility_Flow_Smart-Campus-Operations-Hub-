// Some backend endpoints return a plain array, others (like paginated
// Spring Data endpoints) return a Page object: { content: [...], totalElements, ... }
// This helper handles both shapes so the frontend doesn't break if that changes.
export const extractList = (data) => {
  if (Array.isArray(data)) return data;
  if (data && Array.isArray(data.content)) return data.content;
  return [];
};