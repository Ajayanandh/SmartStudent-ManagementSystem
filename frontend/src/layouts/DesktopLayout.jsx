import { useEffect, useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import {
  LayoutDashboard,
  Users,
  UserCheck,
  Building2,
  BookOpen,
  CalendarCheck,
  Award,
  Bell,
  Settings,
  LogOut,
  ChevronLeft,
  ChevronRight,
  GraduationCap,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { notificationService } from '../services/marksService';
import TitleBar from '../components/TitleBar';

const NAV_ITEMS = [
  { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard, roles: ['ADMIN', 'FACULTY', 'STUDENT'] },
  { to: '/students', label: 'Students', icon: Users, roles: ['ADMIN', 'FACULTY'] },
  { to: '/faculty', label: 'Faculty', icon: UserCheck, roles: ['ADMIN', 'FACULTY'] },
  { to: '/departments', label: 'Departments', icon: Building2, roles: ['ADMIN', 'FACULTY', 'STUDENT'] },
  { to: '/courses', label: 'Courses', icon: BookOpen, roles: ['ADMIN', 'FACULTY', 'STUDENT'] },
  { to: '/attendance', label: 'Attendance', icon: CalendarCheck, roles: ['ADMIN', 'FACULTY', 'STUDENT'] },
  { to: '/marks', label: 'Marks & Exams', icon: Award, roles: ['ADMIN', 'FACULTY', 'STUDENT'] },
  { to: '/notifications', label: 'Notifications', icon: Bell, roles: ['ADMIN', 'FACULTY', 'STUDENT'] },
  { to: '/settings', label: 'Settings', icon: Settings, roles: ['ADMIN', 'FACULTY', 'STUDENT'] },
];

export default function DesktopLayout() {
  const { user, primaryRole, logout } = useAuth();
  const [collapsed, setCollapsed] = useState(false);
  const [unreadCount, setUnreadCount] = useState(0);
  const navigate = useNavigate();

  useEffect(() => {
    let active = true;
    notificationService.unreadCount()
      .then((count) => {
        if (active) setUnreadCount(count);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, []);

  const allowedItems = NAV_ITEMS.filter((item) =>
    item.roles.some((r) => user?.roles?.includes(r))
  );

  const handleLogout = async () => {
    await logout();
    navigate('/login', { replace: true });
  };

  return (
    <div className="flex h-screen flex-col overflow-hidden bg-slate-50 text-slate-900">
      <TitleBar />

      <div className="flex flex-1 overflow-hidden">
        <aside
          className={`flex flex-col border-r border-slate-200 bg-white transition-all duration-200 ${
            collapsed ? 'w-16' : 'w-60'
          }`}
        >
          <div className="flex h-14 items-center justify-between border-b border-slate-200 px-3">
            {!collapsed && (
              <div className="flex items-center gap-2">
                <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-blue-600 text-white">
                  <GraduationCap className="h-4 w-4" />
                </div>
                <span className="text-sm font-bold tracking-tight text-slate-900">
                  SmartStudent
                </span>
              </div>
            )}
            <button
              type="button"
              onClick={() => setCollapsed((c) => !c)}
              className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 hover:text-slate-900"
              title={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
            >
              {collapsed ? <ChevronRight className="h-4 w-4" /> : <ChevronLeft className="h-4 w-4" />}
            </button>
          </div>

          <nav className="flex-1 space-y-1 overflow-y-auto p-2">
            {allowedItems.map((item) => {
              const Icon = item.icon;
              return (
                <NavLink
                  key={item.to}
                  to={item.to}
                  className={({ isActive }) =>
                    `flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-colors ${
                      isActive
                        ? 'bg-blue-50 text-blue-700'
                        : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
                    }`
                  }
                >
                  <Icon className="h-4 w-4 shrink-0" />
                  {!collapsed && <span className="truncate">{item.label}</span>}
                </NavLink>
              );
            })}
          </nav>

          <div className="border-t border-slate-200 p-2">
            <button
              type="button"
              onClick={handleLogout}
              className="flex w-full items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium text-red-600 hover:bg-red-50"
            >
              <LogOut className="h-4 w-4 shrink-0" />
              {!collapsed && <span>Sign Out</span>}
            </button>
          </div>
        </aside>

        <div className="flex flex-1 flex-col overflow-hidden">
          <header className="flex h-14 items-center justify-between border-b border-slate-200 bg-white px-6">
            <div>
              <span className="inline-flex items-center rounded-md bg-blue-50 px-2.5 py-1 text-xs font-semibold text-blue-700">
                {primaryRole} PORTAL
              </span>
            </div>

            <div className="flex items-center gap-4">
              <button
                type="button"
                onClick={() => navigate('/notifications')}
                className="relative rounded-lg p-2 text-slate-600 hover:bg-slate-100"
                title="Notifications"
              >
                <Bell className="h-4 w-4" />
                {unreadCount > 0 && (
                  <span className="absolute right-1 top-1 flex h-4 min-w-4 items-center justify-center rounded-full bg-red-600 px-1 text-[10px] font-bold text-white">
                    {unreadCount}
                  </span>
                )}
              </button>

              <div className="flex items-center gap-2.5 border-l border-slate-200 pl-4">
                <div className="flex h-8 w-8 items-center justify-center rounded-full bg-blue-600 text-xs font-bold text-white">
                  {user?.fullName?.charAt(0)?.toUpperCase() || 'U'}
                </div>
                <div className="leading-tight">
                  <p className="text-xs font-semibold text-slate-900">{user?.fullName}</p>
                  <p className="text-[11px] text-slate-500">{user?.email}</p>
                </div>
              </div>
            </div>
          </header>

          <main className="flex-1 overflow-y-auto p-6">
            <Outlet />
          </main>
        </div>
      </div>
    </div>
  );
}
