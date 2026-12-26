import { useCallback, useEffect, useRef, useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import {
  FiActivity,
  FiAlertTriangle,
  FiBarChart2,
  FiBell,
  FiCalendar,
  FiCheckSquare,
  FiChevronDown,
  FiCpu,
  FiGrid,
  FiLogOut,
  FiMenu,
  FiSettings,
  FiShield,
  FiUsers,
  FiX,
} from 'react-icons/fi';
import FactoryCareLogo from '../components/FactoryCareLogo';
import { useAuth } from '../context/AuthContext';
import { notificationService } from '../services';
import { formatDateTime, formatEnumLabel, getInitials } from '../utils/formatters';

const ROUTE_META = [
  { path: '/dashboard', title: 'Dashboard', section: 'Operations overview' },
  { path: '/machines', title: 'Machines', section: 'Equipment registry & health' },
  { path: '/breakdowns', title: 'Breakdowns', section: 'Incident reporting & tracking' },
  { path: '/technicians', title: 'Technicians', section: 'Maintenance team directory' },
  { path: '/maintenance-tasks', title: 'Maintenance Tasks', section: 'Work order execution' },
  { path: '/preventive-maintenance', title: 'Preventive Maintenance', section: 'Scheduled inspections' },
  { path: '/reports', title: 'Reports & Analytics', section: 'Operational performance insights' },
  { path: '/users', title: 'User Management', section: 'Access control & accounts' },
  { path: '/settings', title: 'Settings', section: 'Profile & security' },
  { path: '/notifications', title: 'Notifications', section: 'System alerts & updates' },
];

const NAV_ITEMS = [
  { to: '/dashboard', label: 'Dashboard', icon: FiGrid, roles: ['ADMIN', 'MANAGER', 'TECHNICIAN'] },
  { to: '/machines', label: 'Machines', icon: FiCpu, roles: ['ADMIN', 'MANAGER', 'TECHNICIAN'] },
  { to: '/breakdowns', label: 'Breakdowns', icon: FiAlertTriangle, roles: ['ADMIN', 'MANAGER', 'TECHNICIAN'] },
  { to: '/technicians', label: 'Technicians', icon: FiUsers, roles: ['ADMIN', 'MANAGER'] },
  { to: '/maintenance-tasks', label: 'Maintenance Tasks', icon: FiCheckSquare, roles: ['ADMIN', 'MANAGER', 'TECHNICIAN'] },
  { to: '/preventive-maintenance', label: 'Preventive Maintenance', icon: FiCalendar, roles: ['ADMIN', 'MANAGER', 'TECHNICIAN'] },
  { to: '/reports', label: 'Reports', icon: FiBarChart2, roles: ['ADMIN', 'MANAGER'] },
  { to: '/users', label: 'User Management', icon: FiShield, roles: ['ADMIN'] },
  { to: '/settings', label: 'Settings', icon: FiSettings, roles: ['ADMIN', 'MANAGER', 'TECHNICIAN'] },
];

export default function AppLayout() {
  const { user, logout } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();

  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [notifOpen, setNotifOpen] = useState(false);
  const [profileOpen, setProfileOpen] = useState(false);
  const [unreadCount, setUnreadCount] = useState(0);
  const [notifications, setNotifications] = useState([]);
  const [loadingNotifs, setLoadingNotifs] = useState(false);

  const notifRef = useRef(null);
  const profileRef = useRef(null);

  const currentMeta =
    ROUTE_META.find((m) => location.pathname === m.path || location.pathname.startsWith(`${m.path}/`)) ||
    ROUTE_META[0];

  const loadUnreadCount = useCallback(async () => {
    try {
      const count = await notificationService.unreadCount();
      setUnreadCount(Number(count) || 0);
    } catch {
      // Keep topbar resilient if backend is temporarily unreachable
    }
  }, []);

  useEffect(() => {
    loadUnreadCount();
    const timer = window.setInterval(loadUnreadCount, 60000);
    return () => window.clearInterval(timer);
  }, [loadUnreadCount]);

  useEffect(() => {
    setSidebarOpen(false);
    setNotifOpen(false);
    setProfileOpen(false);
  }, [location.pathname]);

  useEffect(() => {
    const handleOutside = (e) => {
      if (notifRef.current && !notifRef.current.contains(e.target)) {
        setNotifOpen(false);
      }
      if (profileRef.current && !profileRef.current.contains(e.target)) {
        setProfileOpen(false);
      }
    };
    document.addEventListener('mousedown', handleOutside);
    return () => document.removeEventListener('mousedown', handleOutside);
  }, []);

  const toggleNotifications = async () => {
    const next = !notifOpen;
    setNotifOpen(next);
    setProfileOpen(false);
    if (next) {
      setLoadingNotifs(true);
      try {
        const list = await notificationService.list(false);
        setNotifications(list.slice(0, 8));
        setUnreadCount(list.filter((n) => !n.read).length);
      } catch {
        setNotifications([]);
      } finally {
        setLoadingNotifs(false);
      }
    }
  };

  const handleMarkRead = async (item) => {
    if (!item.read) {
      try {
        await notificationService.markRead(item.id);
        setNotifications((prev) => prev.map((n) => (n.id === item.id ? { ...n, read: true } : n)));
        setUnreadCount((c) => Math.max(0, c - 1));
      } catch {
        // ignore transient errors
      }
    }
    setNotifOpen(false);
    if (item.referenceType === 'BREAKDOWN') navigate('/breakdowns');
    else if (item.referenceType === 'TASK') navigate('/maintenance-tasks');
    else if (item.referenceType === 'PREVENTIVE') navigate('/preventive-maintenance');
  };

  const handleMarkAllRead = async () => {
    try {
      await notificationService.markAllRead();
      setNotifications((prev) => prev.map((n) => ({ ...n, read: true })));
      setUnreadCount(0);
    } catch {
      // ignore transient errors
    }
  };

  const handleLogout = () => {
    logout();
    navigate('/login', { replace: true });
  };

  const visibleNav = NAV_ITEMS.filter((item) => item.roles.includes(user?.role));

  return (
    <div className="fc-shell">
      <div
        className={`fc-sidebar-backdrop ${sidebarOpen ? 'open' : ''}`}
        onClick={() => setSidebarOpen(false)}
        aria-hidden="true"
      />

      <aside className={`fc-sidebar ${sidebarOpen ? 'open' : ''}`} aria-label="Primary navigation">
        <div className="fc-sidebar-brand">
          <FactoryCareLogo />
          <button
            type="button"
            className="fc-menu-toggle"
            onClick={() => setSidebarOpen(false)}
            aria-label="Close navigation menu"
            style={{
              marginLeft: 'auto',
              background: 'transparent',
              borderColor: 'rgba(255,255,255,0.2)',
              color: '#FFFFFF',
            }}
          >
            <FiX size={16} />
          </button>
        </div>

        <nav className="fc-sidebar-nav">
          <div className="fc-nav-section-label">Menu</div>
          {visibleNav.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink
                key={item.to}
                to={item.to}
                className={({ isActive }) => `fc-nav-link ${isActive ? 'active' : ''}`}
              >
                <Icon className="fc-nav-icon" aria-hidden="true" />
                <span>{item.label}</span>
              </NavLink>
            );
          })}
        </nav>

        <div className="fc-sidebar-footer">
          <button type="button" className="fc-nav-link" onClick={handleLogout}>
            <FiLogOut className="fc-nav-icon" aria-hidden="true" />
            <span>Logout</span>
          </button>
        </div>
      </aside>

      <div className="fc-main">
        <header className="fc-topbar">
          <div className="fc-topbar-left">
            <button
              type="button"
              className="fc-menu-toggle"
              onClick={() => setSidebarOpen(true)}
              aria-label="Open navigation menu"
            >
              <FiMenu size={18} />
            </button>
            <div className="fc-breadcrumb">
              <h1 className="fc-topbar-title">{currentMeta.title}</h1>
              <span className="fc-topbar-sub">FactoryCare &rsaquo; {currentMeta.section}</span>
            </div>
          </div>

          <div className="fc-topbar-right">
            <div className="fc-dropdown-wrap" ref={notifRef}>
              <button
                type="button"
                className="fc-icon-btn"
                onClick={toggleNotifications}
                aria-label="Notifications"
                aria-expanded={notifOpen}
              >
                <FiBell size={17} />
                {unreadCount > 0 && (
                  <span className="fc-notif-badge" aria-label={`${unreadCount} unread notifications`}>
                    {unreadCount > 99 ? '99+' : unreadCount}
                  </span>
                )}
              </button>

              {notifOpen && (
                <div className="fc-dropdown-panel" role="region" aria-label="Recent notifications">
                  <div className="fc-dropdown-header">
                    <span>Notifications</span>
                    {unreadCount > 0 && (
                      <button
                        type="button"
                        className="fc-btn fc-btn-ghost fc-btn-sm"
                        onClick={handleMarkAllRead}
                      >
                        Mark all read
                      </button>
                    )}
                  </div>
                  <div className="fc-dropdown-body">
                    {loadingNotifs ? (
                      <div style={{ padding: 20, textAlign: 'center', fontSize: 12.5, color: '#718096' }}>
                        Loading alerts...
                      </div>
                    ) : notifications.length === 0 ? (
                      <div style={{ padding: 20, textAlign: 'center', fontSize: 12.5, color: '#718096' }}>
                        No notifications yet.
                      </div>
                    ) : (
                      notifications.map((n) => (
                        <button
                          key={n.id}
                          type="button"
                          className={`fc-notif-item ${!n.read ? 'unread' : ''}`}
                          onClick={() => handleMarkRead(n)}
                        >
                          <div className="fc-notif-title">{n.title}</div>
                          <div className="fc-notif-msg">{n.message}</div>
                          <div className="fc-notif-time">{formatDateTime(n.createdAt)}</div>
                        </button>
                      ))
                    )}
                  </div>
                  <div style={{ padding: '8px 14px', borderTop: '1px solid #E3E8EF', textAlign: 'center' }}>
                    <button
                      type="button"
                      className="fc-btn fc-btn-ghost fc-btn-sm"
                      onClick={() => {
                        setNotifOpen(false);
                        navigate('/notifications');
                      }}
                    >
                      <FiActivity size={13} /> View all notifications
                    </button>
                  </div>
                </div>
              )}
            </div>

            <div className="fc-dropdown-wrap" ref={profileRef}>
              <button
                type="button"
                className="fc-profile-trigger"
                onClick={() => {
                  setProfileOpen((o) => !o);
                  setNotifOpen(false);
                }}
                aria-expanded={profileOpen}
              >
                <span className="fc-avatar" aria-hidden="true">
                  {getInitials(user?.fullName)}
                </span>
                <span className="fc-profile-meta">
                  <span className="fc-profile-name">{user?.fullName || 'User'}</span>
                  <span className="fc-profile-role">{formatEnumLabel(user?.role)}</span>
                </span>
                <FiChevronDown size={14} color="#718096" aria-hidden="true" />
              </button>

              {profileOpen && (
                <div className="fc-dropdown-panel narrow">
                  <div style={{ padding: '10px 14px', borderBottom: '1px solid #E3E8EF' }}>
                    <div style={{ fontSize: 12.5, fontWeight: 600, color: '#172B4D' }}>
                      {user?.fullName}
                    </div>
                    <div style={{ fontSize: 11.5, color: '#718096', wordBreak: 'break-all' }}>
                      {user?.email}
                    </div>
                  </div>
                  <button
                    type="button"
                    className="fc-dropdown-item"
                    onClick={() => navigate('/settings')}
                  >
                    <FiSettings size={14} /> Account Settings
                  </button>
                  <button
                    type="button"
                    className="fc-dropdown-item danger"
                    onClick={handleLogout}
                  >
                    <FiLogOut size={14} /> Logout
                  </button>
                </div>
              )}
            </div>
          </div>
        </header>

        <main className="fc-content">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
