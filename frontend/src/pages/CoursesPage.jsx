import { useEffect, useState } from 'react';
import { Plus, AlertCircle, X } from 'lucide-react';
import { courseService, departmentService } from '../services/academicService';
import { extractApiError } from '../services/api';
import { useAuth } from '../context/AuthContext';

export default function CoursesPage() {
  const { primaryRole } = useAuth();
  const isAdmin = primaryRole === 'ADMIN';

  const [courses, setCourses] = useState([]);
  const [offerings, setOfferings] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [showModal, setShowModal] = useState(false);
  const [form, setForm] = useState({ departmentId: '', courseCode: '', title: '', credits: 3, semester: 1 });

  const loadData = async () => {
    setLoading(true);
    setError('');
    try {
      const [cRes, oRes, dRes] = await Promise.all([
        courseService.list({ size: 50 }),
        courseService.listOfferings(),
        departmentService.list({ size: 100 }),
      ]);
      setCourses(cRes.content || []);
      setOfferings(oRes || []);
      setDepartments(dRes.content || []);
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const handleCreate = async (e) => {
    e.preventDefault();
    try {
      await courseService.create({
        ...form,
        departmentId: Number(form.departmentId),
        credits: Number(form.credits),
        semester: Number(form.semester),
      });
      setShowModal(false);
      loadData();
    } catch (err) {
      setError(extractApiError(err));
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-xl font-bold text-slate-900">Courses & Offerings</h1>
          <p className="text-xs text-slate-500">Course catalog and active faculty offerings</p>
        </div>
        {isAdmin && (
          <button
            type="button"
            onClick={() => setShowModal(true)}
            className="inline-flex items-center gap-2 rounded-lg bg-blue-600 px-4 py-2 text-xs font-semibold text-white hover:bg-blue-700"
          >
            <Plus className="h-4 w-4" /> Add Course
          </button>
        )}
      </div>

      {error && (
        <div className="flex items-center gap-2 rounded-lg border border-red-200 bg-red-50 p-3 text-xs text-red-700">
          <AlertCircle className="h-4 w-4 shrink-0" /> <span>{error}</span>
        </div>
      )}

      <div className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
        <table className="w-full text-left text-xs">
          <thead className="border-b border-slate-200 bg-slate-50 text-slate-600">
            <tr>
              <th className="px-4 py-3 font-semibold">Code</th>
              <th className="px-4 py-3 font-semibold">Title</th>
              <th className="px-4 py-3 font-semibold">Department</th>
              <th className="px-4 py-3 font-semibold">Credits</th>
              <th className="px-4 py-3 font-semibold">Semester</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {loading ? (
              <tr><td colSpan={5} className="px-4 py-6 text-center text-slate-500">Loading courses...</td></tr>
            ) : courses.length === 0 ? (
              <tr><td colSpan={5} className="px-4 py-6 text-center text-slate-500">No courses available.</td></tr>
            ) : (
              courses.map((c) => (
                <tr key={c.id} className="hover:bg-slate-50">
                  <td className="px-4 py-3 font-semibold text-slate-900">{c.courseCode}</td>
                  <td className="px-4 py-3">{c.title}</td>
                  <td className="px-4 py-3">{c.departmentName}</td>
                  <td className="px-4 py-3">{c.credits}</td>
                  <td className="px-4 py-3">Sem {c.semester}</td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
        <h2 className="text-sm font-bold text-slate-900">Active Course Offerings ({offerings.length})</h2>
        <div className="mt-3 grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
          {offerings.map((o) => (
            <div key={o.id} className="rounded-lg border border-slate-200 p-3 text-xs">
              <p className="font-semibold text-slate-900">{o.courseCode} — {o.courseTitle}</p>
              <p className="mt-1 text-slate-600">Faculty: {o.facultyName}</p>
              <p className="text-slate-500">{o.academicTerm} · Section {o.section}</p>
            </div>
          ))}
        </div>
      </div>

      {showModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl">
            <div className="flex items-center justify-between">
              <h2 className="text-base font-bold text-slate-900">Add Course</h2>
              <button type="button" onClick={() => setShowModal(false)}><X className="h-4 w-4 text-slate-400" /></button>
            </div>
            <form onSubmit={handleCreate} className="mt-4 space-y-3 text-xs">
              <select required value={form.departmentId} onChange={(e) => setForm({ ...form, departmentId: e.target.value })} className="w-full rounded-lg border border-slate-200 px-3 py-2">
                <option value="">Select Department</option>
                {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
              </select>
              <input required placeholder="Course Code (e.g. CS201)" value={form.courseCode} onChange={(e) => setForm({ ...form, courseCode: e.target.value })} className="w-full rounded-lg border border-slate-200 px-3 py-2" />
              <input required placeholder="Course Title" value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} className="w-full rounded-lg border border-slate-200 px-3 py-2" />
              <div className="grid grid-cols-2 gap-3">
                <input required type="number" min={1} max={10} placeholder="Credits" value={form.credits} onChange={(e) => setForm({ ...form, credits: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2" />
                <input required type="number" min={1} max={12} placeholder="Semester" value={form.semester} onChange={(e) => setForm({ ...form, semester: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2" />
              </div>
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
