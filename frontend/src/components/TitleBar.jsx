import { useEffect, useState } from 'react';
import { GraduationCap, Minus, Square, Copy, X } from 'lucide-react';

export default function TitleBar() {
  const [maximized, setMaximized] = useState(false);
  const isElectron = Boolean(window.electronAPI?.isElectron);

  useEffect(() => {
    if (!isElectron) return;
    window.electronAPI.isMaximized?.().then(setMaximized).catch(() => {});
    const unsubscribe = window.electronAPI.onMaximizedChange?.(setMaximized);
    return () => unsubscribe?.();
  }, [isElectron]);

  if (!isElectron) return null;

  return (
    <div className="electron-drag flex h-9 select-none items-center justify-between border-b border-slate-200 bg-white px-3">
      <div className="flex items-center gap-2">
        <div className="flex h-5 w-5 items-center justify-center rounded bg-blue-600 text-white">
          <GraduationCap className="h-3.5 w-3.5" />
        </div>
        <span className="text-xs font-semibold text-slate-700">
          Smart Student Management System
        </span>
      </div>

      <div className="electron-no-drag flex items-center">
        <button
          type="button"
          aria-label="Minimize window"
          onClick={() => window.electronAPI.minimizeWindow()}
          className="flex h-9 w-11 items-center justify-center text-slate-500 hover:bg-slate-100 hover:text-slate-900"
        >
          <Minus className="h-3.5 w-3.5" />
        </button>
        <button
          type="button"
          aria-label="Maximize or restore window"
          onClick={() => window.electronAPI.toggleMaximizeWindow()}
          className="flex h-9 w-11 items-center justify-center text-slate-500 hover:bg-slate-100 hover:text-slate-900"
        >
          {maximized ? <Copy className="h-3 w-3" /> : <Square className="h-3 w-3" />}
        </button>
        <button
          type="button"
          aria-label="Close window"
          onClick={() => window.electronAPI.closeWindow()}
          className="flex h-9 w-11 items-center justify-center text-slate-500 hover:bg-red-600 hover:text-white"
        >
          <X className="h-4 w-4" />
        </button>
      </div>
    </div>
  );
}
