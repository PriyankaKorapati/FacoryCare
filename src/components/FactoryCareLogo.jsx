export default function FactoryCareLogo({ compact = false, theme = 'dark' }) {
  const textColor = theme === 'dark' ? '#FFFFFF' : '#172B4D';
  const subColor = theme === 'dark' ? '#9FB3CC' : '#718096';

  return (
    <div style={{ display: 'flex', alignItems: 'center', gap: 10, minWidth: 0 }}>
      <svg
        width="32"
        height="32"
        viewBox="0 0 36 36"
        fill="none"
        xmlns="http://www.w3.org/2000/svg"
        aria-hidden="true"
        style={{ flexShrink: 0 }}
      >
        <rect width="36" height="36" rx="7" fill="#243B5A" />
        {/* Industrial precision gear */}
        <path
          d="M18 11.2a6.8 6.8 0 1 0 0 13.6 6.8 6.8 0 0 0 0-13.6Zm0 4.3a2.5 2.5 0 1 1 0 5 2.5 2.5 0 0 1 0-5Z"
          fill="#FFFFFF"
        />
        <path
          d="M16.4 6.5h3.2l.55 2.6a9.4 9.4 0 0 1 2.25.93l2.23-1.44 2.26 2.26-1.44 2.23c.39.7.7 1.46.93 2.25l2.62.55v3.2l-2.62.55a9.4 9.4 0 0 1-.93 2.25l1.44 2.23-2.26 2.26-2.23-1.44a9.4 9.4 0 0 1-2.25.93l-.55 2.6h-3.2l-.55-2.6a9.4 9.4 0 0 1-2.25-.93l-2.23 1.44-2.26-2.26 1.44-2.23a9.4 9.4 0 0 1-.93-2.25L7 19.6v-3.2l2.62-.55c.23-.79.54-1.55.93-2.25l-1.44-2.23 2.26-2.26 2.23 1.44c.7-.39 1.46-.7 2.25-.93l.55-2.6Z"
          stroke="#E58A27"
          strokeWidth="1.6"
          strokeLinejoin="round"
        />
        <circle cx="18" cy="18" r="2.6" fill="#E58A27" />
      </svg>
      {!compact && (
        <div style={{ display: 'flex', flexDirection: 'column', lineHeight: 1.15, minWidth: 0 }}>
          <span
            style={{
              fontSize: 15.5,
              fontWeight: 700,
              color: textColor,
              letterSpacing: '-0.01em',
            }}
          >
            Factory<span style={{ color: '#E58A27' }}>Care</span>
          </span>
          <span
            style={{
              fontSize: 10.2,
              color: subColor,
              letterSpacing: '0.02em',
              whiteSpace: 'nowrap',
            }}
          >
            Industrial Maintenance
          </span>
        </div>
      )}
    </div>
  );
}
