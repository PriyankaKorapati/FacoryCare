import { Link } from 'react-router-dom';
import { FiShield } from 'react-icons/fi';

export default function UnauthorizedPage() {
  return (
    <div style={{ minHeight: '100vh', display: 'flex', alignItems: 'center', justifyContent: 'center', padding: 24 }}>
      <div className="fc-card" style={{ maxWidth: 420, width: '100%', textAlign: 'center', padding: 32 }}>
        <div style={{ fontSize: 32, color: '#D94848', marginBottom: 10 }}>
          <FiShield />
        </div>
        <h1 style={{ fontSize: 20, fontWeight: 700, color: '#172B4D', margin: '0 0 6px' }}>
          Access Denied (403)
        </h1>
        <p style={{ fontSize: 13.5, color: '#718096', margin: '0 0 18px' }}>
          You do not have permission to view this page with your current role.
        </p>
        <Link to="/dashboard" className="fc-btn fc-btn-primary">
          Return to Dashboard
        </Link>
      </div>
    </div>
  );
}
