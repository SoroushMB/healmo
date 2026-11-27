import type {
  CartItem,
  CreateInjuryReportRequest,
  LocalInjuryReport,
  LocalSyncStatus,
  LocalTelemetrySession,
  SensorPermissionsSnapshot,
  SyncTelemetryRequest,
  SyncTelemetryResponse,
  SyncTelemetrySessionInput,
  TelemetrySession,
  WorkoutGearItem,
} from "./types";

const DB_NAME = "healmo_device_vault_v1";
const DB_VERSION = 1;

const STORE_TELEMETRY = "telemetry_sessions";
const STORE_INJURIES = "injury_reports";
const STORE_CART = "gear_cart";
const STORE_PERMS = "sensor_permissions";

const FALLBACK_KEYS = {
  telemetry: "healmo_vault_telemetry_v1",
  injuries: "healmo_vault_injuries_v1",
  cart: "healmo_vault_cart_v1",
  perms: "healmo_vault_perms_v1",
} as const;

export const VAULT_UPDATED_EVENT = "healmo-vault-updated";

function emitVaultUpdate(scope: "telemetry" | "injuries" | "cart" | "perms") {
  if (typeof window === "undefined") return;
  try {
    window.dispatchEvent(new CustomEvent(VAULT_UPDATED_EVENT, { detail: { scope } }));
  } catch {
    // Ignore custom event errors
  }
}

function readLocalJson<T>(key: string, fallback: T): T {
  if (typeof window === "undefined") return fallback;
  try {
    const raw = window.localStorage.getItem(key);
    if (!raw) return fallback;
    return JSON.parse(raw) as T;
  } catch {
    return fallback;
  }
}

function writeLocalJson<T>(key: string, value: T): void {
  if (typeof window === "undefined") return;
  try {
    window.localStorage.setItem(key, JSON.stringify(value));
  } catch {
    // Ignore storage quota errors
  }
}

let dbPromise: Promise<IDBDatabase | null> | null = null;

function openVaultDb(): Promise<IDBDatabase | null> {
  if (typeof window === "undefined" || !("indexedDB" in window)) {
    return Promise.resolve(null);
  }
  if (dbPromise) return dbPromise;

  dbPromise = new Promise((resolve) => {
    try {
      const req = window.indexedDB.open(DB_NAME, DB_VERSION);
      req.onupgradeneeded = () => {
        const db = req.result;
        if (!db.objectStoreNames.contains(STORE_TELEMETRY)) {
          db.createObjectStore(STORE_TELEMETRY, { keyPath: "client_local_id" });
        }
        if (!db.objectStoreNames.contains(STORE_INJURIES)) {
          db.createObjectStore(STORE_INJURIES, { keyPath: "local_id" });
        }
        if (!db.objectStoreNames.contains(STORE_CART)) {
          db.createObjectStore(STORE_CART, { keyPath: "id" });
        }
        if (!db.objectStoreNames.contains(STORE_PERMS)) {
          db.createObjectStore(STORE_PERMS, { keyPath: "id" });
        }
      };
      req.onsuccess = () => resolve(req.result);
      req.onerror = () => resolve(null);
      req.onblocked = () => resolve(null);
    } catch {
      resolve(null);
    }
  });
  return dbPromise;
}

async function idbPut<T>(storeName: string, record: T): Promise<boolean> {
  const db = await openVaultDb();
  if (!db) return false;
  return new Promise((resolve) => {
    try {
      const tx = db.transaction(storeName, "readwrite");
      tx.objectStore(storeName).put(record);
      tx.oncomplete = () => resolve(true);
      tx.onerror = () => resolve(false);
    } catch {
      resolve(false);
    }
  });
}

async function idbGetAll<T>(storeName: string): Promise<T[] | null> {
  const db = await openVaultDb();
  if (!db) return null;
  return new Promise((resolve) => {
    try {
      const tx = db.transaction(storeName, "readonly");
      const req = tx.objectStore(storeName).getAll();
      req.onsuccess = () => resolve((req.result as T[]) || []);
      req.onerror = () => resolve(null);
    } catch {
      resolve(null);
    }
  });
}

async function idbGet<T>(storeName: string, key: string): Promise<T | null> {
  const db = await openVaultDb();
  if (!db) return null;
  return new Promise((resolve) => {
    try {
      const tx = db.transaction(storeName, "readonly");
      const req = tx.objectStore(storeName).get(key);
      req.onsuccess = () => resolve((req.result as T) || null);
      req.onerror = () => resolve(null);
    } catch {
      resolve(null);
    }
  });
}

export async function saveLocalTelemetrySession(
  session: SyncTelemetrySessionInput,
  syncStatus: LocalSyncStatus = "pending_sync",
  serverId?: number
): Promise<LocalTelemetrySession> {
  const record: LocalTelemetrySession = {
    ...session,
    sync_status: syncStatus,
    server_id: serverId,
    saved_at: new Date().toISOString(),
  };

  const ok = await idbPut(STORE_TELEMETRY, record);
  if (!ok) {
    const existing = readLocalJson<LocalTelemetrySession[]>(
      FALLBACK_KEYS.telemetry,
      []
    );
    const filtered = existing.filter(
      (s) => s.client_local_id !== record.client_local_id
    );
    writeLocalJson(FALLBACK_KEYS.telemetry, [record, ...filtered]);
  }
  emitVaultUpdate("telemetry");
  return record;
}

export async function listLocalTelemetrySessions(): Promise<
  LocalTelemetrySession[]
> {
  const idbRows = await idbGetAll<LocalTelemetrySession>(STORE_TELEMETRY);
  const rows =
    idbRows ?? readLocalJson<LocalTelemetrySession[]>(FALLBACK_KEYS.telemetry, []);
  return [...rows].sort((a, b) =>
    (b.ended_at || b.saved_at).localeCompare(a.ended_at || a.saved_at)
  );
}

export async function markTelemetrySessionsSynced(
  clientLocalIds: string[],
  serverSessions?: TelemetrySession[]
): Promise<void> {
  if (clientLocalIds.length === 0) return;
  const idSet = new Set(clientLocalIds);
  const serverByLocal = new Map<string, TelemetrySession>();
  for (const srv of serverSessions || []) {
    if (srv.client_local_id) {
      serverByLocal.set(srv.client_local_id, srv);
    }
  }

  const all = await listLocalTelemetrySessions();
  for (const row of all) {
    if (!idSet.has(row.client_local_id)) continue;
    const srv = serverByLocal.get(row.client_local_id);
    const updated: LocalTelemetrySession = {
      ...row,
      sync_status: "synced",
      server_id: srv?.id ?? row.server_id,
    };
    const ok = await idbPut(STORE_TELEMETRY, updated);
    if (!ok) {
      const fallbackRows = readLocalJson<LocalTelemetrySession[]>(
        FALLBACK_KEYS.telemetry,
        []
      ).map((r) => (r.client_local_id === row.client_local_id ? updated : r));
      writeLocalJson(FALLBACK_KEYS.telemetry, fallbackRows);
    }
  }
  emitVaultUpdate("telemetry");
}

export async function flushPendingTelemetryToCloud(
  syncFn: (req: SyncTelemetryRequest) => Promise<{ data: SyncTelemetryResponse }>
): Promise<{ syncedCount: number; sessions: TelemetrySession[] }> {
  const all = await listLocalTelemetrySessions();
  const pending = all.filter((s) => s.sync_status === "pending_sync");
  if (pending.length === 0) {
    return { syncedCount: 0, sessions: [] };
  }

  const payloadInputs: SyncTelemetrySessionInput[] = pending.map((p) => ({
    client_local_id: p.client_local_id,
    workout_id: p.workout_id,
    training_mode: p.training_mode,
    sport: p.sport,
    title: p.title,
    started_at: p.started_at,
    ended_at: p.ended_at,
    duration_sec: p.duration_sec,
    sensor_permissions: p.sensor_permissions,
    avg_hr: p.avg_hr,
    max_hr: p.max_hr,
    est_spo2: p.est_spo2,
    peak_g_force: p.peak_g_force,
    avg_cadence: p.avg_cadence,
    steps_count: p.steps_count,
    distance_km: p.distance_km,
    calories_kcal: p.calories_kcal,
    strain_score: p.strain_score,
    anomaly_detected: p.anomaly_detected,
    anomaly_summary: p.anomaly_summary,
    vital_samples: p.vital_samples,
    summary_metrics: p.summary_metrics,
    device_source: p.device_source,
    create_workout: p.create_workout,
    rpe: p.rpe,
    notes: p.notes,
  }));

  const { data } = await syncFn({ sessions: payloadInputs });
  await markTelemetrySessionsSynced(
    pending.map((p) => p.client_local_id),
    data.sessions
  );

  return {
    syncedCount: data.synced_count,
    sessions: data.sessions || [],
  };
}

export async function saveLocalInjuryReport(
  report: CreateInjuryReportRequest,
  localId?: string,
  syncStatus: LocalSyncStatus = "pending_sync",
  serverId?: number
): Promise<LocalInjuryReport> {
  const id =
    localId ||
    report.client_local_id ||
    `local-inj-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`;
  const record: LocalInjuryReport = {
    ...report,
    local_id: id,
    sync_status: syncStatus,
    server_id: serverId,
    created_at: new Date().toISOString(),
  };

  const ok = await idbPut(STORE_INJURIES, record);
  if (!ok) {
    const existing = readLocalJson<LocalInjuryReport[]>(
      FALLBACK_KEYS.injuries,
      []
    );
    const filtered = existing.filter((r) => r.local_id !== record.local_id);
    writeLocalJson(FALLBACK_KEYS.injuries, [record, ...filtered]);
  }
  emitVaultUpdate("injuries");
  return record;
}

export async function listLocalInjuryReports(): Promise<LocalInjuryReport[]> {
  const idbRows = await idbGetAll<LocalInjuryReport>(STORE_INJURIES);
  const rows =
    idbRows ?? readLocalJson<LocalInjuryReport[]>(FALLBACK_KEYS.injuries, []);
  return [...rows].sort((a, b) => b.created_at.localeCompare(a.created_at));
}

export async function markInjurySynced(
  localId: string,
  serverId?: number
): Promise<void> {
  const all = await listLocalInjuryReports();
  const target = all.find((r) => r.local_id === localId);
  if (!target) return;
  const updated: LocalInjuryReport = {
    ...target,
    sync_status: "synced",
    server_id: serverId ?? target.server_id,
  };
  const ok = await idbPut(STORE_INJURIES, updated);
  if (!ok) {
    const fallbackRows = readLocalJson<LocalInjuryReport[]>(
      FALLBACK_KEYS.injuries,
      []
    ).map((r) => (r.local_id === localId ? updated : r));
    writeLocalJson(FALLBACK_KEYS.injuries, fallbackRows);
  }
  emitVaultUpdate("injuries");
}

interface StoredCartRecord {
  id: string;
  items: CartItem[];
  updated_at: string;
}

export async function loadGearCart(): Promise<CartItem[]> {
  const rec = await idbGet<StoredCartRecord>(STORE_CART, "cart");
  if (rec && Array.isArray(rec.items)) {
    return rec.items;
  }
  return readLocalJson<CartItem[]>(FALLBACK_KEYS.cart, []);
}

export async function saveGearCart(items: CartItem[]): Promise<void> {
  const rec: StoredCartRecord = {
    id: "cart",
    items,
    updated_at: new Date().toISOString(),
  };
  const ok = await idbPut(STORE_CART, rec);
  writeLocalJson(FALLBACK_KEYS.cart, items);
  if (!ok) {
    // Already persisted to localStorage fallback
  }
  emitVaultUpdate("cart");
}

export async function addGearToCart(
  gear: WorkoutGearItem,
  quantity = 1
): Promise<CartItem[]> {
  const current = await loadGearCart();
  const idx = current.findIndex((c) => c.gear.id === gear.id);
  let next: CartItem[];
  if (idx >= 0) {
    next = current.map((c, i) =>
      i === idx ? { ...c, quantity: c.quantity + quantity } : c
    );
  } else {
    next = [...current, { gear, quantity }];
  }
  await saveGearCart(next);
  return next;
}

export async function clearGearCart(): Promise<void> {
  await saveGearCart([]);
}

interface StoredPermRecord {
  id: string;
  permissions: SensorPermissionsSnapshot;
  updated_at: string;
}

export async function saveVaultSensorPermissions(
  permissions: SensorPermissionsSnapshot
): Promise<void> {
  const rec: StoredPermRecord = {
    id: "current",
    permissions,
    updated_at: new Date().toISOString(),
  };
  await idbPut(STORE_PERMS, rec);
  writeLocalJson(FALLBACK_KEYS.perms, permissions);
  emitVaultUpdate("perms");
}

export async function loadVaultSensorPermissions(): Promise<SensorPermissionsSnapshot | null> {
  const rec = await idbGet<StoredPermRecord>(STORE_PERMS, "current");
  if (rec?.permissions) return rec.permissions;
  return readLocalJson<SensorPermissionsSnapshot | null>(
    FALLBACK_KEYS.perms,
    null
  );
}
