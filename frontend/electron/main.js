const { app, BrowserWindow, ipcMain, safeStorage } = require('electron');
const fs = require('fs');
const path = require('path');

let mainWindow = null;

const ALLOWED_DEV_ORIGINS = new Set(['http://localhost:5173', 'http://127.0.0.1:5173']);

function getTokenStorePath() {
  return path.join(app.getPath('userData'), 'auth-session.enc');
}

function isTrustedSender(event) {
  const senderUrl = event?.senderFrame?.url || '';
  if (!senderUrl) return false;
  if (app.isPackaged) {
    return senderUrl.startsWith('file://');
  }
  try {
    const parsed = new URL(senderUrl);
    return ALLOWED_DEV_ORIGINS.has(parsed.origin) || parsed.protocol === 'file:';
  } catch {
    return false;
  }
}

function createMainWindow() {
  mainWindow = new BrowserWindow({
    width: 1360,
    height: 860,
    minWidth: 1024,
    minHeight: 700,
    frame: false,
    backgroundColor: '#F8FAFC',
    show: false,
    title: 'Smart Student Management System',
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      nodeIntegration: false,
      contextIsolation: true,
      sandbox: true,
      webSecurity: true,
      allowRunningInsecureContent: false,
    },
  });

  mainWindow.once('ready-to-show', () => {
    if (mainWindow) {
      mainWindow.show();
    }
  });

  mainWindow.on('maximize', () => {
    mainWindow?.webContents.send('window:maximized-changed', true);
  });

  mainWindow.on('unmaximize', () => {
    mainWindow?.webContents.send('window:maximized-changed', false);
  });

  mainWindow.webContents.setWindowOpenHandler(() => ({ action: 'deny' }));
  mainWindow.webContents.on('will-navigate', (event, targetUrl) => {
    if (app.isPackaged) {
      if (!targetUrl.startsWith('file://')) {
        event.preventDefault();
      }
    } else {
      try {
        const parsed = new URL(targetUrl);
        if (!ALLOWED_DEV_ORIGINS.has(parsed.origin)) {
          event.preventDefault();
        }
      } catch {
        event.preventDefault();
      }
    }
  });

  const devUrl = process.env.VITE_DEV_SERVER_URL || 'http://localhost:5173';
  if (!app.isPackaged && !process.env.ELECTRON_USE_DIST) {
    mainWindow.loadURL(devUrl);
  } else {
    mainWindow.loadFile(path.join(__dirname, '..', 'dist', 'index.html'));
  }

  mainWindow.on('closed', () => {
    mainWindow = null;
  });
}

function registerIpcHandlers() {
  ipcMain.handle('window:minimize', (event) => {
    if (!isTrustedSender(event)) return false;
    mainWindow?.minimize();
    return true;
  });

  ipcMain.handle('window:toggleMaximize', (event) => {
    if (!isTrustedSender(event)) return false;
    if (!mainWindow) return false;
    if (mainWindow.isMaximized()) {
      mainWindow.unmaximize();
    } else {
      mainWindow.maximize();
    }
    return mainWindow.isMaximized();
  });

  ipcMain.handle('window:close', (event) => {
    if (!isTrustedSender(event)) return false;
    mainWindow?.close();
    return true;
  });

  ipcMain.handle('window:isMaximized', (event) => {
    if (!isTrustedSender(event)) return false;
    return mainWindow ? mainWindow.isMaximized() : false;
  });

  ipcMain.handle('app:getInfo', (event) => {
    if (!isTrustedSender(event)) return null;
    return {
      name: 'Smart Student Management System',
      version: app.getVersion(),
      platform: process.platform,
      electronVersion: process.versions.electron,
      chromeVersion: process.versions.chrome,
      nodeVersion: process.versions.node,
    };
  });

  // Secure token storage using Electron safeStorage (OS DPAPI on Windows)
  ipcMain.handle('auth:saveTokens', (event, payload) => {
    if (!isTrustedSender(event)) return false;
    if (!payload || typeof payload.accessToken !== 'string' || typeof payload.refreshToken !== 'string') {
      return false;
    }
    const serialized = JSON.stringify({
      accessToken: payload.accessToken,
      refreshToken: payload.refreshToken,
    });
    const storePath = getTokenStorePath();
    if (safeStorage.isEncryptionAvailable()) {
      const encrypted = safeStorage.encryptString(serialized);
      fs.writeFileSync(storePath, encrypted);
    } else {
      fs.writeFileSync(storePath, Buffer.from(serialized, 'utf8'));
    }
    return true;
  });

  ipcMain.handle('auth:loadTokens', (event) => {
    if (!isTrustedSender(event)) return null;
    const storePath = getTokenStorePath();
    if (!fs.existsSync(storePath)) return null;
    try {
      const raw = fs.readFileSync(storePath);
      const json = safeStorage.isEncryptionAvailable()
        ? safeStorage.decryptString(raw)
        : raw.toString('utf8');
      const parsed = JSON.parse(json);
      if (typeof parsed?.accessToken === 'string' && typeof parsed?.refreshToken === 'string') {
        return parsed;
      }
      return null;
    } catch {
      return null;
    }
  });

  ipcMain.handle('auth:clearTokens', (event) => {
    if (!isTrustedSender(event)) return false;
    const storePath = getTokenStorePath();
    if (fs.existsSync(storePath)) {
      fs.unlinkSync(storePath);
    }
    return true;
  });
}

app.whenReady().then(() => {
  registerIpcHandlers();
  createMainWindow();

  app.on('activate', () => {
    if (BrowserWindow.getAllWindows().length === 0) {
      createMainWindow();
    }
  });
});

app.on('window-all-closed', () => {
  if (process.platform !== 'darwin') {
    app.quit();
  }
});
