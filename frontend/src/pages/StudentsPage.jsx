import { useCallback, useEffect, useState } from 'react';
import { Plus, Search, Trash2, AlertCircle, X, Upload, Download, CheckCircle2 } from 'lucide-react';
import * as XLSX from 'xlsx';
import { studentService } from '../services/studentService';
import { departmentService } from '../services/academicService';
import { extractApiError } from '../services/api';
import { useAuth } from '../context/AuthContext';

export default function StudentsPage() {
  const { primaryRole } = useAuth();
  const isAdmin = primaryRole === 'ADMIN';

  const [students, setStudents] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [search, setSearch] = useState('');
  const [departmentId, setDepartmentId] = useState('');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [showModal, setShowModal] = useState(false);
  const [showImportModal, setShowImportModal] = useState(false);
  const [importRows, setImportRows] = useState([]);
  const [importStatus, setImportStatus] = useState(null);
  const [importing, setImporting] = useState(false);
  const [form, setForm] = useState({
    username: '',
    email: '',
    password: '',
    fullName: '',
    departmentId: '',
    studentCode: '',
    academicYear: 1,
    semester: 1,
    enrollmentDate: new Date().toISOString().slice(0, 10),
  });

  const loadData = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [studRes, deptRes] = await Promise.all([
        studentService.list({
          page,
          size: 10,
          search: search.trim() || undefined,
          departmentId: departmentId || undefined,
        }),
        departmentService.list({ size: 100 }),
      ]);
      setStudents(studRes.content || []);
      setTotalPages(studRes.totalPages || 0);
      setDepartments(deptRes.content || []);
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  }, [page, search, departmentId]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleCreate = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await studentService.create({
        ...form,
        departmentId: Number(form.departmentId),
        academicYear: Number(form.academicYear),
        semester: Number(form.semester),
      });
      setShowModal(false);
      setForm({
        username: '',
        email: '',
        password: '',
        fullName: '',
        departmentId: '',
        studentCode: '',
        academicYear: 1,
        semester: 1,
        enrollmentDate: new Date().toISOString().slice(0, 10),
      });
      loadData();
    } catch (err) {
      setError(extractApiError(err));
    }
  };

  const handleDeactivate = async (student) => {
    if (!window.confirm(`Deactivate student ${student.fullName} (${student.studentCode})?`)) {
      return;
    }
    try {
      await studentService.deactivate(student.id);
      loadData();
    } catch (err) {
      setError(extractApiError(err));
    }
  };

  const handleExcelFile = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setImportStatus(null);
    try {
      const buffer = await file.arrayBuffer();
      const wb = XLSX.read(buffer, { type: 'array' });
      const sheet = wb.Sheets[wb.SheetNames[0]];
      const raw = XLSX.utils.sheet_to_json(sheet, { defval: '' });
      const today = new Date().toISOString().slice(0, 10);

      const mapped = raw.map((row, idx) => {
        const get = (...keys) => {
          const found = Object.keys(row).find((k) =>
            keys.some((target) => k.trim().toLowerCase() === target.toLowerCase())
          );
          return found ? String(row[found]).trim() : '';
        };
        const deptVal = get('departmentCode', 'department', 'departmentId', 'dept');
        const matchedDept = departments.find(
          (d) =>
            d.code.toLowerCase() === deptVal.toLowerCase() ||
            d.name.toLowerCase() === deptVal.toLowerCase() ||
            String(d.id) === deptVal
        );
        return {
          rowNum: idx + 2,
          fullName: get('fullName', 'full name', 'name'),
          username: get('username', 'user'),
          email: get('email', 'mail'),
          password: get('password') || 'Student@123',
          studentCode: get('studentCode', 'student code', 'code', 'rollNo'),
          departmentId: matchedDept ? matchedDept.id : '',
          departmentLabel: matchedDept ? matchedDept.code : deptVal || 'Missing',
          academicYear: Number(get('academicYear', 'year')) || 1,
          semester: Number(get('semester', 'sem')) || 1,
          enrollmentDate: get('enrollmentDate', 'enrollment date', 'date') || today,
        };
      });
      setImportRows(mapped);
    } catch {
      setImportStatus({ error: 'Could not read Excel file. Please upload a valid .xlsx, .xls, or .csv file.' });
    }
  };

  const handleDownloadTemplate = () => {
    const sample = [
      {
        fullName: 'Alice Johnson',
        username: 'alice_j',
        email: 'alice@smartstudent.edu',
        password: 'Student@123',
        studentCode: 'CS2026001',
        departmentCode: departments[0]?.code || 'CS',
        academicYear: 1,
        semester: 1,
        enrollmentDate: new Date().toISOString().slice(0, 10),
      },
    ];
    const ws = XLSX.utils.json_to_sheet(sample);
    const wb = XLSX.utils.book_new();
    XLSX.utils.book_append_sheet(wb, ws, 'Students');
    XLSX.writeFile(wb, 'students_template.xlsx');
  };

  const handleBulkImport = async () => {
    if (importRows.length === 0) return;
    setImporting(true);
    setImportStatus(null);
    let successCount = 0;
    const failures = [];

    for (const row of importRows) {
      if (!row.departmentId) {
        failures.push(`Row ${row.rowNum} (${row.studentCode || row.fullName}): Unknown department "${row.departmentLabel}"`);
        continue;
      }
      try {
        await studentService.create({
          fullName: row.fullName,
          username: row.username,
          email: row.email,
          password: row.password,
          studentCode: row.studentCode,
          departmentId: Number(row.departmentId),
          academicYear: Number(row.academicYear),
          semester: Number(row.semester),
          enrollmentDate: row.enrollmentDate,
        });
        successCount += 1;
      } catch (err) {
        failures.push(`Row ${row.rowNum} (${row.studentCode || row.fullName}): ${extractApiError(err)}`);
      }
    }

    setImporting(false);
    setImportStatus({ successCount, failures });
    if (successCount > 0) loadData();
  };

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-bold text-slate-900">Students</h1>
          <p className="text-xs text-slate-500">Manage student profiles synced with MySQL</p>
        </div>
        {isAdmin && (
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => { setImportRows([]); setImportStatus(null); setShowImportModal(true); }}
              className="inline-flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-3.5 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
            >
              <Upload className="h-4 w-4" /> Import Excel
            </button>
            <button
              type="button"
              onClick={() => setShowModal(true)}
              className="inline-flex items-center gap-2 rounded-lg bg-blue-600 px-4 py-2 text-xs font-semibold text-white hover:bg-blue-700"
            >
              <Plus className="h-4 w-4" /> Add Student
            </button>
          </div>
        )}
      </div>

      {error && (
        <div className="flex items-center gap-2 rounded-lg border border-red-200 bg-red-50 p-3 text-xs text-red-700">
          <AlertCircle className="h-4 w-4 shrink-0" /> <span>{error}</span>
        </div>
      )}

      <div className="flex flex-wrap gap-3 rounded-xl border border-slate-200 bg-white p-4">
        <div className="relative flex-1 min-w-[220px]">
          <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
          <input
            type="text"
            value={search}
            onChange={(e) => { setPage(0); setSearch(e.target.value); }}
            placeholder="Search by code, name, or email..."
            className="w-full rounded-lg border border-slate-200 py-2 pl-9 pr-3 text-xs outline-none focus:border-blue-600"
          />
        </div>
        <select
          value={departmentId}
          onChange={(e) => { setPage(0); setDepartmentId(e.target.value); }}
          className="rounded-lg border border-slate-200 px-3 py-2 text-xs outline-none focus:border-blue-600"
        >
          <option value="">All Departments</option>
          {departments.map((d) => (
            <option key={d.id} value={d.id}>{d.name}</option>
          ))}
        </select>
      </div>

      <div className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
        <table className="w-full text-left text-xs">
          <thead className="border-b border-slate-200 bg-slate-50 text-slate-600">
            <tr>
              <th className="px-4 py-3 font-semibold">Code</th>
              <th className="px-4 py-3 font-semibold">Full Name</th>
              <th className="px-4 py-3 font-semibold">Email</th>
              <th className="px-4 py-3 font-semibold">Department</th>
              <th className="px-4 py-3 font-semibold">Year</th>
              <th className="px-4 py-3 font-semibold">Status</th>
              {isAdmin && <th className="px-4 py-3 font-semibold text-right">Actions</th>}
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {loading ? (
              <tr><td colSpan={7} className="px-4 py-6 text-center text-slate-500">Loading students...</td></tr>
            ) : students.length === 0 ? (
              <tr><td colSpan={7} className="px-4 py-6 text-center text-slate-500">No students found.</td></tr>
            ) : (
              students.map((s) => (
                <tr key={s.id} className="hover:bg-slate-50">
                  <td className="px-4 py-3 font-semibold text-slate-900">{s.studentCode}</td>
                  <td className="px-4 py-3">{s.fullName}</td>
                  <td className="px-4 py-3 text-slate-600">{s.email}</td>
                  <td className="px-4 py-3">{s.departmentName}</td>
                  <td className="px-4 py-3">Year {s.academicYear}</td>
                  <td className="px-4 py-3">
                    <span className={`rounded-full px-2 py-0.5 text-[11px] font-medium ${s.active ? 'bg-emerald-50 text-emerald-700' : 'bg-slate-100 text-slate-600'}`}>
                      {s.active ? 'Active' : 'Inactive'}
                    </span>
                  </td>
                  {isAdmin && (
                    <td className="px-4 py-3 text-right">
                      {s.active && (
                        <button
                          type="button"
                          onClick={() => handleDeactivate(s)}
                          className="rounded p-1 text-red-600 hover:bg-red-50"
                          title="Deactivate student"
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                        </button>
                      )}
                    </td>
                  )}
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      {totalPages > 1 && (
        <div className="flex items-center justify-end gap-2">
          <button
            type="button"
            disabled={page === 0}
            onClick={() => setPage((p) => p - 1)}
            className="rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs disabled:opacity-50"
          >
            Previous
          </button>
          <span className="text-xs text-slate-600">Page {page + 1} of {totalPages}</span>
          <button
            type="button"
            disabled={page + 1 >= totalPages}
            onClick={() => setPage((p) => p + 1)}
            className="rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs disabled:opacity-50"
          >
            Next
          </button>
        </div>
      )}

      {showImportModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
          <div className="w-full max-w-2xl rounded-2xl bg-white p-6 shadow-xl space-y-4">
            <div className="flex items-center justify-between">
              <div>
                <h2 className="text-base font-bold text-slate-900">Import Students from Excel</h2>
                <p className="text-xs text-slate-500">Upload .xlsx, .xls, or .csv to extract and create student accounts</p>
              </div>
              <button type="button" onClick={() => setShowImportModal(false)} className="text-slate-400 hover:text-slate-700">
                <X className="h-4 w-4" />
              </button>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-dashed border-slate-300 bg-slate-50 p-4">
              <input
                type="file"
                accept=".xlsx,.xls,.csv"
                onChange={handleExcelFile}
                className="text-xs text-slate-600 file:mr-3 file:rounded-lg file:border-0 file:bg-blue-600 file:px-3 py-1.5 file:text-xs file:font-semibold file:text-white hover:file:bg-blue-700"
              />
              <button
                type="button"
                onClick={handleDownloadTemplate}
                className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-100"
              >
                <Download className="h-3.5 w-3.5" /> Template
              </button>
            </div>

            {importStatus?.error && (
              <div className="rounded-lg border border-red-200 bg-red-50 p-3 text-xs text-red-700">{importStatus.error}</div>
            )}

            {importStatus && !importStatus.error && (
              <div className="space-y-1 rounded-lg border border-slate-200 bg-slate-50 p-3 text-xs">
                <div className="flex items-center gap-1.5 font-semibold text-emerald-700">
                  <CheckCircle2 className="h-4 w-4" /> Imported {importStatus.successCount} student(s).
                </div>
                {importStatus.failures.length > 0 && (
                  <ul className="mt-1 list-disc pl-5 text-red-600 space-y-0.5 max-h-24 overflow-y-auto">
                    {importStatus.failures.map((f, i) => <li key={i}>{f}</li>)}
                  </ul>
                )}
              </div>
            )}

            {importRows.length > 0 && (
              <div className="max-h-56 overflow-auto rounded-lg border border-slate-200">
                <table className="w-full text-left text-xs">
                  <thead className="bg-slate-50 text-slate-500 border-b border-slate-200">
                    <tr>
                      <th className="px-3 py-2">Code</th>
                      <th className="px-3 py-2">Name</th>
                      <th className="px-3 py-2">Username</th>
                      <th className="px-3 py-2">Email</th>
                      <th className="px-3 py-2">Dept</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {importRows.map((r, i) => (
                      <tr key={i}>
                        <td className="px-3 py-1.5 font-medium">{r.studentCode}</td>
                        <td className="px-3 py-1.5">{r.fullName}</td>
                        <td className="px-3 py-1.5">{r.username}</td>
                        <td className="px-3 py-1.5">{r.email}</td>
                        <td className={`px-3 py-1.5 ${r.departmentId ? 'text-slate-700' : 'text-red-600 font-semibold'}`}>{r.departmentLabel}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}

            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setShowImportModal(false)} className="rounded-lg border border-slate-200 px-4 py-2 text-xs font-medium">Close</button>
              <button
                type="button"
                disabled={importing || importRows.length === 0}
                onClick={handleBulkImport}
                className="rounded-lg bg-blue-600 px-4 py-2 text-xs font-semibold text-white hover:bg-blue-700 disabled:opacity-50"
              >
                {importing ? 'Importing...' : `Import ${importRows.length} Student(s)`}
              </button>
            </div>
          </div>
        </div>
      )}

      {showModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
          <div className="w-full max-w-lg rounded-2xl bg-white p-6 shadow-xl">
            <div className="flex items-center justify-between">
              <h2 className="text-base font-bold text-slate-900">Add New Student</h2>
              <button type="button" onClick={() => setShowModal(false)} className="text-slate-400 hover:text-slate-700">
                <X className="h-4 w-4" />
              </button>
            </div>
            <form onSubmit={handleCreate} className="mt-4 grid grid-cols-2 gap-3 text-xs">
              <input required placeholder="Full Name" value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} className="col-span-2 rounded-lg border border-slate-200 px-3 py-2" />
              <input required placeholder="Username" value={form.username} onChange={(e) => setForm({ ...form, username: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2" />
              <input required type="email" placeholder="Email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2" />
              <input required type="password" minLength={8} placeholder="Password (min 8 chars)" value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2" />
              <input required placeholder="Student Code (e.g. CS001)" value={form.studentCode} onChange={(e) => setForm({ ...form, studentCode: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2" />
              <select required value={form.departmentId} onChange={(e) => setForm({ ...form, departmentId: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2">
                <option value="">Select Department</option>
                {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
              </select>
              <input required type="number" min={1} max={6} placeholder="Academic Year" value={form.academicYear} onChange={(e) => setForm({ ...form, academicYear: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2" />
              <input required type="date" value={form.enrollmentDate} onChange={(e) => setForm({ ...form, enrollmentDate: e.target.value })} className="col-span-2 rounded-lg border border-slate-200 px-3 py-2" />
              <div className="col-span-2 mt-2 flex justify-end gap-2">
                <button type="button" onClick={() => setShowModal(false)} className="rounded-lg border border-slate-200 px-4 py-2 font-medium">Cancel</button>
                <button type="submit" className="rounded-lg bg-blue-600 px-4 py-2 font-semibold text-white hover:bg-blue-700">Create Student</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
