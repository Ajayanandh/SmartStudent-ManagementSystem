import { useCallback, useEffect, useState } from 'react';
import { CalendarCheck } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { attendanceService } from '../services/attendanceService';
import { courseService } from '../services/academicService';
import { studentService } from '../services/studentService';
import { extractApiError } from '../services/api';

export default function AttendancePage() {
  const { primaryRole } = useAuth();
  const isStaff = primaryRole === 'ADMIN' || primaryRole === 'FACULTY';
  const [records, setRecords] = useState([]);
  const [summary, setSummary] = useState(null);
  const [offerings, setOfferings] = useState([]);
  const [students, setStudents] = useState([]);
  const [sessionForm, setSessionForm] = useState({ courseOfferingId: '', sessionDate: new Date().toISOString().slice(0, 10), topic: '' });
  const [markForm, setMarkForm] = useState({ sessionId: '', studentId: '', status: 'PRESENT' });
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      if (isStaff) {
        const [rec, off, stu] = await Promise.all([
          attendanceService.filter({}),
          courseService.listOfferings(),
          studentService.list({ size: 100 }),
        ]);
        setRecords(rec || []);
        setOfferings(off || []);
        setStudents(stu?.content || []);
      } else {
        const me = await studentService.getMe();
        const [rec, sum] = await Promise.all([
          attendanceService.getStudentAttendance(me.id),
          attendanceService.getStudentSummary(me.id),
        ]);
        setRecords(rec || []);
        setSummary(sum);
      }
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  }, [isStaff]);

  useEffect(() => { load(); }, [load]);

  const handleCreateSession = async (e) => {
    e.preventDefault();
    setError('');
    try {
      const res = await attendanceService.createSession({
        ...sessionForm,
        courseOfferingId: Number(sessionForm.courseOfferingId),
      });
      setMarkForm((f) => ({ ...f, sessionId: String(res.sessionId || '') }));
      load();
    } catch (err) {
      setError(extractApiError(err));
    }
  };

  const handleMark = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await attendanceService.markRecord({
        sessionId: Number(markForm.sessionId),
        studentId: Number(markForm.studentId),
        status: markForm.status,
      });
      load();
    } catch (err) {
      setError(extractApiError(err));
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <h1 className="text-xl font-bold text-slate-900">Attendance</h1>
        {summary && (
          <div className="flex items-center gap-2 rounded-lg bg-blue-50 px-3 py-1.5 text-sm font-semibold text-blue-700">
            <CalendarCheck className="h-4 w-4" />
            Overall: {summary.attendancePercentage}% ({summary.presentCount}/{summary.totalSessions})
          </div>
        )}
      </div>

      {error && <div className="rounded-lg border border-red-200 bg-red-50 p-3 text-xs text-red-700">{error}</div>}

      {isStaff && (
        <div className="grid gap-4 lg:grid-cols-2">
          <form onSubmit={handleCreateSession} className="grid gap-3 rounded-xl border border-slate-200 bg-white p-4">
            <h2 className="text-sm font-semibold text-slate-800">Create Session</h2>
            <select required value={sessionForm.courseOfferingId} onChange={(e) => setSessionForm({ ...sessionForm, courseOfferingId: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2 text-sm">
              <option value="">Select Course Offering</option>
              {offerings.map((o) => <option key={o.id} value={o.id}>{o.courseCode} ({o.section}) - {o.academicTerm}</option>)}
            </select>
            <input required type="date" value={sessionForm.sessionDate} onChange={(e) => setSessionForm({ ...sessionForm, sessionDate: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2 text-sm" />
            <input placeholder="Topic" value={sessionForm.topic} onChange={(e) => setSessionForm({ ...sessionForm, topic: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2 text-sm" />
            <button type="submit" className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-semibold text-white hover:bg-blue-700">Create Session</button>
          </form>

          <form onSubmit={handleMark} className="grid gap-3 rounded-xl border border-slate-200 bg-white p-4">
            <h2 className="text-sm font-semibold text-slate-800">Mark Student Attendance</h2>
            <input required type="number" placeholder="Session ID" value={markForm.sessionId} onChange={(e) => setMarkForm({ ...markForm, sessionId: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2 text-sm" />
            <select required value={markForm.studentId} onChange={(e) => setMarkForm({ ...markForm, studentId: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2 text-sm">
              <option value="">Select Student</option>
              {students.map((s) => <option key={s.id} value={s.id}>{s.studentCode} - {s.fullName}</option>)}
            </select>
            <select value={markForm.status} onChange={(e) => setMarkForm({ ...markForm, status: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2 text-sm">
              <option value="PRESENT">PRESENT</option>
              <option value="ABSENT">ABSENT</option>
              <option value="LATE">LATE</option>
              <option value="EXCUSED">EXCUSED</option>
            </select>
            <button type="submit" className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700">Record Attendance</button>
          </form>
        </div>
      )}

      <div className="overflow-hidden rounded-xl border border-slate-200 bg-white">
        <table className="w-full text-left text-sm">
          <thead className="border-b border-slate-200 bg-slate-50 text-xs font-semibold uppercase text-slate-500">
            <tr>
              <th className="px-4 py-3">Date</th>
              <th className="px-4 py-3">Course</th>
              <th className="px-4 py-3">Student</th>
              <th className="px-4 py-3">Status</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {loading ? (
              <tr><td colSpan={4} className="px-4 py-6 text-center text-slate-500">Loading...</td></tr>
            ) : records.length === 0 ? (
              <tr><td colSpan={4} className="px-4 py-6 text-center text-slate-500">No attendance records found.</td></tr>
            ) : records.map((r) => (
              <tr key={r.id} className="hover:bg-slate-50">
                <td className="px-4 py-3 text-slate-700">{r.sessionDate}</td>
                <td className="px-4 py-3 font-medium text-slate-900">{r.courseCode}</td>
                <td className="px-4 py-3 text-slate-600">{r.studentName || r.studentCode}</td>
                <td className="px-4 py-3">
                  <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-xs font-semibold text-slate-700">{r.status}</span>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
