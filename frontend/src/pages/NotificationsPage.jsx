import { useCallback, useEffect, useState } from 'react';
import { Bell, CheckCheck, Send } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { notificationService } from '../services/marksService';
import { extractApiError } from '../services/api';

export default function NotificationsPage() {
  const { primaryRole } = useAuth();
  const isStaff = primaryRole === 'ADMIN' || primaryRole === 'FACULTY';
  const [items, setItems] = useState([]);
  const [form, setForm] = useState({ targetRole: 'STUDENT', title: '', message: '', notificationType: 'ACADEMIC' });
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const data = await notificationService.list();
      setItems(data || []);
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { load(); }, [load]);

  const handleSend = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await notificationService.create(form);
      setForm({ targetRole: 'STUDENT', title: '', message: '', notificationType: 'ACADEMIC' });
      load();
    } catch (err) {
      setError(extractApiError(err));
    }
  };

  const handleMarkRead = async (id) => {
    await notificationService.markRead(id);
    load();
  };

  const handleMarkAll = async () => {
    await notificationService.markAllRead();
    load();
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-2">
          <Bell className="h-5 w-5 text-blue-600" />
          <h1 className="text-xl font-bold text-slate-900">Notifications</h1>
        </div>
        <button onClick={handleMarkAll} className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50">
          <CheckCheck className="h-4 w-4" /> Mark all read
        </button>
      </div>

      {error && <div className="rounded-lg border border-red-200 bg-red-50 p-3 text-xs text-red-700">{error}</div>}

      {isStaff && (
        <form onSubmit={handleSend} className="grid gap-3 rounded-xl border border-slate-200 bg-white p-4 sm:grid-cols-4">
          <select value={form.targetRole} onChange={(e) => setForm({ ...form, targetRole: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2 text-sm">
            <option value="STUDENT">All Students</option>
            <option value="FACULTY">All Faculty</option>
            <option value="ADMIN">All Admins</option>
          </select>
          <input required placeholder="Title" value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2 text-sm" />
          <input required placeholder="Message" value={form.message} onChange={(e) => setForm({ ...form, message: e.target.value })} className="rounded-lg border border-slate-200 px-3 py-2 text-sm" />
          <button type="submit" className="inline-flex items-center justify-center gap-1.5 rounded-lg bg-blue-600 px-4 py-2 text-sm font-semibold text-white hover:bg-blue-700">
            <Send className="h-4 w-4" /> Send
          </button>
        </form>
      )}

      <div className="space-y-3">
        {loading ? (
          <div className="text-sm text-slate-500">Loading...</div>
        ) : items.length === 0 ? (
          <div className="rounded-xl border border-slate-200 bg-white p-6 text-center text-sm text-slate-500">No notifications.</div>
        ) : items.map((n) => (
          <div key={n.id} className={`flex items-start justify-between gap-4 rounded-xl border p-4 ${n.read ? 'border-slate-200 bg-white' : 'border-blue-200 bg-blue-50/40'}`}>
            <div>
              <div className="flex items-center gap-2">
                <span className="text-sm font-semibold text-slate-900">{n.title}</span>
                <span className="rounded bg-slate-100 px-2 py-0.5 text-[10px] font-semibold text-slate-600">{n.notificationType}</span>
              </div>
              <p className="mt-1 text-sm text-slate-600">{n.message}</p>
            </div>
            {!n.read && (
              <button onClick={() => handleMarkRead(n.id)} className="shrink-0 rounded-lg bg-blue-600 px-2.5 py-1 text-xs font-semibold text-white hover:bg-blue-700">
                Mark read
              </button>
            )}
          </div>
        ))}
      </div>
    </div>
  );
}
