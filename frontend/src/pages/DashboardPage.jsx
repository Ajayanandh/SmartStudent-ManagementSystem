import { useEffect, useState } from 'react';
import { Users, UserCheck, Building2, BookOpen, Bell, AlertCircle } from 'lucide-react';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, CartesianGrid } from 'recharts';
import { useAuth } from '../context/AuthContext';
import { dashboardService, marksService, notificationService } from '../services/marksService';
import { studentService } from '../services/studentService';
import { attendanceService } from '../services/attendanceService';
import { extractApiError } from '../services/api';

export default function DashboardPage() {
  const { user, primaryRole } = useAuth();
  const [summary, setSummary] = useState(null);
  const [studentAtt, setStudentAtt] = useState(null);
  const [studentPerf, setStudentPerf] = useState(null);
  const [notifications, setNotifications] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    (async () => {
      try {
        const [sum, notifs] = await Promise.all([
          dashboardService.getSummary(),
          notificationService.list(),
        ]);
        if (!active) return;
        setSummary(sum);
        setNotifications(notifs.slice(0, 5));

        if (primaryRole === 'STUDENT') {
          const me = await studentService.getMe();
          const [att, perf] = await Promise.all([
            attendanceService.getStudentSummary(me.id),
            marksService.getStudentPerformance(me.id),
          ]);
          if (active) {
            setStudentAtt(att);
            setStudentPerf(perf);
          }
        }
      } catch (err) {
        if (active) setError(extractApiError(err));
      } finally {
        if (active) setLoading(false);
      }
    })();
    return () => {
      active = false;
    };
  }, [primaryRole]);

  if (loading) {
    return <div className="p-6 text-sm text-slate-500">Loading dashboard from backend...</div>;
  }

  const chartData = summary
    ? [
        { name: 'Students', count: summary.totalStudents || 0 },
        { name: 'Faculty', count: summary.totalFaculty || 0 },
        { name: 'Departments', count: summary.totalDepartments || 0 },
        { name: 'Courses', count: summary.totalCourses || 0 },
        { name: 'Assessments', count: summary.totalAssessments || 0 },
      ]
    : [];

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-bold text-slate-900">Welcome back, {user?.fullName}</h1>
        <p className="text-sm text-slate-500">
          Live data synchronized from Spring Boot & MySQL ({primaryRole} view)
        </p>
      </div>

      {error && (
        <div className="flex items-center gap-2 rounded-xl border border-red-200 bg-red-50 p-3 text-xs text-red-700">
          <AlertCircle className="h-4 w-4 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard icon={Users} label="Total Students" value={summary?.totalStudents ?? 0} color="text-blue-600 bg-blue-50" />
        <StatCard icon={UserCheck} label="Total Faculty" value={summary?.totalFaculty ?? 0} color="text-emerald-600 bg-emerald-50" />
        <StatCard icon={Building2} label="Departments" value={summary?.totalDepartments ?? 0} color="text-amber-600 bg-amber-50" />
        <StatCard icon={BookOpen} label="Courses" value={summary?.totalCourses ?? 0} color="text-sky-600 bg-sky-50" />
      </div>

      {primaryRole === 'STUDENT' && studentAtt && studentPerf && (
        <div className="grid gap-4 sm:grid-cols-2">
          <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
            <p className="text-xs font-semibold uppercase text-slate-500">My Attendance Rate</p>
            <p className="mt-2 text-3xl font-bold text-blue-600">{studentAtt.attendancePercentage}%</p>
            <p className="mt-1 text-xs text-slate-500">
              {studentAtt.presentCount} Present · {studentAtt.lateCount} Late · {studentAtt.absentCount} Absent
            </p>
          </div>
          <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
            <p className="text-xs font-semibold uppercase text-slate-500">Academic Performance</p>
            <p className="mt-2 text-3xl font-bold text-emerald-600">{studentPerf.overallPercentage}%</p>
            <p className="mt-1 text-xs text-slate-500">
              Across {studentPerf.totalAssessments} published assessment(s)
            </p>
          </div>
        </div>
      )}

      <div className="grid gap-6 lg:grid-cols-3">
        <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm lg:col-span-2">
          <h2 className="text-sm font-semibold text-slate-900">System Overview</h2>
          <div className="mt-4 h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={chartData}>
                <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
                <XAxis dataKey="name" tick={{ fontSize: 12, fill: '#64748B' }} />
                <YAxis allowDecimals={false} tick={{ fontSize: 12, fill: '#64748B' }} />
                <Tooltip />
                <Bar dataKey="count" fill="#2563EB" radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-semibold text-slate-900">Recent Notifications</h2>
            <Bell className="h-4 w-4 text-slate-400" />
          </div>
          <div className="mt-4 space-y-3">
            {notifications.length === 0 ? (
              <p className="text-xs text-slate-500">No notifications yet.</p>
            ) : (
              notifications.map((n) => (
                <div key={n.id} className="rounded-lg border border-slate-100 bg-slate-50 p-3">
                  <p className="text-xs font-semibold text-slate-900">{n.title}</p>
                  <p className="mt-0.5 line-clamp-2 text-xs text-slate-600">{n.message}</p>
                </div>
              ))
            )}
          </div>
        </div>
      </div>
    </div>
  );
}

function StatCard({ icon: Icon, label, value, color }) {
  return (
    <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
      <div className="flex items-center justify-between">
        <span className="text-xs font-semibold text-slate-500">{label}</span>
        <div className={`flex h-9 w-9 items-center justify-center rounded-lg ${color}`}>
          <Icon className="h-4 w-4" />
        </div>
      </div>
      <p className="mt-3 text-2xl font-bold text-slate-900">{value}</p>
    </div>
  );
}
