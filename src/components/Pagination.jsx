import { FiChevronLeft, FiChevronRight } from 'react-icons/fi';

export default function Pagination({ page, size, totalElements, totalPages, onPageChange }) {
  if (totalElements === 0) return null;

  const start = page * size + 1;
  const end = Math.min((page + 1) * size, totalElements);

  return (
    <div className="fc-pagination">
      <span>
        Showing <strong>{start}</strong>–<strong>{end}</strong> of <strong>{totalElements}</strong> records
      </span>
      <div className="fc-pagination-controls">
        <button
          type="button"
          className="fc-btn fc-btn-secondary fc-btn-sm"
          disabled={page <= 0}
          onClick={() => onPageChange(page - 1)}
          aria-label="Previous page"
        >
          <FiChevronLeft size={14} /> Previous
        </button>
        <span style={{ padding: '0 6px', fontSize: 12.5 }}>
          Page {page + 1} of {Math.max(totalPages, 1)}
        </span>
        <button
          type="button"
          className="fc-btn fc-btn-secondary fc-btn-sm"
          disabled={page + 1 >= totalPages}
          onClick={() => onPageChange(page + 1)}
          aria-label="Next page"
        >
          Next <FiChevronRight size={14} />
        </button>
      </div>
    </div>
  );
}
