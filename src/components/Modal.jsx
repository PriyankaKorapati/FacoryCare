import { useEffect, useId, useRef } from 'react';
import { FiX } from 'react-icons/fi';

export default function Modal({
  open,
  onClose,
  title,
  size = 'md',
  footer,
  children,
}) {
  const dialogRef = useRef(null);
  const titleId = useId();

  useEffect(() => {
    const dialog = dialogRef.current;
    if (!dialog) return;

    if (open && !dialog.open) {
      dialog.showModal();
    } else if (!open && dialog.open) {
      dialog.close();
    }
  }, [open]);

  useEffect(() => {
    const dialog = dialogRef.current;
    if (!dialog) return undefined;

    const handleClose = () => {
      dialog.returnValue = '';
      onClose?.();
    };
    const handleCancel = (e) => {
      e.preventDefault();
      onClose?.();
    };

    dialog.addEventListener('close', handleClose);
    dialog.addEventListener('cancel', handleCancel);
    return () => {
      dialog.removeEventListener('close', handleClose);
      dialog.removeEventListener('cancel', handleCancel);
    };
  }, [onClose]);

  const sizeClass = size === 'sm' ? 'fc-dialog-sm' : size === 'lg' ? 'fc-dialog-lg' : '';

  return (
    <dialog
      ref={dialogRef}
      className={`fc-dialog ${sizeClass}`}
      aria-labelledby={titleId}
    >
      {open && (
        <div className="fc-dialog-inner">
          <div className="fc-dialog-header">
            <h1 id={titleId} className="fc-dialog-title">
              {title}
            </h1>
            <button
              type="button"
              className="fc-btn-icon"
              onClick={onClose}
              aria-label="Close dialog"
            >
              <FiX size={16} />
            </button>
          </div>
          <div className="fc-dialog-body">{children}</div>
          {footer && <div className="fc-dialog-footer">{footer}</div>}
        </div>
      )}
    </dialog>
  );
}
