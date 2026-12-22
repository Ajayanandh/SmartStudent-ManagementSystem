import { Settings } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export default function SettingsPage() {
  const { user, primaryRole } = useAuth();

  return (
    <div className="space-y-6">
      <div className="flex items-center gap-2">
        <Settings className="h-5 w-5 text-blue-600" />
        <h1 className="text-xl font-bold text-slate-900">Account Settings</h1>
      </div>

      <div className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm space-y-3 text-sm">
        <div><span className="font-semibold text-slate-700">Full Name:</span> {user?.fullName || '—'}</div>
        <div><span className="font-semibold text-slate-700">Username:</span> {user?.username || '—'}</div>
        <div><span className="font-semibold text-slate-700">Email:</span> {user?.email || '—'}</div>
        <div><span className="font-semibold text-slate-700">Role:</span> {primaryRole}</div>
      </div>
    </div>
  );
}
