import { useCallback, useEffect, useState } from 'react';
import { Award } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { marksService } from '../services/marksService';
import { courseService } from '../services/academicService';
import { studentService } from '../services/studentService';
import { extractApiError } from '../services/api';

export default function MarksPage() {
  const { primaryRole } = useAuth();
  const isStaff = primaryRole === 'ADMIN' || primaryRole === 'FACULTY';
  const [assessments, setAssessments] = useState([]);
  const [marks, setMarks] = useState([]);
  const [offerings, setOfferings] = useState([]);
  const [students, setStudents] = useState([]);
  const [assessForm, setAssessForm] = useState({ courseOfferingId: '', title: '', assessmentType: 'QUIZ', maxMarks: 100 });
  const [markForm, setMarkForm] = useState({ assessmentId: '', studentId: '', marksObtained: '' });
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const [aList, mList] = await Promise.all([
        marksService.listAssessments(),
        marksService.listMarks(),
      ]);
      setAssessments(aList || []);
      setMarks(mList || []);
      if (isStaff) {
        const [off, stu] = await Promise.all([
          courseService.listOfferings(),
          studentService.list({ size: 100 }),
        ]);
        setOfferings(off || []);
        setStudents(stu?.content || []);
      }
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  }, [isStaff]);

  useEffect(() => { load(); }, [load]);

  const handleCreateAssessment = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await marksService.createAssessment({
        ...assessForm,
        courseOfferingId: Number(assessForm.courseOfferingId),
        maxMarks: Number(assessForm.maxMarks),
      });
      setAssessForm({ courseOfferingId: '', title: '', assessmentType: 'QUIZ', maxMarks: 100 });
      load();
    } catch (err) {
      setError(extractApiError(err));
    }
  };

  const handleEnterMark = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await marksService.enterMark({
        assessmentId: Number(markForm.assessmentId),
        studentId: Number(markForm.studentId),
        marksObtained: Number(markForm.marksObtained),
      });
      setMarkForm({ assessmentId: '', studentId: '', marksObtained: '' });
      load();
    } catch (err) {
      setError(extractApiError(err));
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center gap-2">
        <Award className="h-5 w-5 text-blue-600" />
        <h1 className="text-xl font-bold text-slate-900">Marks & Examinations</h1>
      </div>

      {error && <div className="rounded-lg border border-red-200 bg-red-50 p-3 text-xs text-red-700">{error}</div>}

      {isStaff && (
        <div className="grid gap-4 lg:grid-cols-2">
          <form onSubmit={handleCreateAssessment} className="grid gap-3 rounded-xl border border-slate-200 bg-white p-4">
            <h2 className="text-sm font-semibold text-slate-800">Create Assessment</h2>
            <select required value={assessForm.courseOfferingId} onChange={(e) => setAssessForm({ ...assessForm, courseOfferingId: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2 text-sm">
              <option value="">Select Course Offering</option>
              {offerings.map((o) => <option key={o.id} value={o.id}>{o.courseCode} ({o.section})</option>)}
            </select>
            <input required placeholder="Title (e.g. Midterm)" value={assessForm.title} onChange={(e) => setAssessForm({ ...assessForm, title: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2 text-sm" />
            <div className="grid grid-cols-2 gap-2">
              <select value={assessForm.assessmentType} onChange={(e) => setAssessForm({ ...assessForm, assessmentType: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2 text-sm">
                <option value="QUIZ">QUIZ</option>
                <option value="ASSIGNMENT">ASSIGNMENT</option>
                <option value="MIDTERM">MIDTERM</option>
                <option value="FINAL">FINAL</option>
                <option value="LAB">LAB</option>
                <option value="PROJECT">PROJECT</option>
              </select>
              <input required type="number" min={1} placeholder="Max Marks" value={assessForm.maxMarks} onChange={(e) => setAssessForm({ ...assessForm, maxMarks: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2 text-sm" />
            </div>
            <button type="submit" className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-semibold text-white hover:bg-blue-700">Create Assessment</button>
          </form>

          <form onSubmit={handleEnterMark} className="grid gap-3 rounded-xl border border-slate-200 bg-white p-4">
            <h2 className="text-sm font-semibold text-slate-800">Enter Marks</h2>
            <select required value={markForm.assessmentId} onChange={(e) => setMarkForm({ ...markForm, assessmentId: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2 text-sm">
              <option value="">Select Assessment</option>
              {assessments.map((a) => <option key={a.id} value={a.id}>{a.title} (Max {a.maxMarks})</option>)}
            </select>
            <select required value={markForm.studentId} onChange={(e) => setMarkForm({ ...markForm, studentId: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2 text-sm">
              <option value="">Select Student</option>
              {students.map((s) => <option key={s.id} value={s.id}>{s.studentCode} - {s.fullName}</option>)}
            </select>
            <input required type="number" step="0.01" min={0} placeholder="Marks Obtained" value={markForm.marksObtained} onChange={(e) => setMarkForm({ ...markForm, marksObtained: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2 text-sm" />
            <button type="submit" className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700">Save Marks</button>
          </form>
        </div>
      )}

      <div className="overflow-hidden rounded-xl border border-slate-200 bg-white">
        <table className="w-full text-left text-sm">
          <thead className="border-b border-slate-200 bg-slate-50 text-xs font-semibold uppercase text-slate-500">
            <tr>
              <th className="px-4 py-3">Assessment</th>
              <th className="px-4 py-3">Student</th>
              <th className="px-4 py-3">Score</th>
              <th className="px-4 py-3">Percentage</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {loading ? (
              <tr><td colSpan={4} className="px-4 py-6 text-center text-slate-500">Loading...</td></tr>
            ) : marks.length === 0 ? (
              <tr><td colSpan={4} className="px-4 py-6 text-center text-slate-500">No marks recorded yet.</td></tr>
            ) : marks.map((m) => (
              <tr key={m.id} className="hover:bg-slate-50">
                <td className="px-4 py-3 font-medium text-slate-900">{m.assessmentTitle}</td>
                <td className="px-4 py-3 text-slate-600">{m.studentName || m.studentCode}</td>
                <td className="px-4 py-3 text-slate-700">{m.marksObtained} / {m.maxMarks}</td>
                <td className="px-4 py-3 font-semibold text-blue-600">{m.percentage}%</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
