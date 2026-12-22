import { useEffect, useState } from 'react';
import { Server, Layers, ShieldCheck } from 'lucide-react';
import StatusBadge from '../components/StatusBadge';
import { fetchHealthStatus } from '../services/apiClient';

export default function HomePage() {
  const [healthStatus, setHealthStatus] = useState('loading');

  useEffect(() => {
    let active = true;
    fetchHealthStatus()
      .then((data) => {
        if (active) {
          setHealthStatus(data?.status === 'UP' ? 'UP' : 'DOWN');
        }
      })
      .catch(() => {
        if (active) {
          setHealthStatus('DOWN');
        }
      });

    return () => {
      active = false;
    };
  }, []);

  return (
    <div className="space-y-8">
      <section className="rounded-2xl border border-slate-200 bg-white p-8 shadow-sm">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <h2 className="text-2xl font-bold tracking-tight text-slate-900">
              System Architecture Ready
            </h2>
            <p className="mt-1 text-sm text-slate-600">
              React + Vite + Tailwind CSS frontend initialized for Admin, Faculty, and Student workflows.
            </p>
          </div>
          <StatusBadge status={healthStatus} />
        </div>
      </section>

      <section className="grid gap-5 sm:grid-cols-3">
        <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <Layers className="h-5 w-5 text-indigo-600" />
          <h3 className="mt-3 text-sm font-semibold text-slate-900">Modular Frontend</h3>
          <p className="mt-1 text-xs text-slate-600">
            Organized into layouts, pages, components, services, hooks, context, and utils.
          </p>
        </div>

        <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <Server className="h-5 w-5 text-indigo-600" />
          <h3 className="mt-3 text-sm font-semibold text-slate-900">REST API Ready</h3>
          <p className="mt-1 text-xs text-slate-600">
            Axios client configured with Vite proxy to communicate with Spring Boot on port 8080.
          </p>
        </div>

        <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <ShieldCheck className="h-5 w-5 text-indigo-600" />
          <h3 className="mt-3 text-sm font-semibold text-slate-900">Phase 2 Ready</h3>
          <p className="mt-1 text-xs text-slate-600">
            Prepared for role-based JWT authentication, dashboards, and academic analytics.
          </p>
        </div>
      </section>
    </div>
  );
}
