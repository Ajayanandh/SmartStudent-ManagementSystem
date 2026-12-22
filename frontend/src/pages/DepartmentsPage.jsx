import { useEffect, useState } from 'react';
import { Plus, Trash2, AlertCircle, X } from 'lucide-react';
import { departmentService } from '../services/academicService';
import { extractApiError } from '../services/api';
import { useAuth } from '../context/AuthContext';

export default function DepartmentsPage() {
  const { primaryRole } = useAuth();
  const isAdmin = primaryRole === 'ADMIN';

  const [departments, setDepartments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [showModal, setShowModal] = useState(false);
  const [form, setForm] = useState({ code: '', name: '', headName: '', description: '' });

  const loadDepartments = async () => {
    setLoading(true);
    setError('');
    try {
      const res = await departmentService.list({ size: 50 });
      setDepartments(res.content || []);
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDepartments();
  }, []);

  const handleCreate = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await departmentService.create(form);
      setShowModal(false);
      setForm({ code: '', name: '', headName: '', description: '' });
      loadDepartments();
    } catch (err) {
      setError(extractApiError(err));
    }
  };

  const handleDelete = async (dept) => {
    if (!window.confirm(`Delete department ${dept.name}?`)) return;
    try {
      await departmentService.remove(dept.id);
      loadDepartments();
    } catch (err) {
      setError(extractApiError(err));
    }
  };

  return (
    <div className="space-y-5">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-xl font-bold text-slate-900">Departments</h1>
          <p className="text-xs text-slate-500">Academic departments stored in MySQL</p>
        </div>
        {isAdmin && (
          <button
            type="button"
            onClick={() => setShowModal(true)}
            className="inline-flex items-center gap-2 rounded-lg bg-blue-600 px-4 py-2 text-xs font-semibold text-white hover:bg-blue-700"
          >
            <Plus className="h-4 w-4" /> Add Department
          </button>
        )}
      </div>

      {error && (
        <div className="flex items-center gap-2 rounded-lg border border-red-200 bg-red-50 p-3 text-xs text-red-700">
          <AlertCircle className="h-4 w-4 shrink-0" /> <span>{error}</span>
        </div>
      )}

      {loading ? (
        <p className="text-xs text-slate-500">Loading departments...</p>
      ) : (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {departments.map((d) => (
            <div key={d.id} className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
              <div className="flex items-start justify-between">
                <div>
                  <span className="rounded bg-blue-50 px-2 py-0.5 text-[11px] font-bold text-blue-700">{d.code}</span>
                  <h3 className="mt-2 text-sm font-bold text-slate-900">{d.name}</h3>
                </div>
                {isAdmin && (
                  <button type="button" onClick={() => handleDelete(d)} className="rounded p-1 text-red-600 hover:bg-red-50">
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                )}
              </div>
              <p className="mt-2 text-xs text-slate-600">{d.description || 'No description provided.'}</p>
              {d.headName && <p className="mt-3 text-[11px] font-medium text-slate-500">Head: {d.headName}</p>}
            </div>
          ))}
        </div>
      )}

      {showModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl">
            <div className="flex items-center justify-between">
              <h2 className="text-base font-bold text-slate-900">Create Department</h2>
              <button type="button" onClick={() => setShowModal(false)}><X className="h-4 w-4 text-slate-400" /></button>
            </div>
            <form onSubmit={handleCreate} className="mt-4 space-y-3 text-xs">
              <input required placeholder="Code (e.g. CS)" value={form.code} onChange={(e) => setForm({ ...form, code: e.target.value })} className="w-full rounded-lg border border-slate-200 px-3 py-2" />
              <input required placeholder="Department Name" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} className="w-full rounded-lg border border-slate-200 px-3 py-2" />
              <input placeholder="Department Head" value={form.headName} onChange={(e) => setForm({ ...form, headName: e.target.value })} className="w-full rounded-lg border border-slate-200 px-3 py-2" />
              <textarea placeholder="Description" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} className="w-full rounded-lg border border-slate-200 px-3 py-2" rows={3} />
              <div className="flex justify-end gap-2">
                <button type="button" onClick={() => setShowModal(false)} className="rounded-lg border border-slate-200 px-4 py-2">Cancel</button>
                <button type="submit" className="rounded-lg bg-blue-600 px-4 py-2 font-semibold text-white">Create</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
