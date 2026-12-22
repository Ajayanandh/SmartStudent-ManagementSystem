import { CheckCircle2, AlertCircle, Loader2 } from 'lucide-react';

export default function StatusBadge({ status }) {
  if (status === 'loading') {
    return (
      <span className="inline-flex items-center gap-1.5 rounded-full bg-slate-100 px-3 py-1 text-xs font-medium text-slate-700">
        <Loader2 className="h-3.5 w-3.5 animate-spin" />
        Checking backend...
      </span>
    );
  }

  if (status === 'UP') {
    return (
      <span className="inline-flex items-center gap-1.5 rounded-full bg-emerald-50 px-3 py-1 text-xs font-medium text-emerald-700 ring-1 ring-emerald-200">
        <CheckCircle2 className="h-3.5 w-3.5" />
        Backend UP
      </span>
    );
  }

  return (
    <span className="inline-flex items-center gap-1.5 rounded-full bg-amber-50 px-3 py-1 text-xs font-medium text-amber-800 ring-1 ring-amber-200">
      <AlertCircle className="h-3.5 w-3.5" />
      Backend Offline
    </span>
  );
}
