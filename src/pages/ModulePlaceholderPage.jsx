import { FiLayers } from 'react-icons/fi';

export default function ModulePlaceholderPage({ title, description, stepLabel }) {
  return (
    <div>
      <div className="fc-page-header">
        <div>
          <h2 className="fc-page-title">{title}</h2>
          <p className="fc-page-desc">{description}</p>
        </div>
      </div>
      <div className="fc-card">
        <div className="fc-state-box">
          <div className="fc-state-icon">
            <FiLayers />
          </div>
          <p className="fc-state-title">{title} module ready for {stepLabel}</p>
          <p style={{ margin: 0, fontSize: 13 }}>
            Backend REST APIs and services are already wired. UI implementation is scheduled in {stepLabel}.
          </p>
        </div>
      </div>
    </div>
  );
}
