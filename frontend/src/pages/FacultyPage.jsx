import { useCallback, useEffect, useState } from 'react';
import { Plus, Search, AlertCircle, X } from 'lucide-react';
import { facultyService } from '../services/facultyService';
import { departmentService } from '../services/academicService';
import { extractApiError } from '../services/api';
import { useAuth } from '../context/AuthContext';

export default function FacultyPage() {
  const { primaryRole } = useAuth();
  const isAdmin = primaryRole === 'ADMIN';

  const [facultyList, setFacultyList] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [showModal, setShowModal] = useState(false);
  const [form, setForm] = useState({
    username: '',
    email: '',
    password: '',
    fullName: '',
    departmentId: '',
    facultyCode: '',
    designation: 'Assistant Professor',
    specialization: '',
    hireDate: new Date().toISOString().slice(0, 10),
  });

  const loadData = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [facRes, deptRes] = await Promise.all([
        facultyService.list({ size: 50, search: search.trim() || undefined }),
        departmentService.list({ size: 100 }),
      ]);
      setFacultyList(facRes.content || []);
      setDepartments(deptRes.content || []);
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  }, [search]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleCreate = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await facultyService.create({ ...form, departmentId: Number(form.departmentId) });
      setShowModal(false);
      loadData();
    } catch (err) {
      setError(extractApiError(err));
    }
  };

  return (
    <div className="space-y-5">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-xl font-bold text-slate-900">Faculty</h1>
          <p className="text-xs text-slate-500">Manage faculty profiles and department assignments</p>
        </div>
        {isAdmin && (
          <button
            type="button"
            onClick={() => setShowModal(true)}
            className="inline-flex items-center gap-2 rounded-lg bg-blue-600 px-4 py-2 text-xs font-semibold text-white hover:bg-blue-700"
          >
            <Plus className="h-4 w-4" /> Add Faculty
          </button>
        )}
      </div>

      {error && (
        <div className="flex items-center gap-2 rounded-lg border border-red-200 bg-red-50 p-3 text-xs text-red-700">
          <AlertCircle className="h-4 w-4 shrink-0" /> <span>{error}</span>
        </div>
      )}

      <div className="relative max-w-md">
        <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
        <input
          type="text"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          placeholder="Search faculty by name, code, or designation..."
          className="w-full rounded-lg border border-slate-200 bg-white py-2 pl-9 pr-3 text-xs outline-none focus:border-blue-600"
        />
      </div>

      <div className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
        <table className="w-full text-left text-xs">
          <thead className="border-b border-slate-200 bg-slate-50 text-slate-600">
            <tr>
              <th className="px-4 py-3 font-semibold">Code</th>
              <th className="px-4 py-3 font-semibold">Name</th>
              <th className="px-4 py-3 font-semibold">Designation</th>
              <th className="px-4 py-3 font-semibold">Department</th>
              <th className="px-4 py-3 font-semibold">Email</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {loading ? (
              <tr><td colSpan={5} className="px-4 py-6 text-center text-slate-500">Loading faculty...</td></tr>
            ) : facultyList.length === 0 ? (
              <tr><td colSpan={5} className="px-4 py-6 text-center text-slate-500">No faculty found.</td></tr>
            ) : (
              facultyList.map((f) => (
                <tr key={f.id} className="hover:bg-slate-50">
                  <td className="px-4 py-3 font-semibold text-slate-900">{f.facultyCode}</td>
                  <td className="px-4 py-3">{f.fullName}</td>
                  <td className="px-4 py-3">{f.designation}</td>
                  <td className="px-4 py-3">{f.departmentName}</td>
                  <td className="px-4 py-3 text-slate-600">{f.email}</td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      {showModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
          <div className="w-full max-w-lg rounded-2xl bg-white p-6 shadow-xl">
            <div className="flex items-center justify-between">
              <h2 className="text-base font-bold text-slate-900">Add Faculty Member</h2>
              <button type="button" onClick={() => setShowModal(false)}><X className="h-4 w-4 text-slate-400" /></button>
            </div>
            <form onSubmit={handleCreate} className="mt-4 grid grid-cols-2 gap-3 text-xs">
              <input required placeholder="Full Name" value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} className="col-span-2 rounded-lg border border-slate-200 px-3 py-2" />
              <input required placeholder="Username" value={form.username} onChange={(e) => setForm({ ...form, username: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2" />
              <input required type="email" placeholder="Email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2" />
              <input required type="password" minLength={8} placeholder="Password (min 8 chars)" value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2" />
              <input required placeholder="Faculty Code (e.g. FAC01)" value={form.facultyCode} onChange={(e) => setForm({ ...form, facultyCode: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2" />
              <select required value={form.departmentId} onChange={(e) => setForm({ ...form, departmentId: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2">
                <option value="">Select Department</option>
                {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
              </select>
              <input required placeholder="Designation" value={form.designation} onChange={(e) => setForm({ ...form, designation: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2" />
              <input required type="date" value={form.hireDate} onChange={(e) => setForm({ ...form, hireDate: e.target.value })} className="col-span-2 rounded-lg border border-slate-200 px-3 py-2" />
              <div className="col-span-2 mt-2 flex justify-end gap-2">
                <button type="button" onClick={() => setShowModal(false)} className="rounded-lg border border-slate-200 px-4 py-2">Cancel</button>
                <button type="submit" className="rounded-lg bg-blue-600 px-4 py-2 font-semibold text-white">Create Faculty</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
