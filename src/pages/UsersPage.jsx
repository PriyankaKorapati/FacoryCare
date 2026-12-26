import { useCallback, useEffect, useState } from 'react';
import { FiEdit2, FiPlus, FiSearch, FiShield, FiTrash2 } from 'react-icons/fi';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { userService } from '../services';
import StatusBadge from '../components/StatusBadge';
import Modal from '../components/Modal';
import ConfirmDialog from '../components/ConfirmDialog';
import Pagination from '../components/Pagination';
import { EmptyState, ErrorState, LoadingState } from '../components/States';
import { cleanParams, extractApiError, formatDate, formatEnumLabel } from '../utils/formatters';

const ROLES = ['ADMIN', 'MANAGER', 'TECHNICIAN'];

const EMPTY_CREATE = {
  fullName: '',
  email: '',
  password: '',
  role: 'MANAGER',
  department: '',
  active: true,
  specialization: '',
  phone: '',
};

export default function UsersPage() {
  const { user: currentUser } = useAuth();
  const toast = useToast();

  const [items, setItems] = useState([]);
  const [pageMeta, setPageMeta] = useState({ page: 0, size: 10, totalElements: 0, totalPages: 0 });
  const [filters, setFilters] = useState({ search: '', role: '', active: '' });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // Create modal
  const [createOpen, setCreateOpen] = useState(false);
  const [createForm, setCreateForm] = useState(EMPTY_CREATE);
  const [createError, setCreateError] = useState('');
  const [creating, setCreating] = useState(false);

  // Edit modal
  const [editing, setEditing] = useState(null);
  const [editForm, setEditForm] = useState({ fullName: '', role: 'MANAGER', department: '', active: true });
  const [editError, setEditError] = useState('');
  const [saving, setSaving] = useState(false);

  // Delete confirm
  const [deleteTarget, setDeleteTarget] = useState(null);
  const [deleting, setDeleting] = useState(false);

  const loadUsers = useCallback(async (pageIndex = 0) => {
    setLoading(true);
    setError('');
    try {
      const data = await userService.list(cleanParams({ ...filters, page: pageIndex, size: 10 }));
      setItems(data.content || []);
      setPageMeta({
        page: data.page ?? pageIndex,
        size: data.size ?? 10,
        totalElements: data.totalElements ?? 0,
        totalPages: data.totalPages ?? 0,
      });
    } catch (err) {
      setError(extractApiError(err, 'Failed to load users.'));
    } finally {
      setLoading(false);
    }
  }, [filters]);

  useEffect(() => {
    const t = window.setTimeout(() => loadUsers(0), 200);
    return () => window.clearTimeout(t);
  }, [loadUsers]);

  const handleCreate = async (e) => {
    e.preventDefault();
    setCreateError('');
    if (!createForm.fullName.trim() || !createForm.email.trim() || createForm.password.length < 6) {
      setCreateError('Full name, email, and password (min 6 chars) are required.');
      return;
    }
    setCreating(true);
    try {
      await userService.create({
        ...createForm,
        fullName: createForm.fullName.trim(),
        email: createForm.email.trim().toLowerCase(),
        department: createForm.department.trim() || null,
        specialization: createForm.specialization.trim() || null,
        phone: createForm.phone.trim() || null,
      });
      toast.success('User account created.');
      setCreateOpen(false);
      setCreateForm(EMPTY_CREATE);
      loadUsers(0);
    } catch (err) {
      setCreateError(extractApiError(err, 'Failed to create user.'));
    } finally {
      setCreating(false);
    }
  };

  const openEdit = (u) => {
    setEditing(u);
    setEditError('');
    setEditForm({
      fullName: u.fullName || '',
      role: u.role,
      department: u.department || '',
      active: u.active,
    });
  };

  const handleUpdate = async (e) => {
    e.preventDefault();
    if (!editing) return;
    setEditError('');
    setSaving(true);
    try {
      await userService.update(editing.id, {
        fullName: editForm.fullName.trim(),
        role: editForm.role,
        department: editForm.department.trim() || null,
        active: Boolean(editForm.active),
      });
      toast.success('User updated successfully.');
      setEditing(null);
      loadUsers(pageMeta.page);
    } catch (err) {
      setEditError(extractApiError(err, 'Failed to update user.'));
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    try {
      await userService.remove(deleteTarget.id);
      toast.success(`User ${deleteTarget.email} deleted.`);
      setDeleteTarget(null);
      loadUsers(pageMeta.page);
    } catch (err) {
      toast.error(extractApiError(err, 'Unable to delete user.'));
    } finally {
      setDeleting(false);
    }
  };

  return (
    <div>
      <div className="fc-page-header">
        <div>
          <h2 className="fc-page-title">User Management</h2>
          <p className="fc-page-desc">
            Admin-only access control for FactoryCare accounts, role assignments, and status.
          </p>
        </div>
        <div className="fc-page-actions">
          <button type="button" className="fc-btn fc-btn-primary" onClick={() => { setCreateError(''); setCreateOpen(true); }}>
            <FiPlus size={15} /> Add User
          </button>
        </div>
      </div>

      <div className="fc-card">
        <search>
          <div className="fc-filter-bar">
            <div className="fc-search-input-wrap">
              <FiSearch className="fc-search-icon" size={14} aria-hidden="true" />
              <input
                type="search"
                className="fc-input"
                placeholder="Search name, email, department..."
                aria-label="Search users"
                value={filters.search}
                onChange={(e) => setFilters((f) => ({ ...f, search: e.target.value }))}
              />
            </div>
            <select className="fc-select fc-filter-select" aria-label="Filter by role" value={filters.role} onChange={(e) => setFilters((f) => ({ ...f, role: e.target.value }))}>
              <option value="">All Roles</option>
              {ROLES.map((r) => <option key={r} value={r}>{formatEnumLabel(r)}</option>)}
            </select>
            <select className="fc-select fc-filter-select" aria-label="Filter by status" value={filters.active} onChange={(e) => setFilters((f) => ({ ...f, active: e.target.value }))}>
              <option value="">All Status</option>
              <option value="true">Active</option>
              <option value="false">Inactive</option>
            </select>
          </div>
        </search>

        {loading ? (
          <LoadingState message="Loading users..." />
        ) : error ? (
          <ErrorState message={error} onRetry={() => loadUsers(pageMeta.page)} />
        ) : items.length === 0 ? (
          <EmptyState icon={<FiShield />} title="No users found" />
        ) : (
          <>
            <div className="fc-table-wrap">
              <table className="fc-table">
                <thead>
                  <tr>
                    <th>User</th>
                    <th>Role</th>
                    <th>Department</th>
                    <th>Status</th>
                    <th>Created</th>
                    <th style={{ textAlign: 'right' }}>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {items.map((u) => (
                    <tr key={u.id}>
                      <td>
                        <div style={{ fontWeight: 600, color: '#172B4D' }}>
                          {u.fullName}
                          {u.id === currentUser?.id && (
                            <span style={{ marginLeft: 6, fontSize: 11, color: '#718096' }}>(You)</span>
                          )}
                        </div>
                        <div style={{ fontSize: 11.5, color: '#718096' }}>{u.email}</div>
                      </td>
                      <td><StatusBadge value={u.role} /></td>
                      <td>{u.department || '—'}</td>
                      <td><StatusBadge value={u.active ? 'ACTIVE' : 'INACTIVE'} /></td>
                      <td style={{ whiteSpace: 'nowrap' }}>{formatDate(u.createdAt)}</td>
                      <td>
                        <div className="fc-actions-cell" style={{ justifyContent: 'flex-end' }}>
                          <button type="button" className="fc-btn-icon" title="Edit user" onClick={() => openEdit(u)}>
                            <FiEdit2 size={14} />
                          </button>
                          {u.id !== currentUser?.id && (
                            <button type="button" className="fc-btn-icon danger" title="Delete user" onClick={() => setDeleteTarget(u)}>
                              <FiTrash2 size={14} />
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <Pagination {...pageMeta} onPageChange={loadUsers} />
          </>
        )}
      </div>

      {/* Create User Modal */}
      <Modal
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        title="Add User Account"
        footer={
          <>
            <button type="button" className="fc-btn fc-btn-secondary" onClick={() => setCreateOpen(false)}>Cancel</button>
            <button type="submit" form="create-user-form" className="fc-btn fc-btn-primary" disabled={creating}>
              {creating ? 'Creating...' : 'Create User'}
            </button>
          </>
        }
      >
        <form id="create-user-form" onSubmit={handleCreate} noValidate>
          {createError && <div className="fc-alert fc-alert-danger" style={{ marginBottom: 14 }}>{createError}</div>}
          <div className="row g-3">
            <div className="col-md-6">
              <div className="fc-field">
                <label htmlFor="cu-name" className="fc-label">Full Name <span className="fc-req">*</span></label>
                <input id="cu-name" className="fc-input" value={createForm.fullName} onChange={(e) => setCreateForm((p) => ({ ...p, fullName: e.target.value }))} required />
              </div>
            </div>
            <div className="col-md-6">
              <div className="fc-field">
                <label htmlFor="cu-email" className="fc-label">Email <span className="fc-req">*</span></label>
                <input id="cu-email" type="email" className="fc-input" value={createForm.email} onChange={(e) => setCreateForm((p) => ({ ...p, email: e.target.value }))} required />
              </div>
            </div>
            <div className="col-md-6">
              <div className="fc-field">
                <label htmlFor="cu-pass" className="fc-label">Initial Password <span className="fc-req">*</span></label>
                <input id="cu-pass" type="password" className="fc-input" value={createForm.password} onChange={(e) => setCreateForm((p) => ({ ...p, password: e.target.value }))} required />
              </div>
            </div>
            <div className="col-md-6">
              <div className="fc-field">
                <label htmlFor="cu-role" className="fc-label">Role <span className="fc-req">*</span></label>
                <select id="cu-role" className="fc-select" value={createForm.role} onChange={(e) => setCreateForm((p) => ({ ...p, role: e.target.value }))}>
                  {ROLES.map((r) => <option key={r} value={r}>{formatEnumLabel(r)}</option>)}
                </select>
              </div>
            </div>
            <div className="col-12">
              <div className="fc-field">
                <label htmlFor="cu-dept" className="fc-label">Department</label>
                <input id="cu-dept" className="fc-input" value={createForm.department} onChange={(e) => setCreateForm((p) => ({ ...p, department: e.target.value }))} />
              </div>
            </div>
            {createForm.role === 'TECHNICIAN' && (
              <>
                <div className="col-md-6">
                  <div className="fc-field" style={{ marginBottom: 0 }}>
                    <label htmlFor="cu-spec" className="fc-label">Specialization</label>
                    <input id="cu-spec" className="fc-input" placeholder="e.g. Hydraulics" value={createForm.specialization} onChange={(e) => setCreateForm((p) => ({ ...p, specialization: e.target.value }))} />
                  </div>
                </div>
                <div className="col-md-6">
                  <div className="fc-field" style={{ marginBottom: 0 }}>
                    <label htmlFor="cu-phone" className="fc-label">Phone</label>
                    <input id="cu-phone" className="fc-input" value={createForm.phone} onChange={(e) => setCreateForm((p) => ({ ...p, phone: e.target.value }))} />
                  </div>
                </div>
              </>
            )}
          </div>
        </form>
      </Modal>

      {/* Edit User Modal */}
      <Modal
        open={Boolean(editing)}
        onClose={() => setEditing(null)}
        title={editing ? `Edit User – ${editing.email}` : 'Edit User'}
        footer={
          <>
            <button type="button" className="fc-btn fc-btn-secondary" onClick={() => setEditing(null)}>Cancel</button>
            <button type="submit" form="edit-user-form" className="fc-btn fc-btn-primary" disabled={saving}>
              {saving ? 'Saving...' : 'Save Changes'}
            </button>
          </>
        }
      >
        <form id="edit-user-form" onSubmit={handleUpdate}>
          {editError && <div className="fc-alert fc-alert-danger" style={{ marginBottom: 14 }}>{editError}</div>}
          <div className="fc-field">
            <label htmlFor="eu-name" className="fc-label">Full Name</label>
            <input id="eu-name" className="fc-input" value={editForm.fullName} onChange={(e) => setEditForm((p) => ({ ...p, fullName: e.target.value }))} required />
          </div>
          <div className="row g-3">
            <div className="col-md-6">
              <div className="fc-field">
                <label htmlFor="eu-role" className="fc-label">Role</label>
                <select id="eu-role" className="fc-select" value={editForm.role} onChange={(e) => setEditForm((p) => ({ ...p, role: e.target.value }))}>
                  {ROLES.map((r) => <option key={r} value={r}>{formatEnumLabel(r)}</option>)}
                </select>
              </div>
            </div>
            <div className="col-md-6">
              <div className="fc-field">
                <label htmlFor="eu-active" className="fc-label">Account Status</label>
                <select id="eu-active" className="fc-select" value={String(editForm.active)} onChange={(e) => setEditForm((p) => ({ ...p, active: e.target.value === 'true' }))}>
                  <option value="true">Active</option>
                  <option value="false">Inactive</option>
                </select>
              </div>
            </div>
          </div>
          <div className="fc-field" style={{ marginBottom: 0 }}>
            <label htmlFor="eu-dept" className="fc-label">Department</label>
            <input id="eu-dept" className="fc-input" value={editForm.department} onChange={(e) => setEditForm((p) => ({ ...p, department: e.target.value }))} />
          </div>
        </form>
      </Modal>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title="Delete User Account"
        message={`Permanently delete "${deleteTarget?.fullName}" (${deleteTarget?.email})?`}
        confirmLabel="Delete User"
        loading={deleting}
        onConfirm={handleDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  );
}
