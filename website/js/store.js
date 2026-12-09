import { DEFAULT_MENU_ITEMS } from './catalog.js';

const STORAGE_KEYS = {
  menu: 'shalimar_menu_v1',
  orders: 'shalimar_orders_v1',
  waiters: 'shalimar_waiters_v1',
  feedback: 'shalimar_feedback_v1',
  auth: 'shalimar_auth_hashes_v1',
  prefs: 'shalimar_prefs_v1',
  firebaseCfg: 'shalimar_firebase_web_cfg_v1'
};

const CHANNEL_NAME = 'shalimar-live-sync-v1';

function safeParse(raw, fallback) {
  if (!raw) return fallback;
  try {
    return JSON.parse(raw);
  } catch {
    return fallback;
  }
}

export function generateId(prefix = 'id') {
  return `${prefix}_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 7)}`;
}

/**
 * SHA-256 hash using Web Crypto API so staff PINs are never stored in plaintext
 * and zero hardcoded default passwords exist anywhere in source code.
 */
export async function hashSecret(role, pin) {
  const payload = new TextEncoder().encode(`shalimar-chakwal::${role}::${String(pin).trim()}`);
  if (globalThis.crypto && globalThis.crypto.subtle) {
    const digest = await globalThis.crypto.subtle.digest('SHA-256', payload);
    return Array.from(new Uint8Array(digest))
      .map(b => b.toString(16).padStart(2, '0'))
      .join('');
  }
  // Deterministic fallback ONLY if opened over non-HTTPS file:// origin where crypto.subtle is restricted
  let h = 2166136261;
  for (const byte of payload) {
    h ^= byte;
    h = Math.imul(h, 16777619);
  }
  return `fnv_${(h >>> 0).toString(16)}`;
}

export function playOrderChime() {
  try {
    const AudioCtx = window.AudioContext || window.webkitAudioContext;
    if (!AudioCtx) return;
    const ctx = new AudioCtx();
    const notes = [880, 1174.66];
    notes.forEach((freq, idx) => {
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.type = 'sine';
      osc.frequency.value = freq;
      const start = ctx.currentTime + idx * 0.14;
      gain.gain.setValueAtTime(0.001, start);
      gain.gain.exponentialRampToValueAtTime(0.18, start + 0.02);
      gain.gain.exponentialRampToValueAtTime(0.001, start + 0.24);
      osc.connect(gain);
      gain.connect(ctx.destination);
      osc.start(start);
      osc.stop(start + 0.26);
    });
  } catch {
    // Ignore autoplay restrictions before first user gesture
  }
}

export function compressImageFile(file, maxWidth = 720, quality = 0.78) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onerror = () => reject(new Error('Could not read selected image file.'));
    reader.onload = () => {
      const img = new Image();
      img.onerror = () => reject(new Error('Invalid image file.'));
      img.onload = () => {
        const scale = Math.min(1, maxWidth / img.width);
        const canvas = document.createElement('canvas');
        canvas.width = Math.round(img.width * scale);
        canvas.height = Math.round(img.height * scale);
        const ctx = canvas.getContext('2d');
        ctx.drawImage(img, 0, 0, canvas.width, canvas.height);
        resolve(canvas.toDataURL('image/jpeg', quality));
      };
      img.src = reader.result;
    };
    reader.readAsDataURL(file);
  });
}

export class ShalimarStore {
  constructor() {
    this.listeners = new Set();
    this.channel = typeof BroadcastChannel !== 'undefined' ? new BroadcastChannel(CHANNEL_NAME) : null;
    this.firebaseMode = false;
    this.firebaseStatus = 'Local + Live Tab Sync';

    if (this.channel) {
      this.channel.onmessage = (event) => {
        this.emit(event.data || { type: 'SYNC' });
      };
    }
    window.addEventListener('storage', (event) => {
      if (Object.values(STORAGE_KEYS).includes(event.key)) {
        this.emit({ type: 'SYNC', key: event.key });
      }
    });
  }

  subscribe(fn) {
    this.listeners.add(fn);
    return () => this.listeners.delete(fn);
  }

  emit(payload) {
    this.listeners.forEach(fn => {
      try { fn(payload); } catch { /* noop */ }
    });
  }

  broadcast(payload) {
    this.emit(payload);
    if (this.channel) {
      try { this.channel.postMessage(payload); } catch { /* noop */ }
    }
  }

  // ---- Preferences ----
  getPrefs() {
    return safeParse(localStorage.getItem(STORAGE_KEYS.prefs), {
      lang: 'en',
      soundAlerts: true,
      orderCounter: 100
    });
  }

  savePrefs(patch) {
    const next = { ...this.getPrefs(), ...patch };
    localStorage.setItem(STORAGE_KEYS.prefs, JSON.stringify(next));
    return next;
  }

  // ---- Auth (First-time setup, SHA-256 hashed, zero hardcoded passwords) ----
  getAuthHashes() {
    return safeParse(localStorage.getItem(STORAGE_KEYS.auth), {
      ownerHash: null,
      waiterHash: null
    });
  }

  hasPin(role) {
    const hashes = this.getAuthHashes();
    return Boolean(role === 'owner' ? hashes.ownerHash : hashes.waiterHash);
  }

  async setPin(role, pin) {
    const cleaned = String(pin).trim();
    if (!/^\d{4,8}$/.test(cleaned)) {
      throw new Error('PIN must be 4 to 8 digits.');
    }
    const hashes = this.getAuthHashes();
    const digest = await hashSecret(role, cleaned);
    if (role === 'owner') hashes.ownerHash = digest;
    else hashes.waiterHash = digest;
    localStorage.setItem(STORAGE_KEYS.auth, JSON.stringify(hashes));
    this.broadcast({ type: 'AUTH_UPDATED', role });
  }

  async verifyPin(role, pin) {
    const hashes = this.getAuthHashes();
    const target = role === 'owner' ? hashes.ownerHash : hashes.waiterHash;
    if (!target) return false;
    const digest = await hashSecret(role, pin);
    return digest === target;
  }

  // ---- Menu ----
  getMenu() {
    const stored = safeParse(localStorage.getItem(STORAGE_KEYS.menu), null);
    if (Array.isArray(stored) && stored.length > 0) {
      return stored.sort((a, b) => (a.sortOrder || 999) - (b.sortOrder || 999));
    }
    const seeded = structuredClone(DEFAULT_MENU_ITEMS);
    localStorage.setItem(STORAGE_KEYS.menu, JSON.stringify(seeded));
    return seeded;
  }

  saveMenu(items) {
    localStorage.setItem(STORAGE_KEYS.menu, JSON.stringify(items));
    this.broadcast({ type: 'MENU_UPDATED' });
  }

  upsertMenuItem(item) {
    const list = this.getMenu();
    const idx = list.findIndex(m => m.id === item.id);
    if (idx >= 0) {
      list[idx] = { ...list[idx], ...item, updatedAt: new Date().toISOString() };
    } else {
      list.push({
        ...item,
        id: item.id || generateId('dish'),
        sortOrder: list.length + 1,
        createdAt: new Date().toISOString()
      });
    }
    this.saveMenu(list);
  }

  deleteMenuItem(id) {
    const list = this.getMenu().filter(m => m.id !== id);
    this.saveMenu(list);
  }

  resetDefaultMenu() {
    this.saveMenu(structuredClone(DEFAULT_MENU_ITEMS));
  }

  // ---- Orders ----
  getOrders() {
    const list = safeParse(localStorage.getItem(STORAGE_KEYS.orders), []);
    return list.sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime());
  }

  placeOrder({ tableNumber, customerName, notes, items, source }) {
    const prefs = this.getPrefs();
    const nextNum = (prefs.orderCounter || 100) + 1;
    this.savePrefs({ orderCounter: nextNum });

    const totalAmount = items.reduce((sum, l) => sum + l.unitPrice * l.quantity, 0);
    const order = {
      id: generateId('ord'),
      orderNumber: `SH-${nextNum}`,
      tableNumber: String(tableNumber).trim(),
      customerName: customerName ? String(customerName).trim() : '',
      notes: notes ? String(notes).trim() : '',
      source: source || 'DIRECT',
      status: 'PENDING',
      items,
      totalAmount,
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString()
    };

    const list = this.getOrders();
    list.unshift(order);
    localStorage.setItem(STORAGE_KEYS.orders, JSON.stringify(list));
    this.broadcast({ type: 'NEW_ORDER', order });
    return order;
  }

  updateOrderStatus(orderId, status) {
    const list = this.getOrders().map(o =>
      o.id === orderId ? { ...o, status, updatedAt: new Date().toISOString() } : o
    );
    localStorage.setItem(STORAGE_KEYS.orders, JSON.stringify(list));
    this.broadcast({ type: 'ORDER_STATUS', orderId, status });
  }

  // ---- Waiters ----
  getWaiters() {
    return safeParse(localStorage.getItem(STORAGE_KEYS.waiters), []);
  }

  addWaiter({ name, staffCode, phone, shift }) {
    const list = this.getWaiters();
    list.push({
      id: generateId('wt'),
      name: String(name).trim(),
      staffCode: String(staffCode).trim().toUpperCase(),
      phone: phone ? String(phone).trim() : '',
      shift: shift || 'FULL_DAY',
      active: true,
      createdAt: new Date().toISOString()
    });
    localStorage.setItem(STORAGE_KEYS.waiters, JSON.stringify(list));
    this.broadcast({ type: 'WAITERS_UPDATED' });
  }

  toggleWaiterActive(id) {
    const list = this.getWaiters().map(w => (w.id === id ? { ...w, active: !w.active } : w));
    localStorage.setItem(STORAGE_KEYS.waiters, JSON.stringify(list));
    this.broadcast({ type: 'WAITERS_UPDATED' });
  }

  deleteWaiter(id) {
    const list = this.getWaiters().filter(w => w.id !== id);
    localStorage.setItem(STORAGE_KEYS.waiters, JSON.stringify(list));
    this.broadcast({ type: 'WAITERS_UPDATED' });
  }

  // ---- Customer Feedback (SERVED orders only) ----
  getFeedback() {
    const list = safeParse(localStorage.getItem(STORAGE_KEYS.feedback), []);
    return list.sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime());
  }

  submitFeedback({ order, rating, comment, customerName }) {
    if (!order || order.status !== 'SERVED') {
      throw new Error('Feedback can only be submitted after an order is marked Served.');
    }
    const cleanRating = Math.max(1, Math.min(5, Math.round(Number(rating) || 0)));
    const existing = this.getFeedback();
    if (existing.some(f => f.orderId === order.id)) {
      throw new Error('Feedback was already submitted for this order.');
    }
    const itemsSummary = order.items.map(i => `${i.quantity}× ${i.nameEn}`).join(', ');
    const entry = {
      id: order.id,
      orderId: order.id,
      orderNumber: order.orderNumber,
      tableNumber: order.tableNumber,
      customerName: customerName ? String(customerName).trim() : (order.customerName || ''),
      rating: cleanRating,
      comment: comment ? String(comment).trim().slice(0, 400) : '',
      itemsSummary,
      createdAt: new Date().toISOString()
    };
    existing.unshift(entry);
    localStorage.setItem(STORAGE_KEYS.feedback, JSON.stringify(existing));
    this.broadcast({ type: 'FEEDBACK_UPDATED', feedback: entry });
    return entry;
  }

  deleteFeedback(id) {
    const list = this.getFeedback().filter(f => f.id !== id);
    localStorage.setItem(STORAGE_KEYS.feedback, JSON.stringify(list));
    this.broadcast({ type: 'FEEDBACK_UPDATED' });
  }

  // ---- Optional Firebase Web Config (never hardcoded) ----
  getFirebaseConfig() {
    return safeParse(localStorage.getItem(STORAGE_KEYS.firebaseCfg), null);
  }

  saveFirebaseConfig(cfg) {
    if (!cfg) {
      localStorage.removeItem(STORAGE_KEYS.firebaseCfg);
      this.firebaseMode = false;
      this.firebaseStatus = 'Local + Live Tab Sync';
      this.broadcast({ type: 'SYNC' });
      return;
    }
    localStorage.setItem(STORAGE_KEYS.firebaseCfg, JSON.stringify(cfg));
    this.firebaseStatus = `Configured (${cfg.projectId})`;
    this.broadcast({ type: 'SYNC' });
  }

  // ---- Analytics Helpers ----
  computeSalesSummary() {
    const orders = this.getOrders();
    const valid = orders.filter(o => o.status !== 'CANCELLED');
    const totalRevenue = valid.reduce((sum, o) => sum + (o.totalAmount || 0), 0);
    const catMap = {};
    for (const o of valid) {
      for (const line of o.items || []) {
        const key = line.category || 'OTHER';
        catMap[key] = (catMap[key] || 0) + line.unitPrice * line.quantity;
      }
    }
    return {
      totalOrders: orders.length,
      activeOrders: orders.filter(o => ['PENDING', 'PREPARING', 'READY'].includes(o.status)).length,
      pendingOrders: orders.filter(o => o.status === 'PENDING').length,
      preparingOrders: orders.filter(o => o.status === 'PREPARING').length,
      readyOrders: orders.filter(o => o.status === 'READY').length,
      servedOrders: orders.filter(o => o.status === 'SERVED').length,
      qrOrdersCount: orders.filter(o => o.source === 'QR_SCAN').length,
      totalRevenue,
      averageTicket: valid.length > 0 ? Math.round(totalRevenue / valid.length) : 0,
      categoryRevenue: Object.entries(catMap).sort((a, b) => b[1] - a[1])
    };
  }

  computeFeedbackSummary() {
    const list = this.getFeedback();
    const starCounts = { 5: 0, 4: 0, 3: 0, 2: 0, 1: 0 };
    const ratingsByOrderId = {};
    let sum = 0;
    for (const f of list) {
      const r = Math.max(1, Math.min(5, Number(f.rating) || 5));
      starCounts[r] = (starCounts[r] || 0) + 1;
      ratingsByOrderId[f.orderId] = r;
      sum += r;
    }
    return {
      totalReviews: list.length,
      averageRating: list.length > 0 ? sum / list.length : 0,
      starCounts,
      ratingsByOrderId
    };
  }
}
