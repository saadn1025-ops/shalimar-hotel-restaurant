import {
  BUILTIN_IMAGES,
  CATEGORIES,
  IMAGE_OPTIONS,
  LIVE_SITE_URL,
  PRAISE_CHIPS,
  RESTAURANT_INFO,
  categoryLabel,
  escapeHtml,
  formatPkr,
  resolveDishImage,
  statusLabel,
  tr
} from './catalog.js';
import { renderQrToCanvas } from './qrcode.js';
import { ShalimarStore, compressImageFile, playOrderChime } from './store.js';

const store = new ShalimarStore();

const state = {
  view: 'home',
  lang: store.getPrefs().lang || 'en',
  soundAlerts: store.getPrefs().soundAlerts !== false,
  selectedCategory: 'ALL',
  searchQuery: '',
  portionByDish: {},
  cart: [],
  activeTable: '',
  orderSource: 'DIRECT',
  qrTableInput: 'Table 1',
  waiterUnlocked: false,
  ownerUnlocked: false,
  waiterFilter: 'ALL',
  ownerTab: 'sales',
  newOrderIds: new Set(),
  latestAlert: null,
  alertTimer: null,
  scannerStream: null,
  scannerLoopId: null
};

// ---------- Helpers ----------
function getBaseSiteUrl() {
  if (location.protocol === 'https:' && location.hostname.endsWith('github.io')) {
    return `${location.origin}${location.pathname.replace(/index\.html$/, '')}`;
  }
  return LIVE_SITE_URL;
}

function buildTableQrUrl(tableName) {
  const base = getBaseSiteUrl();
  const clean = encodeURIComponent(String(tableName || 'Table 1').trim() || 'Table 1');
  return `${base}?table=${clean}#menu`;
}

function showToast(msg) {
  const el = document.getElementById('toast');
  el.textContent = msg;
  el.classList.remove('hidden');
  clearTimeout(el._t);
  el._t = setTimeout(() => el.classList.add('hidden'), 3200);
}

function formatTime(iso) {
  if (!iso) return '';
  try {
    return new Date(iso).toLocaleString(state.lang === 'ur' ? 'ur-PK' : 'en-PK', {
      day: '2-digit',
      month: 'short',
      hour: '2-digit',
      minute: '2-digit'
    });
  } catch {
    return iso;
  }
}

function starsString(rating) {
  const r = Math.max(0, Math.min(5, Math.round(Number(rating) || 0)));
  return '★'.repeat(r) + '☆'.repeat(5 - r);
}

function stopScanner() {
  if (state.scannerLoopId) {
    cancelAnimationFrame(state.scannerLoopId);
    state.scannerLoopId = null;
  }
  if (state.scannerStream) {
    state.scannerStream.getTracks().forEach(t => t.stop());
    state.scannerStream = null;
  }
}

// ---------- URL Deep Link Parsing (?table=Table+5) ----------
function parseInitialUrl() {
  const params = new URLSearchParams(location.search);
  const table = params.get('table');
  if (table && table.trim()) {
    state.activeTable = table.trim().slice(0, 32);
    state.qrTableInput = state.activeTable;
    state.orderSource = 'QR_SCAN';
    state.view = 'menu';
    return;
  }
  const hash = location.hash.replace('#', '');
  if (['home', 'menu', 'specials', 'qr', 'waiter', 'owner'].includes(hash)) {
    state.view = hash;
  }
}

// ---------- Real-Time Alert Banner ----------
function showLiveOrderAlert(order) {
  state.latestAlert = order;
  const banner = document.getElementById('live-alert-banner');
  const title = document.getElementById('live-alert-title');
  const sub = document.getElementById('live-alert-sub');
  const openBtn = document.getElementById('live-alert-open');
  const qrTag = order.source === 'QR_SCAN' ? ' (QR)' : '';
  title.textContent = tr(
    state.lang,
    `NEW ORDER • ${order.tableNumber}${qrTag}`,
    `نیا آرڈر • ${order.tableNumber}${qrTag}`
  );
  const summary = (order.items || []).map(i => `${i.quantity}× ${state.lang === 'ur' ? i.nameUr : i.nameEn}`).join(', ');
  sub.textContent = `${order.orderNumber}: ${summary} • ${formatPkr(order.totalAmount, state.lang)}`;
  openBtn.textContent = tr(state.lang, 'Waiter View', 'ویٹر ویو');
  banner.classList.remove('hidden');

  if (state.soundAlerts) playOrderChime();
  clearTimeout(state.alertTimer);
  state.alertTimer = setTimeout(() => {
    banner.classList.add('hidden');
  }, 7500);
}

// ---------- Cart Helpers ----------
function addToCart(dishId, portionOverride = null) {
  const menu = store.getMenu();
  const item = menu.find(d => d.id === dishId);
  if (!item || !item.available) return;
  if (!item.priceConfirmed) {
    showToast(tr(state.lang, 'Price awaiting confirmation from Owner Malik Nazir.', 'قیمت کی تصدیق ملک نذیر کریں گے۔'));
    return;
  }
  const hasHalf = item.halfPrice !== null && item.halfPrice !== undefined && Number(item.halfPrice) > 0;
  const portion = portionOverride || (state.portionByDish[dishId] === 'HALF' && hasHalf ? 'HALF' : 'FULL');
  const unitPrice = portion === 'HALF' && hasHalf ? Number(item.halfPrice) : Number(item.fullPrice);
  const key = `${dishId}_${portion}`;
  const existing = state.cart.find(c => c.key === key);
  if (existing) {
    existing.quantity += 1;
  } else {
    state.cart.push({
      key,
      dishId: item.id,
      nameEn: item.nameEn,
      nameUr: item.nameUr,
      category: item.category,
      portion,
      unitPrice,
      quantity: 1,
      image: resolveDishImage(item)
    });
  }
  updateHeaderState();
  showToast(
    tr(
      state.lang,
      `Added ${item.nameEn} (${portion === 'HALF' ? 'Half' : 'Full'}) to order`,
      `${item.nameUr} آرڈر میں شامل ہو گیا`
    )
  );
}

function updateCartQty(key, delta) {
  const idx = state.cart.findIndex(c => c.key === key);
  if (idx < 0) return;
  state.cart[idx].quantity += delta;
  if (state.cart[idx].quantity <= 0) state.cart.splice(idx, 1);
  updateHeaderState();
  renderCartDrawer();
}

// ---------- Header & Chrome Sync ----------
function updateHeaderState() {
  const l = state.lang;
  document.documentElement.lang = l;
  document.body.classList.toggle('rtl', l === 'ur');

  document.getElementById('top-tagline').textContent =
    `${tr(l, RESTAURANT_INFO.taglineEn, RESTAURANT_INFO.taglineUr)} — ${tr(l, RESTAURANT_INFO.cityEn, RESTAURANT_INFO.cityUr)}`;
  document.getElementById('top-owner-pill').textContent =
    `👑 ${tr(l, `Owner: ${RESTAURANT_INFO.ownerEn}`, `مالک: ${RESTAURANT_INFO.ownerUr}`)}`;
  document.getElementById('brand-title').textContent = tr(l, RESTAURANT_INFO.nameEn, RESTAURANT_INFO.nameUr);
  document.getElementById('brand-sub').textContent =
    `${tr(l, RESTAURANT_INFO.cityEn, RESTAURANT_INFO.cityUr)} • ${tr(l, RESTAURANT_INFO.ownerEn, RESTAURANT_INFO.ownerUr)}`;

  document.getElementById('nav-home').textContent = tr(l, 'Home', 'ہوم');
  document.getElementById('nav-menu').textContent = tr(l, 'Our Menu', 'مینو');
  document.getElementById('nav-specials').textContent = tr(l, "Today's Special", 'آج کی خاص ڈشز');
  document.getElementById('nav-qr').textContent = tr(l, 'QR Menu', 'کیو آر مینو');
  document.getElementById('nav-waiter').textContent = tr(l, 'Waiter', 'ویٹر');
  document.getElementById('nav-owner').textContent = tr(l, 'Owner', 'اونر');
  document.getElementById('lang-toggle').textContent = l === 'en' ? 'اردو' : 'English';
  document.getElementById('cart-label-text').textContent = tr(l, 'Order', 'آرڈر');

  const totalCount = state.cart.reduce((s, c) => s + c.quantity, 0);
  document.getElementById('cart-count').textContent = String(totalCount);

  document.querySelectorAll('[data-view]').forEach(btn => {
    if (btn.classList.contains('nav-btn')) {
      btn.classList.toggle('active', btn.dataset.view === state.view);
    }
  });

  const tb = document.getElementById('table-banner');
  if (state.activeTable) {
    tb.classList.remove('hidden');
    document.getElementById('table-banner-text').innerHTML =
      `<strong>${escapeHtml(tr(l, 'QR Table Active:', 'کیو آر ٹیبل فعال:'))}</strong> ${escapeHtml(state.activeTable)} — ${escapeHtml(tr(l, 'No login required. Add dishes & submit your order directly to the kitchen.', 'لاگ ان کی ضرورت نہیں۔ ڈشز منتخب کریں اور براہ راست آرڈر بھیجیں۔'))}`;
    document.getElementById('clear-table-btn').textContent = tr(l, 'Change Table', 'ٹیبل بدلیں');
  } else {
    tb.classList.add('hidden');
  }

  document.getElementById('footer-name').textContent = tr(l, RESTAURANT_INFO.nameEn, RESTAURANT_INFO.nameUr);
  document.getElementById('footer-city').textContent = tr(l, RESTAURANT_INFO.cityEn, RESTAURANT_INFO.cityUr);
  document.getElementById('footer-owner').textContent = tr(
    l,
    'Owner: Malik Nazir — Authentic Pakistani family hospitality in Chakwal.',
    'مالک: ملک نذیر — چکوال میں مستند پاکستانی فیملی مہمان نوازی۔'
  );
  document.getElementById('footer-thanks').textContent = tr(
    l,
    'Thank you for visiting Shalimar Hotel & Family Restaurant',
    'شالیمار ہوٹل اینڈ فیملی ریسٹورنٹ تشریف لانے کا شکریہ'
  );
  document.getElementById('sync-status-text').textContent = `● ${store.firebaseStatus}`;
}

function setView(view) {
  stopScanner();
  state.view = view;
  if (view !== 'home') {
    history.replaceState(null, '', `${location.search}#${view}`);
  } else {
    history.replaceState(null, '', `${location.search}#home`);
  }
  document.getElementById('mobile-drawer-nav').classList.remove('open');
  document.getElementById('mobile-menu-toggle').setAttribute('aria-expanded', 'false');
  render();
  window.scrollTo({ top: 0, behavior: 'smooth' });
}

// ---------- Reusable Card Templates ----------
function renderSpecialCardHtml(item) {
  const l = state.lang;
  const name = l === 'ur' ? item.nameUr : item.nameEn;
  const img = resolveDishImage(item);
  const hasHalf = item.halfPrice !== null && Number(item.halfPrice) > 0;
  const priceLine = item.priceConfirmed
    ? `${formatPkr(item.fullPrice, l)} / ${tr(l, 'Full', 'فل')}${hasHalf ? `<br>${formatPkr(item.halfPrice, l)} / ${tr(l, 'Half', 'ہاف')}` : ''}`
    : `<span style="color:#92400e;">${escapeHtml(tr(l, 'Confirm price with owner', 'قیمت کی تصدیق زیر التواء'))}</span>`;

  return `
    <article class="special-card">
      <div class="special-img-wrap">
        <img src="${escapeHtml(img)}" alt="${escapeHtml(item.nameEn)}" loading="lazy">
        <span class="badge-special">&#9733; ${escapeHtml(tr(l, "Today's Special", 'خاص ڈش'))}</span>
      </div>
      <div class="special-body">
        <h3 class="special-name">${escapeHtml(name)}</h3>
        <div class="special-price">${priceLine}</div>
        <div style="margin-top:auto;padding-top:6px;">
          ${item.available && item.priceConfirmed
            ? `<button class="btn btn-maroon btn-sm" style="width:100%;" data-add-dish="${escapeHtml(item.id)}" type="button">&#128722; ${escapeHtml(tr(l, 'Add to Order', 'آرڈر میں شامل کریں'))}</button>`
            : `<button class="btn btn-sm" style="width:100%;background:#d6c4a4;color:#4a0912;" disabled type="button">${escapeHtml(!item.available ? tr(l, 'Sold Out', 'ختم') : tr(l, 'Price Pending', 'قیمت زیر التواء'))}</button>`
          }
        </div>
      </div>
    </article>
  `;
}

function renderDishCardHtml(item) {
  const l = state.lang;
  const mainName = l === 'ur' ? item.nameUr : item.nameEn;
  const altName = l === 'ur' ? item.nameEn : item.nameUr;
  const desc = l === 'ur' ? item.descriptionUr : item.descriptionEn;
  const img = resolveDishImage(item);
  const hasHalf = item.halfPrice !== null && item.halfPrice !== undefined && Number(item.halfPrice) > 0;
  const selectedPortion = state.portionByDish[item.id] === 'HALF' && hasHalf ? 'HALF' : 'FULL';

  return `
    <article class="dish-card ${item.available ? '' : 'sold-out'}">
      <div class="dish-img-wrap">
        <img src="${escapeHtml(img)}" alt="${escapeHtml(item.nameEn)}" loading="lazy">
        ${item.featuredSpecial ? `<span class="badge-special">&#9733; ${escapeHtml(tr(l, 'Special', 'خاص'))}</span>` : ''}
        <span class="dish-cat-badge">${escapeHtml(categoryLabel(item.category, l))}</span>
      </div>
      <div class="dish-body">
        <div class="dish-header">
          <div>
            <h3 class="dish-name">${escapeHtml(mainName)}</h3>
            <div class="dish-alt-name">${escapeHtml(altName)}</div>
          </div>
          ${!item.available ? `<span class="status-badge status-CANCELLED">${escapeHtml(tr(l, 'Sold Out', 'ختم'))}</span>` : ''}
        </div>
        <p class="dish-desc">${escapeHtml(desc || '')}</p>
        <div class="price-box">
          ${item.priceConfirmed
            ? `
              <button type="button" class="price-pill ${selectedPortion === 'FULL' ? 'selected' : ''}" data-portion-dish="${escapeHtml(item.id)}" data-portion="FULL">
                ${escapeHtml(tr(l, 'Full', 'فل'))}: ${escapeHtml(formatPkr(item.fullPrice, l))}
              </button>
              ${hasHalf ? `
                <button type="button" class="price-pill ${selectedPortion === 'HALF' ? 'selected' : ''}" data-portion-dish="${escapeHtml(item.id)}" data-portion="HALF">
                  ${escapeHtml(tr(l, 'Half', 'ہاف'))}: ${escapeHtml(formatPkr(item.halfPrice, l))}
                </button>
              ` : ''}
            `
            : `<div class="price-pending">&#9888; ${escapeHtml(tr(l, 'Price not visible on reference banner — pending owner confirmation', 'اصل مینو تصویر پر قیمت واضح نہیں — مالک کی تصدیق زیر التواء'))}</div>`
          }
        </div>
        <button
          type="button"
          class="btn ${item.available && item.priceConfirmed ? 'btn-gold' : 'btn-outline'}"
          style="width:100%;"
          data-add-dish="${escapeHtml(item.id)}"
          ${item.available && item.priceConfirmed ? '' : 'disabled'}
        >
          ${item.available && item.priceConfirmed
            ? `&#128722; ${escapeHtml(tr(l, 'Add to Order', 'آرڈر میں شامل کریں'))}`
            : escapeHtml(!item.available ? tr(l, 'Currently Unavailable', 'فی الحال دستیاب نہیں') : tr(l, 'Awaiting Owner Price', 'قیمت کی تصدیق درکار'))
          }
        </button>
      </div>
    </article>
  `;
}

function renderCustomerOrdersTrackerHtml() {
  const l = state.lang;
  const orders = store.getOrders().filter(o => o.status !== 'CANCELLED').slice(0, 6);
  if (orders.length === 0) return '';
  const fbSummary = store.computeFeedbackSummary();

  return `
    <section class="section section-alt" id="recent-orders">
      <div class="container">
        <div class="section-head">
          <div>
            <h2 class="section-title">&#128203; ${escapeHtml(tr(l, 'Your Recent Orders & Meal Feedback', 'آپ کے حالیہ آرڈرز اور رائے'))}</h2>
            <p class="section-sub">${escapeHtml(tr(l, 'Track kitchen status live. Once an order is marked Served, share a 1–5 star rating.', 'کچن اسٹیٹس لائیو دیکھیں۔ آرڈر سرو ہونے کے بعد 1 تا 5 اسٹار ریٹنگ دیں۔'))}</p>
          </div>
          <span class="live-badge"><span class="live-dot"></span> LIVE</span>
        </div>
        <div class="orders-grid">
          ${orders.map(o => {
            const existingRating = fbSummary.ratingsByOrderId[o.id];
            return `
              <div class="order-card">
                <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
                  <div>
                    <strong style="color:var(--gold-bright);">${escapeHtml(o.orderNumber)}</strong>
                    <span style="color:var(--cream-muted);font-size:0.84rem;"> &bull; ${escapeHtml(o.tableNumber)}</span>
                    ${o.source === 'QR_SCAN' ? '<span class="tag-qr">QR</span>' : ''}
                  </div>
                  <span class="status-badge status-${escapeHtml(o.status)}">${escapeHtml(statusLabel(o.status, l))}</span>
                </div>
                <div style="font-size:0.84rem;color:var(--cream-soft);">
                  ${o.items.map(i => `${i.quantity}× ${escapeHtml(l === 'ur' ? i.nameUr : i.nameEn)} (${escapeHtml(i.portion === 'HALF' ? tr(l, 'Half', 'ہاف') : tr(l, 'Full', 'فل'))})`).join(', ')}
                </div>
                <div style="display:flex;justify-content:space-between;align-items:center;padding-top:6px;border-top:1px solid var(--gold-subtle);">
                  <strong style="color:var(--gold-bright);">${escapeHtml(formatPkr(o.totalAmount, l))}</strong>
                  ${o.status === 'SERVED'
                    ? (existingRating
                      ? `<span style="color:var(--gold-bright);font-weight:700;font-size:0.9rem;">${starsString(existingRating)} (${existingRating}/5)</span>`
                      : `<button type="button" class="btn btn-gold btn-sm" data-rate-order="${escapeHtml(o.id)}">&#9733; ${escapeHtml(tr(l, 'Rate Meal', 'ریٹنگ دیں'))}</button>`)
                    : `<span style="font-size:0.76rem;color:var(--cream-muted);">${escapeHtml(formatTime(o.createdAt))}</span>`
                  }
                </div>
              </div>
            `;
          }).join('')}
        </div>
      </div>
    </section>
  `;
}

// ---------- Views ----------
function renderHomeView() {
  const l = state.lang;
  const menu = store.getMenu();
  const specials = menu.filter(m => m.featuredSpecial);

  return `
    <section class="hero">
      <div class="hero-bg" aria-hidden="true"></div>
      <div class="hero-overlay" aria-hidden="true"></div>
      <div class="container hero-grid">
        <div>
          <div class="hero-kicker">&#10022; ${escapeHtml(tr(l, 'Welcome to', 'خوش آمدید'))}</div>
          <h1 class="hero-title">${escapeHtml(tr(l, RESTAURANT_INFO.nameEn, RESTAURANT_INFO.nameUr))}</h1>
          <div class="hero-location">&#128205; ${escapeHtml(tr(l, RESTAURANT_INFO.cityEn, RESTAURANT_INFO.cityUr))} &nbsp;&bull;&nbsp; &#128081; ${escapeHtml(tr(l, `Owner: ${RESTAURANT_INFO.ownerEn}`, `مالک: ${RESTAURANT_INFO.ownerUr}`))}</div>
          <div class="hero-ribbon">${escapeHtml(tr(l, RESTAURANT_INFO.ribbonEn, RESTAURANT_INFO.ribbonUr))}</div>
          <p class="hero-desc">${escapeHtml(tr(
            l,
            'Experience authentic Pakistani karahi, creamy clay-pot handi, live charcoal BBQ, and aromatic saffron Matka Biryani crafted fresh for families in Chakwal. Browse our verified menu or scan your table QR code to order instantly.',
            'چکوال میں خاندانوں کے لیے تازہ تیار شدہ روایتی کڑاہی، کریمی ہانڈی، کوئلوں کا باربی کیو اور زعفرانی مٹکا بریانی سے لطف اندوز ہوں۔ مینو دیکھیں یا ٹیبل کیو آر کوڈ اسکین کر کے فوری آرڈر کریں۔'
          ))}</p>
          <div class="hero-ctas">
            <button type="button" class="btn btn-gold" data-view="menu">&#127869; ${escapeHtml(tr(l, 'View Full Menu', 'مکمل مینو دیکھیں'))}</button>
            <button type="button" class="btn btn-outline" data-view="qr">&#128241; ${escapeHtml(tr(l, 'Scan QR Menu', 'کیو آر مینو اسکین کریں'))}</button>
          </div>
        </div>

        <aside class="hero-qr-card" aria-label="Quick QR Menu Card">
          <h3>${escapeHtml(tr(l, 'Scan QR for Menu', 'مینو کے لیے اسکین کریں'))}</h3>
          <div class="qr-frame">
            <canvas id="hero-qr-canvas" aria-label="Shalimar Hotel Table 1 QR Code"></canvas>
          </div>
          <p class="hero-qr-note">${escapeHtml(tr(l, 'Point phone camera to open Table 1 menu — no login required.', 'ٹیبل 1 مینو کھولنے کے لیے کیمرہ اسکین کریں — لاگ ان کی ضرورت نہیں۔'))}</p>
          <button type="button" class="btn btn-maroon btn-sm" style="width:100%;" data-view="qr">${escapeHtml(tr(l, 'All Table QR Codes', 'تمام ٹیبل کیو آر کوڈز'))}</button>
        </aside>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <div class="section-head">
          <div>
            <h2 class="section-title">&#127869; ${escapeHtml(tr(l, "Today's Special Menu", 'آج کا خاص مینو'))}</h2>
            <p class="section-sub">${escapeHtml(tr(l, 'Chef-recommended dishes with verified restaurant prices in Pakistani Rupees.', 'تصدیق شدہ پاکستانی روپے قیمتوں کے ساتھ شیف کی خاص ڈشز۔'))}</p>
          </div>
          <button type="button" class="btn btn-outline btn-sm" data-view="menu">${escapeHtml(tr(l, 'View Full Menu →', 'مکمل مینو ←'))}</button>
        </div>
        <div class="specials-grid">
          ${specials.map(renderSpecialCardHtml).join('')}
        </div>
      </div>
    </section>

    <section class="section section-alt">
      <div class="container">
        <div class="highlights-grid">
          <div class="highlight-card">
            <div class="highlight-icon" aria-hidden="true">&#128104;&#8205;&#127859;</div>
            <div>
              <strong style="color:var(--gold-bright);">${escapeHtml(tr(l, 'Delicious Food', 'لذیذ کھانے'))}</strong>
              <div style="font-size:0.8rem;color:var(--cream-muted);">${escapeHtml(tr(l, 'Authentic Chakwal spices & desi ghee', 'اصلی مصالحے اور دیسی گھی'))}</div>
            </div>
          </div>
          <div class="highlight-card">
            <div class="highlight-icon" aria-hidden="true">&#128106;</div>
            <div>
              <strong style="color:var(--gold-bright);">${escapeHtml(tr(l, 'Family Friendly', 'فیملی فرینڈلی'))}</strong>
              <div style="font-size:0.8rem;color:var(--cream-muted);">${escapeHtml(tr(l, 'Private & welcoming dining hall', 'پرسکون فیملی ڈائننگ ہال'))}</div>
            </div>
          </div>
          <div class="highlight-card">
            <div class="highlight-icon" aria-hidden="true">&#128737;&#65039;</div>
            <div>
              <strong style="color:var(--gold-bright);">${escapeHtml(tr(l, 'Hygienic Kitchen', 'صاف ستھرا کچن'))}</strong>
              <div style="font-size:0.8rem;color:var(--cream-muted);">${escapeHtml(tr(l, 'Fresh daily ingredients', 'روزانہ تازہ اشیاء'))}</div>
            </div>
          </div>
          <div class="highlight-card">
            <div class="highlight-icon" aria-hidden="true">&#9889;</div>
            <div>
              <strong style="color:var(--gold-bright);">${escapeHtml(tr(l, 'Fast QR Service', 'تیز کیو آر سروس'))}</strong>
              <div style="font-size:0.8rem;color:var(--cream-muted);">${escapeHtml(tr(l, 'Instant table-to-waiter alerts', 'فوری ٹیبل تا ویٹر آرڈر'))}</div>
            </div>
          </div>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <div class="section-head">
          <div>
            <h2 class="section-title">&#128247; ${escapeHtml(tr(l, 'Original Reference Menu Banner', 'اصل ریفرنس مینو بینر'))}</h2>
            <p class="section-sub">${escapeHtml(tr(l, 'Uploaded restaurant menu reference used to preserve exact dish prices. Click to zoom.', 'اصل قیمتوں کے تحفظ کے لیے اپ لوڈ کیا گیا مینو بینر۔ بڑا کرنے کے لیے کلک کریں۔'))}</p>
          </div>
        </div>
        <div class="reference-card">
          <img id="ref-banner-img" src="assets/original-menu-banner.png" alt="Original uploaded Shalimar Hotel menu banner" loading="lazy">
        </div>
      </div>
    </section>

    ${renderCustomerOrdersTrackerHtml()}
  `;
}

function renderMenuView(specialsOnly = false) {
  const l = state.lang;
  const all = store.getMenu();
  const q = state.searchQuery.trim().toLowerCase();
  const filtered = all.filter(item => {
    if (specialsOnly && !item.featuredSpecial) return false;
    if (!specialsOnly && state.selectedCategory !== 'ALL' && item.category !== state.selectedCategory) return false;
    if (q) {
      const hay = `${item.nameEn} ${item.nameUr} ${item.descriptionEn} ${item.descriptionUr} ${categoryLabel(item.category, 'en')}`.toLowerCase();
      return hay.includes(q);
    }
    return true;
  });

  return `
    <section class="section">
      <div class="container">
        <div class="section-head">
          <div>
            <h1 class="section-title">${specialsOnly ? '&#9733; ' + escapeHtml(tr(l, "Today's Special Menu", 'آج کا خاص مینو')) : '&#127869; ' + escapeHtml(tr(l, 'Our Complete Food Menu', 'ہمارا مکمل فوڈ مینو'))}</h1>
            <p class="section-sub">${escapeHtml(tr(
              l,
              'Every dish features its own matching photograph and exact Pakistani Rupee pricing. No login required to browse or order.',
              'ہر ڈش کی اپنی اصل تصویر اور پاکستانی روپے میں درست قیمت درج ہے۔'
            ))}</p>
          </div>
          ${specialsOnly ? `<button type="button" class="btn btn-outline btn-sm" data-view="menu">${escapeHtml(tr(l, 'See All Categories', 'تمام کیٹیگریز دیکھیں'))}</button>` : ''}
        </div>

        <div class="menu-toolbar">
          <div class="search-wrap">
            <span class="search-icon" aria-hidden="true">&#128269;</span>
            <input
              id="menu-search-input"
              type="search"
              class="search-input"
              value="${escapeHtml(state.searchQuery)}"
              placeholder="${escapeHtml(tr(l, 'Search Karahi, Biryani, Tikka, Naan...', 'کڑاہی، بریانی، تکہ، نان تلاش کریں...'))}"
              aria-label="${escapeHtml(tr(l, 'Search menu dishes', 'ڈش تلاش کریں'))}"
            >
          </div>
          ${!specialsOnly ? `
            <div class="category-chips" role="tablist" aria-label="Food Categories">
              ${CATEGORIES.map(c => `
                <button
                  type="button"
                  role="tab"
                  aria-selected="${state.selectedCategory === c.key}"
                  class="chip ${state.selectedCategory === c.key ? 'active' : ''}"
                  data-category="${escapeHtml(c.key)}"
                >${escapeHtml(l === 'ur' ? c.ur : c.en)}</button>
              `).join('')}
            </div>
          ` : ''}
        </div>

        ${filtered.length === 0
          ? `<div class="panel" style="text-align:center;padding:42px;">
               <p style="color:var(--cream-muted);margin:0;">${escapeHtml(tr(l, 'No dishes match your search filter.', 'آپ کی تلاش کے مطابق کوئی ڈش نہیں ملی۔'))}</p>
             </div>`
          : `<div class="menu-grid">${filtered.map(renderDishCardHtml).join('')}</div>`
        }
      </div>
    </section>

    ${renderCustomerOrdersTrackerHtml()}
  `;
}

function renderQrView() {
  const l = state.lang;
  const qrUrl = buildTableQrUrl(state.qrTableInput);
  return `
    <section class="section">
      <div class="container">
        <div class="section-head">
          <div>
            <h1 class="section-title">&#128241; ${escapeHtml(tr(l, 'Customer QR Code Menu System', 'کسٹمر کیو آر کوڈ مینو سسٹم'))}</h1>
            <p class="section-sub">${escapeHtml(tr(l, 'Generate printable table QR cards for GitHub Pages or scan a table QR code with your device camera.', 'گٹ ہب پیجز کے لیے پرنٹ ایبل ٹیبل کیو آر کارڈز بنائیں یا کیمرے سے اسکین کریں۔'))}</p>
          </div>
        </div>

        <div class="qr-hub-grid">
          <div class="panel">
            <h2 style="margin:0 0 12px;color:var(--gold-bright);font-family:var(--font-display);font-size:1.2rem;">
              ${escapeHtml(tr(l, '1. Table QR Card Generator', '1. ٹیبل کیو آر کارڈ جنریٹر'))}
            </h2>
            <div class="form-group" style="margin-bottom:12px;">
              <label class="form-label" for="qr-table-input">${escapeHtml(tr(l, 'Select or Type Table Name', 'ٹیبل کا نام یا نمبر لکھیں'))}</label>
              <input id="qr-table-input" class="form-control" value="${escapeHtml(state.qrTableInput)}" placeholder="Table 1, Family Hall 2, VIP 1">
            </div>
            <div class="category-chips" style="margin-bottom:14px;">
              ${['Table 1', 'Table 2', 'Table 3', 'Table 4', 'Table 5', 'Family Hall 1', 'VIP Lounge'].map(t => `
                <button type="button" class="chip ${state.qrTableInput === t ? 'active' : ''}" data-preset-table="${escapeHtml(t)}">${escapeHtml(t)}</button>
              `).join('')}
            </div>

            <div id="printable-qr-card" class="qr-preview-box">
              <div style="font-family:var(--font-display);font-weight:800;font-size:1.08rem;color:#3b080e;">SHALIMAR HOTEL &amp; FAMILY RESTAURANT</div>
              <div style="font-size:0.78rem;color:#6e111d;margin-bottom:10px;">Chakwal, Pakistan &bull; Owner: Malik Nazir</div>
              <div class="qr-frame" style="padding:12px;">
                <canvas id="main-qr-canvas" width="240" height="240"></canvas>
              </div>
              <div style="font-family:var(--font-display);font-weight:800;font-size:1.1rem;color:#3b080e;margin-top:4px;">${escapeHtml(state.qrTableInput || 'Table 1')}</div>
              <div style="font-size:0.76rem;color:#5b252c;">${escapeHtml(tr(l, 'Scan with camera to view menu & order instantly', 'مینو دیکھنے اور فوری آرڈر کے لیے کیمرے سے اسکین کریں'))}</div>
            </div>

            <div class="form-group" style="margin-top:12px;">
              <label class="form-label">${escapeHtml(tr(l, 'Live Menu URL Encoded in QR', 'کیو آر میں شامل ویب سائٹ لنک'))}</label>
              <input class="form-control" readonly value="${escapeHtml(qrUrl)}" id="qr-encoded-url">
            </div>

            <div style="display:flex;flex-wrap:wrap;gap:8px;margin-top:12px;">
              <button type="button" class="btn btn-gold btn-sm" id="download-qr-btn">&#11015; ${escapeHtml(tr(l, 'Download PNG', 'تصویر ڈاؤن لوڈ'))}</button>
              <button type="button" class="btn btn-outline btn-sm" id="print-qr-btn">&#128424; ${escapeHtml(tr(l, 'Print Card', 'کارڈ پرنٹ کریں'))}</button>
              <button type="button" class="btn btn-outline btn-sm" id="copy-qr-url-btn">&#128203; ${escapeHtml(tr(l, 'Copy URL', 'لنک کاپی کریں'))}</button>
              <button type="button" class="btn btn-maroon btn-sm" id="simulate-qr-btn">&#9654; ${escapeHtml(tr(l, 'Test Customer Scan', 'اسکین ٹیسٹ کریں'))}</button>
            </div>
          </div>

          <div class="panel">
            <h2 style="margin:0 0 12px;color:var(--gold-bright);font-family:var(--font-display);font-size:1.2rem;">
              ${escapeHtml(tr(l, '2. Scan QR Code with Camera', '2. کیمرے سے کیو آر اسکین کریں'))}
            </h2>
            <p style="font-size:0.86rem;color:var(--cream-muted);margin-top:0;">
              ${escapeHtml(tr(
                l,
                'Customers can scan directly using their phone camera app, or launch the built-in browser scanner below.',
                'مہمان اپنے فون کے کیمرہ ایپ سے براہ راست اسکین کر سکتے ہیں یا نیچے موجود اسکینر استعمال کریں۔'
              ))}
            </p>
            <video id="qr-video" class="video-scanner hidden" playsinline muted></video>
            <div id="qr-scan-status" style="font-size:0.84rem;color:var(--gold-bright);margin:10px 0;"></div>
            <div style="display:flex;flex-wrap:wrap;gap:8px;">
              <button type="button" class="btn btn-gold btn-sm" id="start-scan-btn">&#128247; ${escapeHtml(tr(l, 'Start Camera Scanner', 'کیمرہ اسکینر شروع کریں'))}</button>
              <button type="button" class="btn btn-outline btn-sm hidden" id="stop-scan-btn">${escapeHtml(tr(l, 'Stop Camera', 'کیمرہ بند کریں'))}</button>
            </div>

            <div class="ornament-divider" style="margin-top:24px;">&#10022;</div>
            <h3 style="margin:0 0 8px;color:var(--gold-bright);font-size:1rem;">${escapeHtml(tr(l, 'Quick Enter Table Number', 'فوری ٹیبل نمبر درج کریں'))}</h3>
            <div style="display:flex;gap:8px;">
              <input id="manual-table-input" class="form-control" placeholder="${escapeHtml(tr(l, 'e.g. Table 7', 'مثلاً Table 7'))}">
              <button type="button" class="btn btn-gold btn-sm" id="apply-manual-table-btn">${escapeHtml(tr(l, 'Open Menu', 'مینو کھولیں'))}</button>
            </div>
          </div>
        </div>
      </div>
    </section>
  `;
}

function renderPinGateHtml(role) {
  const l = state.lang;
  const isOwner = role === 'owner';
  const hasPin = store.hasPin(role);
  const title = isOwner
    ? tr(l, 'Owner Dashboard — Malik Nazir', 'اونر ڈیش بورڈ — ملک نذیر')
    : tr(l, 'Waiter Dashboard — Kitchen & Service', 'ویٹر ڈیش بورڈ — کچن اور سروس');

  return `
    <section class="dashboard-shell">
      <div class="container">
        <div class="panel auth-gate">
          <div style="font-size:2.4rem;margin-bottom:8px;" aria-hidden="true">${isOwner ? '&#128081;' : '&#129333;'}</div>
          <h1 style="margin:0 0 6px;color:var(--gold-bright);font-family:var(--font-display);font-size:1.35rem;">${escapeHtml(title)}</h1>
          <p style="font-size:0.86rem;color:var(--cream-muted);margin:0 0 18px;">
            ${hasPin
              ? escapeHtml(tr(l, `Enter your ${isOwner ? 'Owner' : 'Waiter'} security PIN to unlock.`, 'ان لاک کرنے کے لیے اپنا سیکیورٹی پن درج کریں۔'))
              : escapeHtml(tr(l, `First-time setup: create a secure 4–8 digit ${isOwner ? 'Owner' : 'Waiter'} PIN. It is stored as a SHA-256 hash — no default passwords are used.`, 'پہلی مرتبہ سیٹ اپ: 4 تا 8 ہندسوں کا محفوظ پن بنائیں۔ کوئی پہلے سے طے شدہ پاس ورڈ محفوظ نہیں ہے۔'))
            }
          </p>
          <form id="pin-auth-form" data-role="${role}" style="display:flex;flex-direction:column;gap:12px;">
            <input
              id="pin-input"
              type="password"
              inputmode="numeric"
              pattern="[0-9]{4,8}"
              minlength="4"
              maxlength="8"
              required
              autocomplete="off"
              class="form-control"
              style="text-align:center;font-size:1.25rem;letter-spacing:0.3em;"
              placeholder="${escapeHtml(hasPin ? tr(l, 'Enter PIN', 'پن درج کریں') : tr(l, 'Create 4–8 digit PIN', '4 تا 8 ہندسوں کا پن بنائیں'))}"
            >
            ${!hasPin ? `
              <input
                id="pin-confirm-input"
                type="password"
                inputmode="numeric"
                pattern="[0-9]{4,8}"
                minlength="4"
                maxlength="8"
                required
                autocomplete="off"
                class="form-control"
                style="text-align:center;font-size:1.1rem;letter-spacing:0.25em;"
                placeholder="${escapeHtml(tr(l, 'Confirm PIN', 'پن کی تصدیق کریں'))}"
              >
            ` : ''}
            <div id="pin-error" style="color:var(--status-cancelled-fg);font-size:0.82rem;min-height:18px;"></div>
            <button type="submit" class="btn btn-gold" style="width:100%;">
              ${escapeHtml(hasPin ? tr(l, 'Unlock Dashboard', 'ڈیش بورڈ کھولیں') : tr(l, 'Set PIN & Unlock', 'پن محفوظ کریں اور کھولیں'))}
            </button>
          </form>
        </div>
      </div>
    </section>
  `;
}

function renderWaiterView() {
  if (!state.waiterUnlocked) return renderPinGateHtml('waiter');
  const l = state.lang;
  const allOrders = store.getOrders();
  const filtered = state.waiterFilter === 'ALL'
    ? allOrders
    : allOrders.filter(o => o.status === state.waiterFilter);

  const counts = {
    ALL: allOrders.length,
    PENDING: allOrders.filter(o => o.status === 'PENDING').length,
    PREPARING: allOrders.filter(o => o.status === 'PREPARING').length,
    READY: allOrders.filter(o => o.status === 'READY').length,
    SERVED: allOrders.filter(o => o.status === 'SERVED').length
  };

  return `
    <section class="dashboard-shell">
      <div class="container">
        <div class="panel">
          <div class="dashboard-header">
            <div>
              <h1 class="section-title" style="font-size:1.55rem;">&#129333; ${escapeHtml(tr(l, 'Waiter Dashboard', 'ویٹر ڈیش بورڈ'))}</h1>
              <p class="section-sub">${escapeHtml(tr(l, 'Real-time orders auto-update without refresh. Tap buttons to progress order status.', 'نئے آرڈرز بغیر ریفریش کیے خود بخود ظاہر ہوتے ہیں۔'))}</p>
            </div>
            <div style="display:flex;flex-wrap:wrap;align-items:center;gap:8px;">
              <span class="live-badge"><span class="live-dot"></span> LIVE</span>
              <button type="button" class="btn btn-outline btn-sm" id="toggle-sound-btn">
                ${state.soundAlerts ? '&#128266; ' + escapeHtml(tr(l, 'Chime On', 'آواز آن')) : '&#128263; ' + escapeHtml(tr(l, 'Muted', 'خاموش'))}
              </button>
              <button type="button" class="btn btn-outline btn-sm" id="lock-waiter-btn">&#128274; ${escapeHtml(tr(l, 'Lock', 'لاک'))}</button>
            </div>
          </div>

          <div class="tabs-bar">
            ${['ALL', 'PENDING', 'PREPARING', 'READY', 'SERVED'].map(st => `
              <button type="button" class="chip ${state.waiterFilter === st ? 'active' : ''}" data-waiter-filter="${st}">
                ${escapeHtml(st === 'ALL' ? tr(l, 'All', 'سب') : statusLabel(st, l))} (${counts[st]})
              </button>
            `).join('')}
          </div>

          ${filtered.length === 0
            ? `<div style="text-align:center;padding:44px;color:var(--cream-muted);">
                 ${escapeHtml(tr(l, 'No orders in this queue yet. Orders placed via the QR menu appear here instantly.', 'اس فہرست میں ابھی کوئی آرڈر نہیں ہے۔ کیو آر مینو سے آنے والے آرڈر فوراً یہاں ظاہر ہوں گے۔'))}
               </div>`
            : `<div class="orders-grid">
                ${filtered.map(o => {
                  const isNew = state.newOrderIds.has(o.id);
                  return `
                    <article class="order-card ${isNew ? 'is-new' : ''}">
                      <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;">
                        <div>
                          <div style="display:flex;align-items:center;gap:6px;flex-wrap:wrap;">
                            <strong style="color:var(--gold-bright);font-size:1.05rem;">${escapeHtml(o.tableNumber)}</strong>
                            <span style="color:var(--cream-muted);font-size:0.84rem;">&bull; ${escapeHtml(o.orderNumber)}</span>
                            ${isNew ? '<span class="tag-new">NEW</span>' : ''}
                            ${o.source === 'QR_SCAN' ? '<span class="tag-qr">QR</span>' : ''}
                          </div>
                          <div style="font-size:0.76rem;color:var(--cream-muted);margin-top:2px;">
                            ${escapeHtml(formatTime(o.createdAt))}${o.customerName ? ` • ${escapeHtml(o.customerName)}` : ''}
                          </div>
                        </div>
                        <span class="status-badge status-${escapeHtml(o.status)}">${escapeHtml(statusLabel(o.status, l))}</span>
                      </div>

                      <div style="border-top:1px solid var(--gold-subtle);border-bottom:1px solid var(--gold-subtle);padding:8px 0;display:flex;flex-direction:column;gap:5px;">
                        ${o.items.map(line => `
                          <div style="display:flex;justify-content:space-between;font-size:0.88rem;">
                            <span><strong>${line.quantity}×</strong> ${escapeHtml(l === 'ur' ? line.nameUr : line.nameEn)} <span style="color:var(--cream-muted);font-size:0.78rem;">(${escapeHtml(line.portion === 'HALF' ? tr(l, 'Half', 'ہاف') : tr(l, 'Full', 'فل'))})</span></span>
                            <span style="color:var(--cream-muted);">${escapeHtml(formatPkr(line.unitPrice * line.quantity, l))}</span>
                          </div>
                        `).join('')}
                        ${o.notes ? `<div style="font-size:0.8rem;color:var(--gold-bright);margin-top:4px;">&#128221; ${escapeHtml(o.notes)}</div>` : ''}
                      </div>

                      <div style="display:flex;justify-content:space-between;align-items:center;">
                        <strong style="color:var(--gold-bright);">${escapeHtml(formatPkr(o.totalAmount, l))}</strong>
                        <div style="display:flex;flex-wrap:wrap;gap:6px;">
                          ${o.status === 'PENDING' ? `<button type="button" class="btn btn-gold btn-sm" data-set-status="${escapeHtml(o.id)}" data-status="PREPARING">${escapeHtml(tr(l, 'Mark Preparing', 'تیاری شروع'))}</button>` : ''}
                          ${o.status === 'PREPARING' ? `<button type="button" class="btn btn-gold btn-sm" data-set-status="${escapeHtml(o.id)}" data-status="READY">${escapeHtml(tr(l, 'Mark Ready', 'تیار ہے'))}</button>` : ''}
                          ${o.status === 'READY' ? `<button type="button" class="btn btn-gold btn-sm" data-set-status="${escapeHtml(o.id)}" data-status="SERVED">${escapeHtml(tr(l, 'Mark Served', 'سرو ہو گیا'))}</button>` : ''}
                          ${['PENDING', 'PREPARING'].includes(o.status) ? `<button type="button" class="btn btn-danger btn-sm" data-set-status="${escapeHtml(o.id)}" data-status="CANCELLED">${escapeHtml(tr(l, 'Cancel', 'منسوخ'))}</button>` : ''}
                        </div>
                      </div>
                    </article>
                  `;
                }).join('')}
              </div>`
          }
        </div>
      </div>
    </section>
  `;
}

function renderOwnerView() {
  if (!state.ownerUnlocked) return renderPinGateHtml('owner');
  const l = state.lang;
  const menu = store.getMenu();
  const orders = store.getOrders();
  const waiters = store.getWaiters();
  const feedback = store.getFeedback();
  const sales = store.computeSalesSummary();
  const fbSummary = store.computeFeedbackSummary();
  const unconfirmed = menu.filter(m => !m.priceConfirmed);

  let tabContent = '';

  if (state.ownerTab === 'sales') {
    const maxCat = sales.categoryRevenue.length ? sales.categoryRevenue[0][1] : 1;
    tabContent = `
      <div class="kpi-grid">
        <div class="kpi-card">
          <div class="kpi-label">${escapeHtml(tr(l, 'Total Revenue', 'کل آمدن'))}</div>
          <div class="kpi-value">${escapeHtml(formatPkr(sales.totalRevenue, l))}</div>
        </div>
        <div class="kpi-card">
          <div class="kpi-label">${escapeHtml(tr(l, 'Total Orders', 'کل آرڈرز'))}</div>
          <div class="kpi-value">${sales.totalOrders}</div>
        </div>
        <div class="kpi-card">
          <div class="kpi-label">${escapeHtml(tr(l, 'Active Kitchen', 'جاری آرڈرز'))}</div>
          <div class="kpi-value">${sales.activeOrders}</div>
        </div>
        <div class="kpi-card">
          <div class="kpi-label">${escapeHtml(tr(l, 'QR Menu Orders', 'کیو آر آرڈرز'))}</div>
          <div class="kpi-value">${sales.qrOrdersCount}</div>
        </div>
        <div class="kpi-card">
          <div class="kpi-label">${escapeHtml(tr(l, 'Avg. Ticket', 'اوسط بل'))}</div>
          <div class="kpi-value">${escapeHtml(formatPkr(sales.averageTicket, l))}</div>
        </div>
        <div class="kpi-card" style="cursor:pointer;" data-owner-tab="reviews">
          <div class="kpi-label">${escapeHtml(tr(l, 'Guest Satisfaction', 'مہمانوں کی رائے'))}</div>
          <div class="kpi-value">${fbSummary.totalReviews > 0 ? `${fbSummary.averageRating.toFixed(1)} ★` : '0.0 ★'}</div>
          <div style="font-size:0.74rem;color:var(--cream-muted);">${fbSummary.totalReviews} ${escapeHtml(tr(l, 'reviews', 'آراء'))}</div>
        </div>
      </div>

      ${unconfirmed.length > 0 ? `
        <div class="order-card" style="border-color:var(--status-pending-fg);margin-bottom:18px;">
          <strong style="color:var(--status-pending-fg);">&#9888; ${escapeHtml(tr(l, `${unconfirmed.length} dishes need exact price confirmation`, `${unconfirmed.length} ڈشز کی درست قیمت درج کرنا باقی ہے`))}</strong>
          <p style="margin:0;font-size:0.84rem;color:var(--cream-muted);">${escapeHtml(tr(l, 'These dishes were not visible on the uploaded reference banner. Tap any dish below to set its official PKR price:', 'یہ ڈشز اپ لوڈ کردہ مینو تصویر پر واضح نہیں تھیں۔ درست قیمت درج کرنے کے لیے کلک کریں:'))}</p>
          <div style="display:flex;flex-wrap:wrap;gap:8px;">
            ${unconfirmed.map(d => `<button type="button" class="btn btn-outline btn-sm" data-edit-dish="${escapeHtml(d.id)}">&#9998; ${escapeHtml(l === 'ur' ? d.nameUr : d.nameEn)}</button>`).join('')}
          </div>
        </div>
      ` : ''}

      <div class="order-card">
        <strong style="color:var(--gold-bright);">${escapeHtml(tr(l, 'Sales by Category', 'کیٹیگری کے مطابق سیلز'))}</strong>
        ${sales.categoryRevenue.length === 0
          ? `<p style="color:var(--cream-muted);font-size:0.86rem;margin:6px 0 0;">${escapeHtml(tr(l, 'Category revenue will populate automatically as customer orders come in.', 'آرڈرز آنے کے ساتھ سیلز رپورٹ خود بخود اپ ڈیٹ ہوگی۔'))}</p>`
          : sales.categoryRevenue.map(([cat, rev]) => `
              <div class="bar-row">
                <span style="width:130px;color:var(--cream-soft);">${escapeHtml(categoryLabel(cat, l))}</span>
                <div class="bar-track"><div class="bar-fill" style="width:${Math.round((rev / maxCat) * 100)}%"></div></div>
                <span style="width:92px;text-align:end;color:var(--gold-bright);font-weight:700;">${escapeHtml(formatPkr(rev, l))}</span>
              </div>
            `).join('')
        }
      </div>
    `;
  } else if (state.ownerTab === 'menu') {
    tabContent = `
      <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;margin-bottom:16px;">
        <p style="margin:0;color:var(--cream-muted);font-size:0.86rem;">${escapeHtml(tr(l, 'Any edit to dish names, photos, prices, or specials updates the customer website immediately.', 'نام، تصویر یا قیمت میں کوئی بھی تبدیلی فوراً کسٹمر ویب سائٹ پر اپ ڈیٹ ہوتی ہے۔'))}</p>
        <button type="button" class="btn btn-gold btn-sm" id="add-dish-btn">&#43; ${escapeHtml(tr(l, 'Add New Dish', 'نئی ڈش شامل کریں'))}</button>
      </div>
      <div class="orders-grid">
        ${menu.map(item => `
          <article class="order-card">
            <div style="display:flex;gap:12px;align-items:center;">
              <img src="${escapeHtml(resolveDishImage(item))}" alt="${escapeHtml(item.nameEn)}" style="width:72px;height:72px;object-fit:cover;border-radius:12px;border:1px solid var(--gold-primary);flex-shrink:0;">
              <div style="flex:1;min-width:0;">
                <strong style="color:var(--cream-pure);display:block;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${escapeHtml(l === 'ur' ? item.nameUr : item.nameEn)}</strong>
                <div style="font-size:0.76rem;color:var(--cream-muted);">${escapeHtml(categoryLabel(item.category, l))}</div>
                <div style="font-size:0.82rem;margin-top:4px;">
                  ${item.priceConfirmed
                    ? `<span style="color:var(--gold-bright);font-weight:700;">${escapeHtml(formatPkr(item.fullPrice, l))}/Full${item.halfPrice ? ` • ${escapeHtml(formatPkr(item.halfPrice, l))}/Half` : ''}</span>`
                    : `<span style="color:var(--status-pending-fg);">&#9888; ${escapeHtml(tr(l, 'Confirm price', 'قیمت کی تصدیق'))}</span>`
                  }
                </div>
              </div>
              <button type="button" class="btn btn-outline btn-sm" data-toggle-special="${escapeHtml(item.id)}" title="Toggle Today's Special">
                ${item.featuredSpecial ? '★' : '☆'}
              </button>
            </div>
            <div style="display:flex;justify-content:space-between;align-items:center;gap:6px;flex-wrap:wrap;padding-top:8px;border-top:1px solid var(--gold-subtle);">
              <button type="button" class="btn btn-sm ${item.available ? 'btn-outline' : 'btn-danger'}" data-toggle-avail="${escapeHtml(item.id)}">
                ${item.available ? '● ' + escapeHtml(tr(l, 'Available', 'دستیاب')) : '○ ' + escapeHtml(tr(l, 'Sold Out', 'ختم'))}
              </button>
              <div style="display:flex;gap:6px;">
                <button type="button" class="btn btn-gold btn-sm" data-edit-dish="${escapeHtml(item.id)}">&#9998; ${escapeHtml(tr(l, 'Edit', 'ترمیم'))}</button>
                <button type="button" class="btn btn-danger btn-sm" data-delete-dish="${escapeHtml(item.id)}">&#128465;</button>
              </div>
            </div>
          </article>
        `).join('')}
      </div>
    `;
  } else if (state.ownerTab === 'orders') {
    tabContent = orders.length === 0
      ? `<p style="text-align:center;color:var(--cream-muted);padding:36px;">${escapeHtml(tr(l, 'No customer orders recorded yet.', 'ابھی تک کوئی آرڈر درج نہیں ہوا۔'))}</p>`
      : `<div class="orders-grid">
          ${orders.map(o => `
            <div class="order-card">
              <div style="display:flex;justify-content:space-between;align-items:center;">
                <strong style="color:var(--gold-bright);">${escapeHtml(o.tableNumber)} • ${escapeHtml(o.orderNumber)} ${o.source === 'QR_SCAN' ? '<span class="tag-qr">QR</span>' : ''}</strong>
                <span class="status-badge status-${escapeHtml(o.status)}">${escapeHtml(statusLabel(o.status, l))}</span>
              </div>
              <div style="font-size:0.78rem;color:var(--cream-muted);">${escapeHtml(formatTime(o.createdAt))}</div>
              <div style="font-size:0.84rem;">
                ${o.items.map(i => `<div>${i.quantity}× ${escapeHtml(l === 'ur' ? i.nameUr : i.nameEn)} (${i.portion}) — ${escapeHtml(formatPkr(i.unitPrice * i.quantity, l))}</div>`).join('')}
              </div>
              <div style="display:flex;justify-content:space-between;align-items:center;padding-top:8px;border-top:1px solid var(--gold-subtle);">
                <strong style="color:var(--gold-bright);">${escapeHtml(formatPkr(o.totalAmount, l))}</strong>
                <select class="form-control" style="width:auto;padding:5px 10px;font-size:0.8rem;" data-owner-order-status="${escapeHtml(o.id)}">
                  ${['PENDING', 'PREPARING', 'READY', 'SERVED', 'CANCELLED'].map(st => `<option value="${st}" ${o.status === st ? 'selected' : ''}>${escapeHtml(statusLabel(st, l))}</option>`).join('')}
                </select>
              </div>
            </div>
          `).join('')}
        </div>`;
  } else if (state.ownerTab === 'waiters') {
    tabContent = `
      <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;margin-bottom:16px;">
        <p style="margin:0;color:var(--cream-muted);font-size:0.86rem;">${escapeHtml(tr(l, 'Manage Shalimar Hotel dining-hall waiters and shift status.', 'ویٹر اکاؤنٹس اور شفٹ کی تفصیلات منظم کریں۔'))}</p>
        <button type="button" class="btn btn-gold btn-sm" id="add-waiter-btn">&#43; ${escapeHtml(tr(l, 'Add Waiter', 'نیا ویٹر شامل کریں'))}</button>
      </div>
      ${waiters.length === 0
        ? `<p style="text-align:center;color:var(--cream-muted);padding:32px;">${escapeHtml(tr(l, 'No waiter accounts added yet.', 'ابھی تک کوئی ویٹر شامل نہیں کیا گیا۔'))}</p>`
        : `<div class="orders-grid">
            ${waiters.map(w => `
              <div class="order-card">
                <div style="display:flex;justify-content:space-between;align-items:center;">
                  <div>
                    <strong style="color:var(--cream-pure);">${escapeHtml(w.name)}</strong>
                    <div style="font-size:0.78rem;color:var(--gold-primary);">${escapeHtml(w.staffCode)} • ${escapeHtml(w.shift.replace('_', ' '))}</div>
                    ${w.phone ? `<div style="font-size:0.78rem;color:var(--cream-muted);">&#128222; ${escapeHtml(w.phone)}</div>` : ''}
                  </div>
                  <span class="status-badge ${w.active ? 'status-READY' : 'status-CANCELLED'}">${w.active ? tr(l, 'Active', 'فعال') : tr(l, 'Off Duty', 'آف ڈیوٹی')}</span>
                </div>
                <div style="display:flex;justify-content:flex-end;gap:8px;padding-top:6px;border-top:1px solid var(--gold-subtle);">
                  <button type="button" class="btn btn-outline btn-sm" data-toggle-waiter="${escapeHtml(w.id)}">${w.active ? tr(l, 'Set Off Duty', 'آف ڈیوٹی') : tr(l, 'Set Active', 'فعال کریں')}</button>
                  <button type="button" class="btn btn-danger btn-sm" data-delete-waiter="${escapeHtml(w.id)}">&#128465;</button>
                </div>
              </div>
            `).join('')}
          </div>`
      }
    `;
  } else if (state.ownerTab === 'reviews') {
    tabContent = `
      <div class="order-card" style="margin-bottom:18px;flex-direction:row;flex-wrap:wrap;align-items:center;gap:20px;">
        <div style="min-width:120px;text-align:center;">
          <div style="font-family:var(--font-display);font-size:2.4rem;font-weight:800;color:var(--gold-bright);">
            ${fbSummary.totalReviews > 0 ? fbSummary.averageRating.toFixed(1) : '0.0'}
          </div>
          <div style="color:var(--gold-bright);font-size:1.1rem;">${starsString(fbSummary.averageRating)}</div>
          <div style="font-size:0.78rem;color:var(--cream-muted);">${fbSummary.totalReviews} ${escapeHtml(tr(l, 'reviews', 'آراء'))}</div>
        </div>
        <div style="flex:1;min-width:220px;display:flex;flex-direction:column;gap:6px;">
          ${[5, 4, 3, 2, 1].map(star => {
            const c = fbSummary.starCounts[star] || 0;
            const pct = fbSummary.totalReviews > 0 ? Math.round((c / fbSummary.totalReviews) * 100) : 0;
            return `
              <div class="bar-row">
                <span style="width:28px;color:var(--gold-bright);font-weight:700;">${star}★</span>
                <div class="bar-track"><div class="bar-fill" style="width:${pct}%"></div></div>
                <span style="width:26px;text-align:end;color:var(--cream-muted);">${c}</span>
              </div>
            `;
          }).join('')}
        </div>
      </div>

      ${feedback.length === 0
        ? `<p style="text-align:center;color:var(--cream-muted);padding:32px;">${escapeHtml(tr(l, 'No guest reviews yet. Customers can submit a 1–5 star rating after an order is marked Served.', 'ابھی تک کوئی رائے موصول نہیں ہوئی۔ آرڈر سرو ہونے کے بعد مہمان ریٹنگ دے سکتے ہیں۔'))}</p>`
        : `<div class="orders-grid">
            ${feedback.map(f => `
              <div class="order-card">
                <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;">
                  <div>
                    <strong style="color:var(--cream-pure);">${escapeHtml(f.customerName || tr(l, 'Valued Guest', 'معزز مہمان'))}</strong>
                    <div style="font-size:0.76rem;color:var(--cream-muted);">${escapeHtml(f.tableNumber)} • ${escapeHtml(f.orderNumber)} • ${escapeHtml(formatTime(f.createdAt))}</div>
                  </div>
                  <button type="button" class="btn btn-danger btn-sm" data-delete-feedback="${escapeHtml(f.id)}" aria-label="Delete review">&#128465;</button>
                </div>
                <div style="color:var(--gold-bright);font-weight:700;">${starsString(f.rating)} <span style="font-size:0.84rem;">${f.rating}/5</span></div>
                ${f.itemsSummary ? `<div style="font-size:0.78rem;color:var(--cream-muted);">${escapeHtml(f.itemsSummary)}</div>` : ''}
                ${f.comment ? `<div style="background:rgba(212,175,55,0.08);border-radius:10px;padding:8px 12px;font-style:italic;color:var(--cream-soft);font-size:0.88rem;">“${escapeHtml(f.comment)}”</div>` : ''}
              </div>
            `).join('')}
          </div>`
      }
    `;
  } else if (state.ownerTab === 'settings') {
    const existingFb = store.getFirebaseConfig();
    tabContent = `
      <div class="qr-hub-grid">
        <div class="order-card">
          <strong style="color:var(--gold-bright);">&#128274; ${escapeHtml(tr(l, 'Security PINs (SHA-256 Hashed)', 'سیکیورٹی پن تبدیل کریں'))}</strong>
          <form id="update-pins-form" style="display:flex;flex-direction:column;gap:10px;margin-top:8px;">
            <div class="form-group">
              <label class="form-label" for="new-owner-pin">${escapeHtml(tr(l, 'New Owner PIN (4–8 digits)', 'نیا اونر پن'))}</label>
              <input id="new-owner-pin" type="password" inputmode="numeric" pattern="[0-9]{4,8}" class="form-control" placeholder="Leave blank to keep current">
            </div>
            <div class="form-group">
              <label class="form-label" for="new-waiter-pin">${escapeHtml(tr(l, 'New Waiter PIN (4–8 digits)', 'نیا ویٹر پن'))}</label>
              <input id="new-waiter-pin" type="password" inputmode="numeric" pattern="[0-9]{4,8}" class="form-control" placeholder="Leave blank to keep current">
            </div>
            <button type="submit" class="btn btn-gold btn-sm">${escapeHtml(tr(l, 'Update PINs', 'پن محفوظ کریں'))}</button>
          </form>
        </div>

        <div class="order-card">
          <strong style="color:var(--gold-bright);">&#128190; ${escapeHtml(tr(l, 'Menu Backup & Reset', 'مینو بیک اپ اور ری سیٹ'))}</strong>
          <p style="font-size:0.82rem;color:var(--cream-muted);margin:4px 0;">${escapeHtml(tr(l, 'Export your menu as JSON or restore the verified Shalimar Hotel default catalog.', 'اپنا مینو محفوظ کریں یا اصل تصدیق شدہ مینو بحال کریں۔'))}</p>
          <div style="display:flex;flex-wrap:wrap;gap:8px;">
            <button type="button" class="btn btn-outline btn-sm" id="export-menu-btn">&#11015; Export JSON</button>
            <button type="button" class="btn btn-danger btn-sm" id="reset-menu-btn">&#8634; Reset Default Menu</button>
          </div>
          <div class="ornament-divider" style="margin:12px 0;">&#10022;</div>
          <strong style="color:var(--gold-bright);font-size:0.9rem;">&#9729; Optional Firebase Web Sync</strong>
          <p style="font-size:0.78rem;color:var(--cream-muted);margin:2px 0;">
            ${existingFb
              ? `Configured project: ${escapeHtml(existingFb.projectId)}. No keys are hardcoded in the repository.`
              : 'Your Android app uses google-services.json. To sync this static website with Firestore across separate phones, register a Firebase Web App in Firebase Console and save its public config in your browser here.'
            }
          </p>
          <form id="firebase-cfg-form" style="display:flex;flex-direction:column;gap:8px;">
            <input id="fb-project-id" class="form-control" placeholder="Firebase Project ID" value="${escapeHtml(existingFb?.projectId || '')}">
            <input id="fb-database-id" class="form-control" placeholder="Firestore Database ID (e.g. (default))" value="${escapeHtml(existingFb?.databaseId || '')}">
            <div style="display:flex;gap:8px;">
              <button type="submit" class="btn btn-outline btn-sm">Save Project Reference</button>
              ${existingFb ? '<button type="button" class="btn btn-danger btn-sm" id="clear-fb-btn">Clear</button>' : ''}
            </div>
          </form>
        </div>
      </div>
    `;
  }

  return `
    <section class="dashboard-shell">
      <div class="container">
        <div class="panel">
          <div class="dashboard-header">
            <div>
              <h1 class="section-title" style="font-size:1.55rem;">&#128081; ${escapeHtml(tr(l, 'Owner Dashboard — Malik Nazir', 'اونر ڈیش بورڈ — ملک نذیر'))}</h1>
              <p class="section-sub">${escapeHtml(tr(l, 'Shalimar Hotel & Family Restaurant, Chakwal • Real-time management', 'شالیمار ہوٹل اینڈ فیملی ریسٹورنٹ، چکوال • لائیو مینجمنٹ'))}</p>
            </div>
            <div style="display:flex;align-items:center;gap:8px;">
              <span class="live-badge"><span class="live-dot"></span> LIVE</span>
              <button type="button" class="btn btn-outline btn-sm" id="lock-owner-btn">&#128274; ${escapeHtml(tr(l, 'Lock', 'لاک'))}</button>
            </div>
          </div>

          <div class="tabs-bar">
            ${[
              ['sales', tr(l, 'Sales', 'سیلز')],
              ['menu', `${tr(l, 'Menu', 'مینو')} (${menu.length})`],
              ['orders', `${tr(l, 'Orders', 'آرڈرز')} (${orders.length})`],
              ['waiters', `${tr(l, 'Waiters', 'ویٹرز')} (${waiters.length})`],
              ['reviews', `${tr(l, 'Reviews', 'آراء')} (${feedback.length})`],
              ['settings', tr(l, 'Settings', 'سیٹنگز')]
            ].map(([key, label]) => `
              <button type="button" class="chip ${state.ownerTab === key ? 'active' : ''}" data-owner-tab="${key}">${escapeHtml(label)}</button>
            `).join('')}
          </div>

          ${tabContent}
        </div>
      </div>
    </section>
  `;
}

// ---------- Cart Drawer ----------
function renderCartDrawer() {
  const l = state.lang;
  const drawer = document.getElementById('cart-drawer');
  const subtotal = state.cart.reduce((s, c) => s + c.unitPrice * c.quantity, 0);

  drawer.innerHTML = `
    <div style="display:flex;justify-content:space-between;align-items:center;padding-bottom:14px;border-bottom:1px solid var(--gold-subtle);">
      <h2 id="cart-drawer-title" style="margin:0;color:var(--gold-bright);font-family:var(--font-display);font-size:1.25rem;">
        &#128722; ${escapeHtml(tr(l, 'Your Order', 'آپ کا آرڈر'))}
      </h2>
      <button type="button" class="btn btn-outline btn-sm" id="close-cart-btn" aria-label="Close cart">&times;</button>
    </div>

    ${state.cart.length === 0
      ? `<div style="flex:1;display:grid;place-items:center;text-align:center;color:var(--cream-muted);padding:32px;">
           <div>
             <div style="font-size:2.4rem;margin-bottom:8px;">&#127869;</div>
             <p>${escapeHtml(tr(l, 'Your order cart is empty. Add dishes from the menu to begin.', 'آپ کی ٹوکری خالی ہے۔ مینو سے ڈشز شامل کریں۔'))}</p>
           </div>
         </div>`
      : `
        <div style="flex:1;overflow-y:auto;padding:14px 0;display:flex;flex-direction:column;gap:10px;">
          ${state.cart.map(c => `
            <div style="display:flex;gap:10px;align-items:center;background:rgba(255,255,255,0.04);border:1px solid var(--gold-subtle);border-radius:12px;padding:10px;">
              <img src="${escapeHtml(c.image)}" alt="${escapeHtml(c.nameEn)}" style="width:54px;height:54px;border-radius:8px;object-fit:cover;flex-shrink:0;">
              <div style="flex:1;min-width:0;">
                <strong style="display:block;font-size:0.92rem;color:var(--cream-pure);">${escapeHtml(l === 'ur' ? c.nameUr : c.nameEn)}</strong>
                <div style="font-size:0.76rem;color:var(--gold-primary);">${escapeHtml(c.portion === 'HALF' ? tr(l, 'Half', 'ہاف') : tr(l, 'Full', 'فل'))} • ${escapeHtml(formatPkr(c.unitPrice, l))}</div>
              </div>
              <div style="display:flex;align-items:center;gap:6px;">
                <button type="button" class="btn btn-outline btn-sm" style="padding:2px 9px;min-height:30px;" data-cart-delta="-1" data-cart-key="${escapeHtml(c.key)}">−</button>
                <strong style="min-width:18px;text-align:center;">${c.quantity}</strong>
                <button type="button" class="btn btn-gold btn-sm" style="padding:2px 9px;min-height:30px;" data-cart-delta="1" data-cart-key="${escapeHtml(c.key)}">+</button>
              </div>
            </div>
          `).join('')}
        </div>

        <form id="checkout-form" style="border-top:1px solid var(--gold-subtle);padding-top:14px;display:flex;flex-direction:column;gap:10px;">
          <div class="form-group">
            <label class="form-label" for="checkout-table">${escapeHtml(tr(l, 'Table Number *', 'ٹیبل نمبر *'))}</label>
            <input id="checkout-table" class="form-control" required value="${escapeHtml(state.activeTable || 'Table 1')}" placeholder="e.g. Table 4">
          </div>
          <div class="form-group">
            <label class="form-label" for="checkout-name">${escapeHtml(tr(l, 'Guest Name (optional)', 'مہمان کا نام (اختیاری)'))}</label>
            <input id="checkout-name" class="form-control" placeholder="${escapeHtml(tr(l, 'e.g. Ahmed Family', 'مثلاً احمد فیملی'))}">
          </div>
          <div class="form-group">
            <label class="form-label" for="checkout-notes">${escapeHtml(tr(l, 'Kitchen Notes (optional)', 'کچن ہدایات (اختیاری)'))}</label>
            <input id="checkout-notes" class="form-control" placeholder="${escapeHtml(tr(l, 'Less spicy, extra raita...', 'کم مرچ، اضافی رائتہ...'))}">
          </div>
          <div style="display:flex;justify-content:space-between;align-items:center;font-size:1.08rem;padding:4px 0;">
            <span>${escapeHtml(tr(l, 'Total Amount', 'کل رقم'))}</span>
            <strong style="color:var(--gold-bright);">${escapeHtml(formatPkr(subtotal, l))}</strong>
          </div>
          <button type="submit" class="btn btn-gold" style="width:100%;">
            &#10004; ${escapeHtml(tr(l, 'Submit Order to Kitchen', 'آرڈر کچن کو بھیجیں'))}
          </button>
        </form>
      `
    }
  `;

  drawer.querySelector('#close-cart-btn')?.addEventListener('click', closeCartDrawer);
  drawer.querySelectorAll('[data-cart-delta]').forEach(btn => {
    btn.addEventListener('click', () => {
      updateCartQty(btn.dataset.cartKey, Number(btn.dataset.cartDelta));
    });
  });
  drawer.querySelector('#checkout-form')?.addEventListener('submit', (e) => {
    e.preventDefault();
    const tableNumber = drawer.querySelector('#checkout-table').value.trim();
    if (!tableNumber) return;
    const customerName = drawer.querySelector('#checkout-name').value.trim();
    const notes = drawer.querySelector('#checkout-notes').value.trim();
    const order = store.placeOrder({
      tableNumber,
      customerName,
      notes,
      items: state.cart.map(c => ({ ...c })),
      source: state.orderSource
    });
    state.cart = [];
    state.activeTable = tableNumber;
    closeCartDrawer();
    updateHeaderState();
    render();
    showToast(tr(l, `Order ${order.orderNumber} sent for ${order.tableNumber}!`, `آرڈر ${order.orderNumber} (${order.tableNumber}) بھیج دیا گیا!`));
  });
}

function openCartDrawer() {
  renderCartDrawer();
  document.getElementById('cart-backdrop').classList.remove('hidden');
}

function closeCartDrawer() {
  document.getElementById('cart-backdrop').classList.add('hidden');
}

// ---------- Modals ----------
function openModal(html) {
  const host = document.getElementById('modal-body');
  host.innerHTML = html;
  document.getElementById('modal-backdrop').classList.remove('hidden');
  return host;
}

function closeModal() {
  document.getElementById('modal-backdrop').classList.add('hidden');
  document.getElementById('modal-body').innerHTML = '';
}

function openDishEditorModal(editingItem = null) {
  const l = state.lang;
  const item = editingItem || {
    id: null,
    nameEn: '',
    nameUr: '',
    category: 'CHICKEN_KARAHI',
    descriptionEn: '',
    descriptionUr: '',
    fullPrice: 0,
    halfPrice: '',
    priceConfirmed: true,
    featuredSpecial: false,
    available: true,
    imageKey: 'chicken_karahi',
    customImageData: null
  };
  let pendingCustomImage = item.customImageData || null;

  const host = openModal(`
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:14px;">
      <h2 style="margin:0;color:var(--gold-bright);font-family:var(--font-display);font-size:1.2rem;">
        ${escapeHtml(editingItem ? tr(l, 'Edit Dish', 'ڈش میں ترمیم') : tr(l, 'Add New Dish', 'نئی ڈش شامل کریں'))}
      </h2>
      <button type="button" class="btn btn-outline btn-sm" id="modal-close-btn">&times;</button>
    </div>
    <form id="dish-editor-form" class="form-grid">
      <div class="form-group">
        <label class="form-label" for="de-name-en">Food Name (English) *</label>
        <input id="de-name-en" class="form-control" required value="${escapeHtml(item.nameEn)}" placeholder="e.g. Chicken Karahi">
      </div>
      <div class="form-group">
        <label class="form-label" for="de-name-ur">Food Name (Urdu)</label>
        <input id="de-name-ur" class="form-control" value="${escapeHtml(item.nameUr)}" placeholder="مثلاً چکن کڑاہی">
      </div>
      <div class="form-group">
        <label class="form-label" for="de-cat">Category</label>
        <select id="de-cat" class="form-control">
          ${CATEGORIES.filter(c => c.key !== 'ALL').map(c => `<option value="${c.key}" ${item.category === c.key ? 'selected' : ''}>${escapeHtml(c.en)}</option>`).join('')}
        </select>
      </div>
      <div class="form-group">
        <label class="form-label" for="de-img-key">Built-in Photo</label>
        <select id="de-img-key" class="form-control">
          ${IMAGE_OPTIONS.map(o => `<option value="${o.key}" ${item.imageKey === o.key ? 'selected' : ''}>${escapeHtml(o.label)}</option>`).join('')}
        </select>
      </div>
      <div class="form-group">
        <label class="form-label" for="de-full">Full Price (PKR)</label>
        <input id="de-full" type="number" min="0" step="10" class="form-control" value="${Number(item.fullPrice) || 0}">
      </div>
      <div class="form-group">
        <label class="form-label" for="de-half">Half Price (PKR, optional)</label>
        <input id="de-half" type="number" min="0" step="10" class="form-control" value="${item.halfPrice !== null && item.halfPrice !== undefined && item.halfPrice !== '' ? Number(item.halfPrice) : ''}" placeholder="Leave blank if none">
      </div>
      <div class="form-group full">
        <label class="form-label" for="de-photo-file">Upload Custom Food Picture (optional)</label>
        <div style="display:flex;align-items:center;gap:12px;flex-wrap:wrap;">
          <img id="de-preview" src="${escapeHtml(resolveDishImage(item))}" alt="Preview" style="width:74px;height:56px;object-fit:cover;border-radius:10px;border:1px solid var(--gold-primary);">
          <input id="de-photo-file" type="file" accept="image/*" class="form-control" style="flex:1;min-width:180px;">
          ${pendingCustomImage ? '<button type="button" class="btn btn-outline btn-sm" id="de-clear-photo">Use Built-in</button>' : ''}
        </div>
      </div>
      <div class="form-group full">
        <label class="form-label" for="de-desc-en">Description (English)</label>
        <textarea id="de-desc-en" class="form-control" rows="2">${escapeHtml(item.descriptionEn || '')}</textarea>
      </div>
      <div class="form-group full">
        <label class="form-label" for="de-desc-ur">Description (Urdu)</label>
        <textarea id="de-desc-ur" class="form-control" rows="2">${escapeHtml(item.descriptionUr || '')}</textarea>
      </div>
      <div class="form-group full" style="display:flex;flex-direction:row;flex-wrap:wrap;gap:16px;padding:4px 0;">
        <label style="display:flex;align-items:center;gap:6px;font-size:0.86rem;"><input id="de-confirmed" type="checkbox" ${item.priceConfirmed ? 'checked' : ''}> Price Confirmed</label>
        <label style="display:flex;align-items:center;gap:6px;font-size:0.86rem;"><input id="de-special" type="checkbox" ${item.featuredSpecial ? 'checked' : ''}> Today's Special ★</label>
        <label style="display:flex;align-items:center;gap:6px;font-size:0.86rem;"><input id="de-avail" type="checkbox" ${item.available ? 'checked' : ''}> Available</label>
      </div>
      <div class="form-group full" style="display:flex;flex-direction:row;justify-content:flex-end;gap:8px;margin-top:6px;">
        <button type="button" class="btn btn-outline btn-sm" id="de-cancel">Cancel</button>
        <button type="submit" class="btn btn-gold btn-sm">Save Dish</button>
      </div>
    </form>
  `);

  host.querySelector('#modal-close-btn').addEventListener('click', closeModal);
  host.querySelector('#de-cancel').addEventListener('click', closeModal);
  host.querySelector('#de-img-key').addEventListener('change', (e) => {
    if (!pendingCustomImage) {
      host.querySelector('#de-preview').src = BUILTIN_IMAGES[e.target.value] || BUILTIN_IMAGES.chicken_karahi;
    }
  });
  host.querySelector('#de-clear-photo')?.addEventListener('click', () => {
    pendingCustomImage = null;
    const key = host.querySelector('#de-img-key').value;
    host.querySelector('#de-preview').src = BUILTIN_IMAGES[key] || BUILTIN_IMAGES.chicken_karahi;
  });
  host.querySelector('#de-photo-file').addEventListener('change', async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      pendingCustomImage = await compressImageFile(file);
      host.querySelector('#de-preview').src = pendingCustomImage;
    } catch (err) {
      showToast(err.message);
    }
  });
  host.querySelector('#dish-editor-form').addEventListener('submit', (e) => {
    e.preventDefault();
    const nameEn = host.querySelector('#de-name-en').value.trim();
    if (!nameEn) return;
    const nameUr = host.querySelector('#de-name-ur').value.trim() || nameEn;
    const fullPrice = Math.max(0, Number(host.querySelector('#de-full').value) || 0);
    const halfRaw = host.querySelector('#de-half').value.trim();
    const halfPrice = halfRaw === '' ? null : Math.max(0, Number(halfRaw) || 0);
    const priceConfirmed = host.querySelector('#de-confirmed').checked && fullPrice > 0;

    store.upsertMenuItem({
      id: item.id,
      nameEn,
      nameUr,
      category: host.querySelector('#de-cat').value,
      imageKey: host.querySelector('#de-img-key').value,
      customImageData: pendingCustomImage,
      fullPrice,
      halfPrice,
      priceConfirmed,
      featuredSpecial: host.querySelector('#de-special').checked,
      available: host.querySelector('#de-avail').checked,
      descriptionEn: host.querySelector('#de-desc-en').value.trim(),
      descriptionUr: host.querySelector('#de-desc-ur').value.trim()
    });
    closeModal();
    render();
    showToast(tr(l, `Saved "${nameEn}" to live menu.`, `"${nameUr}" مینو میں محفوظ ہو گیا۔`));
  });
}

function openAddWaiterModal() {
  const l = state.lang;
  const host = openModal(`
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:14px;">
      <h2 style="margin:0;color:var(--gold-bright);font-family:var(--font-display);font-size:1.2rem;">${escapeHtml(tr(l, 'Add Waiter Account', 'نیا ویٹر شامل کریں'))}</h2>
      <button type="button" class="btn btn-outline btn-sm" id="modal-close-btn">&times;</button>
    </div>
    <form id="waiter-form" class="form-grid">
      <div class="form-group">
        <label class="form-label" for="wf-name">Full Name *</label>
        <input id="wf-name" class="form-control" required placeholder="e.g. Bilal Ahmed">
      </div>
      <div class="form-group">
        <label class="form-label" for="wf-code">Staff Code *</label>
        <input id="wf-code" class="form-control" required placeholder="e.g. WTR-01">
      </div>
      <div class="form-group">
        <label class="form-label" for="wf-phone">Phone (optional)</label>
        <input id="wf-phone" class="form-control" placeholder="+92 300 0000000">
      </div>
      <div class="form-group">
        <label class="form-label" for="wf-shift">Shift</label>
        <select id="wf-shift" class="form-control">
          <option value="MORNING">Morning</option>
          <option value="EVENING">Evening</option>
          <option value="FULL_DAY" selected>Full Day</option>
        </select>
      </div>
      <div class="form-group full" style="display:flex;flex-direction:row;justify-content:flex-end;gap:8px;margin-top:6px;">
        <button type="button" class="btn btn-outline btn-sm" id="wf-cancel">Cancel</button>
        <button type="submit" class="btn btn-gold btn-sm">Add Waiter</button>
      </div>
    </form>
  `);
  host.querySelector('#modal-close-btn').addEventListener('click', closeModal);
  host.querySelector('#wf-cancel').addEventListener('click', closeModal);
  host.querySelector('#waiter-form').addEventListener('submit', (e) => {
    e.preventDefault();
    store.addWaiter({
      name: host.querySelector('#wf-name').value,
      staffCode: host.querySelector('#wf-code').value,
      phone: host.querySelector('#wf-phone').value,
      shift: host.querySelector('#wf-shift').value
    });
    closeModal();
    render();
    showToast(tr(l, 'Waiter account added.', 'ویٹر شامل کر دیا گیا۔'));
  });
}

function openFeedbackModal(order) {
  const l = state.lang;
  let chosenRating = 5;
  const host = openModal(`
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;">
      <h2 style="margin:0;color:var(--gold-bright);font-family:var(--font-display);font-size:1.2rem;">
        &#9733; ${escapeHtml(tr(l, 'Rate Your Meal', 'اپنے کھانے کو ریٹ کریں'))}
      </h2>
      <button type="button" class="btn btn-outline btn-sm" id="modal-close-btn">&times;</button>
    </div>
    <p style="margin:0 0 8px;color:var(--cream-muted);font-size:0.86rem;">
      ${escapeHtml(order.orderNumber)} • ${escapeHtml(order.tableNumber)}
    </p>
    <div class="star-picker" id="fb-stars" role="radiogroup" aria-label="Star rating">
      ${[1, 2, 3, 4, 5].map(n => `<button type="button" class="star-btn active" data-star="${n}" aria-label="${n} stars">★</button>`).join('')}
    </div>
    <div class="category-chips" style="justify-content:center;margin-bottom:14px;">
      ${PRAISE_CHIPS.map(p => `<button type="button" class="chip" data-praise="${escapeHtml(l === 'ur' ? p.ur : p.en)}">${escapeHtml(l === 'ur' ? p.ur : p.en)}</button>`).join('')}
    </div>
    <form id="fb-form" style="display:flex;flex-direction:column;gap:10px;">
      <div class="form-group">
        <label class="form-label" for="fb-name">${escapeHtml(tr(l, 'Your Name (optional)', 'آپ کا نام (اختیاری)'))}</label>
        <input id="fb-name" class="form-control" value="${escapeHtml(order.customerName || '')}" placeholder="${escapeHtml(tr(l, 'Valued Guest', 'معزز مہمان'))}">
      </div>
      <div class="form-group">
        <label class="form-label" for="fb-comment">${escapeHtml(tr(l, 'Optional Comment', 'اختیاری تبصرہ'))}</label>
        <textarea id="fb-comment" class="form-control" rows="3" maxlength="400" placeholder="${escapeHtml(tr(l, 'Tell Malik Nazir how you enjoyed your meal...', 'اپنے تجربے کے بارے میں لکھیں...'))}"></textarea>
      </div>
      <button type="submit" class="btn btn-gold" style="width:100%;">${escapeHtml(tr(l, 'Submit Feedback', 'رائے بھیجیں'))}</button>
    </form>
  `);

  const syncStars = () => {
    host.querySelectorAll('[data-star]').forEach(btn => {
      btn.classList.toggle('active', Number(btn.dataset.star) <= chosenRating);
    });
  };
  host.querySelector('#modal-close-btn').addEventListener('click', closeModal);
  host.querySelectorAll('[data-star]').forEach(btn => {
    btn.addEventListener('click', () => {
      chosenRating = Number(btn.dataset.star);
      syncStars();
    });
  });
  host.querySelectorAll('[data-praise]').forEach(btn => {
    btn.addEventListener('click', () => {
      const ta = host.querySelector('#fb-comment');
      const phrase = btn.dataset.praise;
      ta.value = ta.value.trim() ? `${ta.value.trim()}, ${phrase}` : phrase;
    });
  });
  host.querySelector('#fb-form').addEventListener('submit', (e) => {
    e.preventDefault();
    try {
      store.submitFeedback({
        order,
        rating: chosenRating,
        customerName: host.querySelector('#fb-name').value,
        comment: host.querySelector('#fb-comment').value
      });
      closeModal();
      render();
      showToast(tr(l, 'Thank you! Your review is now visible in the Owner Dashboard.', 'شکریہ! آپ کی رائے اونر ڈیش بورڈ میں شامل ہو گئی ہے۔'));
    } catch (err) {
      showToast(err.message);
    }
  });
}

// ---------- Camera QR Scanner ----------
async function startCameraScanner() {
  const l = state.lang;
  const video = document.getElementById('qr-video');
  const statusEl = document.getElementById('qr-scan-status');
  const startBtn = document.getElementById('start-scan-btn');
  const stopBtn = document.getElementById('stop-scan-btn');

  if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
    statusEl.textContent = tr(l, 'Camera access requires HTTPS or a mobile browser. Enter your table number below.', 'کیمرہ استعمال کرنے کے لیے HTTPS درکار ہے۔ نیچے ٹیبل نمبر درج کریں۔');
    return;
  }

  try {
    state.scannerStream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: 'environment' } });
    video.srcObject = state.scannerStream;
    await video.play();
    video.classList.remove('hidden');
    startBtn.classList.add('hidden');
    stopBtn.classList.remove('hidden');

    if ('BarcodeDetector' in window) {
      const detector = new window.BarcodeDetector({ formats: ['qr_code'] });
      statusEl.textContent = tr(l, 'Scanning… point camera at a Shalimar Hotel table QR code.', 'اسکین جاری ہے… کیمرہ ٹیبل کیو آر کوڈ کے سامنے رکھیں۔');
      const tick = async () => {
        if (!state.scannerStream) return;
        try {
          const codes = await detector.detect(video);
          if (codes.length > 0) {
            const raw = codes[0].rawValue || '';
            let foundTable = 'Table 1';
            try {
              const u = new URL(raw);
              foundTable = u.searchParams.get('table') || foundTable;
            } catch {
              if (raw.trim()) foundTable = raw.trim().slice(0, 32);
            }
            stopScanner();
            state.activeTable = foundTable;
            state.orderSource = 'QR_SCAN';
            showToast(tr(l, `QR detected: ${foundTable}`, `کیو آر اسکین: ${foundTable}`));
            setView('menu');
            return;
          }
        } catch { /* ignore transient frames */ }
        state.scannerLoopId = requestAnimationFrame(tick);
      };
      state.scannerLoopId = requestAnimationFrame(tick);
    } else {
      statusEl.textContent = tr(l, 'Camera active. Your browser does not support automatic QR decoding — use your phone camera app or enter table number below.', 'کیمرہ آن ہے، لیکن یہ براؤزر خودکار کیو آر ڈی کوڈنگ سپورٹ نہیں کرتا۔');
    }
  } catch {
    statusEl.textContent = tr(l, 'Camera permission denied. Please enter your table number below.', 'کیمرہ کی اجازت نہیں ملی۔ نیچے ٹیبل نمبر درج کریں۔');
  }
}

// ---------- Main Render + Event Binding ----------
function render() {
  updateHeaderState();
  const root = document.getElementById('app-root');

  if (state.view === 'home') root.innerHTML = renderHomeView();
  else if (state.view === 'menu') root.innerHTML = renderMenuView(false);
  else if (state.view === 'specials') root.innerHTML = renderMenuView(true);
  else if (state.view === 'qr') root.innerHTML = renderQrView();
  else if (state.view === 'waiter') root.innerHTML = renderWaiterView();
  else if (state.view === 'owner') root.innerHTML = renderOwnerView();

  // Render QR canvases
  const heroCanvas = document.getElementById('hero-qr-canvas');
  if (heroCanvas) {
    renderQrToCanvas(heroCanvas, buildTableQrUrl('Table 1'), 200);
  }
  const mainQrCanvas = document.getElementById('main-qr-canvas');
  if (mainQrCanvas) {
    renderQrToCanvas(mainQrCanvas, buildTableQrUrl(state.qrTableInput), 240);
  }

  // View navigation buttons inside root
  root.querySelectorAll('[data-view]').forEach(el => {
    el.addEventListener('click', () => setView(el.dataset.view));
  });

  // Dish portion & add-to-order
  root.querySelectorAll('[data-portion-dish]').forEach(btn => {
    btn.addEventListener('click', () => {
      state.portionByDish[btn.dataset.portionDish] = btn.dataset.portion;
      render();
    });
  });
  root.querySelectorAll('[data-add-dish]').forEach(btn => {
    btn.addEventListener('click', () => addToCart(btn.dataset.addDish));
  });

  // Search & category filter
  const searchInput = document.getElementById('menu-search-input');
  if (searchInput) {
    searchInput.addEventListener('input', (e) => {
      const pos = e.target.selectionStart;
      state.searchQuery = e.target.value;
      render();
      const again = document.getElementById('menu-search-input');
      if (again) {
        again.focus();
        again.setSelectionRange(pos, pos);
      }
    });
  }
  root.querySelectorAll('[data-category]').forEach(btn => {
    btn.addEventListener('click', () => {
      state.selectedCategory = btn.dataset.category;
      render();
    });
  });

  // Reference banner zoom modal
  document.getElementById('ref-banner-img')?.addEventListener('click', () => {
    const host = openModal(`
      <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:10px;">
        <strong style="color:var(--gold-bright);">Original Reference Menu Banner</strong>
        <button type="button" class="btn btn-outline btn-sm" id="modal-close-btn">&times;</button>
      </div>
      <img src="assets/original-menu-banner.png" alt="Original reference menu banner zoomed" style="width:100%;border-radius:12px;">
    `);
    host.querySelector('#modal-close-btn').addEventListener('click', closeModal);
  });

  // Rate served order button
  root.querySelectorAll('[data-rate-order]').forEach(btn => {
    btn.addEventListener('click', () => {
      const order = store.getOrders().find(o => o.id === btn.dataset.rateOrder);
      if (order) openFeedbackModal(order);
    });
  });

  // QR page controls
  const qrInput = document.getElementById('qr-table-input');
  if (qrInput) {
    qrInput.addEventListener('input', (e) => {
      state.qrTableInput = e.target.value || 'Table 1';
      const canvas = document.getElementById('main-qr-canvas');
      if (canvas) renderQrToCanvas(canvas, buildTableQrUrl(state.qrTableInput), 240);
      const urlField = document.getElementById('qr-encoded-url');
      if (urlField) urlField.value = buildTableQrUrl(state.qrTableInput);
    });
  }
  root.querySelectorAll('[data-preset-table]').forEach(btn => {
    btn.addEventListener('click', () => {
      state.qrTableInput = btn.dataset.presetTable;
      render();
    });
  });
  document.getElementById('download-qr-btn')?.addEventListener('click', () => {
    const canvas = document.getElementById('main-qr-canvas');
    if (!canvas) return;
    const link = document.createElement('a');
    link.download = `shalimar-qr-${state.qrTableInput.toLowerCase().replace(/[^a-z0-9]+/g, '-')}.png`;
    link.href = canvas.toDataURL('image/png');
    link.click();
  });
  document.getElementById('print-qr-btn')?.addEventListener('click', () => window.print());
  document.getElementById('copy-qr-url-btn')?.addEventListener('click', async () => {
    try {
      await navigator.clipboard.writeText(buildTableQrUrl(state.qrTableInput));
      showToast(tr(state.lang, 'QR menu link copied!', 'لنک کاپی ہو گیا!'));
    } catch {
      showToast(buildTableQrUrl(state.qrTableInput));
    }
  });
  document.getElementById('simulate-qr-btn')?.addEventListener('click', () => {
    state.activeTable = state.qrTableInput || 'Table 1';
    state.orderSource = 'QR_SCAN';
    setView('menu');
  });
  document.getElementById('start-scan-btn')?.addEventListener('click', startCameraScanner);
  document.getElementById('stop-scan-btn')?.addEventListener('click', () => {
    stopScanner();
    render();
  });
  document.getElementById('apply-manual-table-btn')?.addEventListener('click', () => {
    const val = document.getElementById('manual-table-input').value.trim();
    if (!val) return;
    state.activeTable = val;
    state.orderSource = 'QR_SCAN';
    setView('menu');
  });

  // PIN Auth Form (Owner / Waiter)
  const pinForm = document.getElementById('pin-auth-form');
  if (pinForm) {
    pinForm.addEventListener('submit', async (e) => {
      e.preventDefault();
      const role = pinForm.dataset.role;
      const pin = document.getElementById('pin-input').value.trim();
      const confirmEl = document.getElementById('pin-confirm-input');
      const errEl = document.getElementById('pin-error');
      errEl.textContent = '';

      if (!store.hasPin(role)) {
        if (confirmEl && pin !== confirmEl.value.trim()) {
          errEl.textContent = tr(state.lang, 'PINs do not match.', 'دونوں پن ایک جیسے نہیں ہیں۔');
          return;
        }
        try {
          await store.setPin(role, pin);
          if (role === 'owner') state.ownerUnlocked = true;
          else state.waiterUnlocked = true;
          render();
          showToast(tr(state.lang, 'Security PIN saved & unlocked.', 'پن محفوظ ہو گیا۔'));
        } catch (err) {
          errEl.textContent = err.message;
        }
      } else {
        const ok = await store.verifyPin(role, pin);
        if (!ok) {
          errEl.textContent = tr(state.lang, 'Incorrect PIN. Please try again.', 'غلط پن۔ دوبارہ کوشش کریں۔');
          return;
        }
        if (role === 'owner') state.ownerUnlocked = true;
        else state.waiterUnlocked = true;
        render();
      }
    });
  }

  // Waiter controls
  document.getElementById('toggle-sound-btn')?.addEventListener('click', () => {
    state.soundAlerts = !state.soundAlerts;
    store.savePrefs({ soundAlerts: state.soundAlerts });
    render();
  });
  document.getElementById('lock-waiter-btn')?.addEventListener('click', () => {
    state.waiterUnlocked = false;
    render();
  });
  root.querySelectorAll('[data-waiter-filter]').forEach(btn => {
    btn.addEventListener('click', () => {
      state.waiterFilter = btn.dataset.waiterFilter;
      render();
    });
  });
  root.querySelectorAll('[data-set-status]').forEach(btn => {
    btn.addEventListener('click', () => {
      const id = btn.dataset.setStatus;
      state.newOrderIds.delete(id);
      store.updateOrderStatus(id, btn.dataset.status);
      render();
    });
  });

  // Owner controls
  document.getElementById('lock-owner-btn')?.addEventListener('click', () => {
    state.ownerUnlocked = false;
    render();
  });
  root.querySelectorAll('[data-owner-tab]').forEach(btn => {
    btn.addEventListener('click', () => {
      state.ownerTab = btn.dataset.ownerTab;
      render();
    });
  });
  document.getElementById('add-dish-btn')?.addEventListener('click', () => openDishEditorModal(null));
  root.querySelectorAll('[data-edit-dish]').forEach(btn => {
    btn.addEventListener('click', () => {
      const dish = store.getMenu().find(m => m.id === btn.dataset.editDish);
      if (dish) openDishEditorModal(dish);
    });
  });
  root.querySelectorAll('[data-toggle-special]').forEach(btn => {
    btn.addEventListener('click', () => {
      const dish = store.getMenu().find(m => m.id === btn.dataset.toggleSpecial);
      if (dish) {
        store.upsertMenuItem({ ...dish, featuredSpecial: !dish.featuredSpecial });
        render();
      }
    });
  });
  root.querySelectorAll('[data-toggle-avail]').forEach(btn => {
    btn.addEventListener('click', () => {
      const dish = store.getMenu().find(m => m.id === btn.dataset.toggleAvail);
      if (dish) {
        store.upsertMenuItem({ ...dish, available: !dish.available });
        render();
      }
    });
  });
  root.querySelectorAll('[data-delete-dish]').forEach(btn => {
    btn.addEventListener('click', () => {
      const dish = store.getMenu().find(m => m.id === btn.dataset.deleteDish);
      if (dish && confirm(`Delete "${dish.nameEn}" from the menu?`)) {
        store.deleteMenuItem(dish.id);
        render();
      }
    });
  });
  root.querySelectorAll('[data-owner-order-status]').forEach(sel => {
    sel.addEventListener('change', () => {
      store.updateOrderStatus(sel.dataset.ownerOrderStatus, sel.value);
      render();
    });
  });
  document.getElementById('add-waiter-btn')?.addEventListener('click', openAddWaiterModal);
  root.querySelectorAll('[data-toggle-waiter]').forEach(btn => {
    btn.addEventListener('click', () => {
      store.toggleWaiterActive(btn.dataset.toggleWaiter);
      render();
    });
  });
  root.querySelectorAll('[data-delete-waiter]').forEach(btn => {
    btn.addEventListener('click', () => {
      if (confirm('Remove this waiter account?')) {
        store.deleteWaiter(btn.dataset.deleteWaiter);
        render();
      }
    });
  });
  root.querySelectorAll('[data-delete-feedback]').forEach(btn => {
    btn.addEventListener('click', () => {
      if (confirm('Delete this customer review?')) {
        store.deleteFeedback(btn.dataset.deleteFeedback);
        render();
      }
    });
  });
  document.getElementById('update-pins-form')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const oPin = document.getElementById('new-owner-pin').value.trim();
    const wPin = document.getElementById('new-waiter-pin').value.trim();
    try {
      if (oPin) await store.setPin('owner', oPin);
      if (wPin) await store.setPin('waiter', wPin);
      if (oPin || wPin) showToast('Security PIN(s) updated.');
      e.target.reset();
    } catch (err) {
      showToast(err.message);
    }
  });
  document.getElementById('export-menu-btn')?.addEventListener('click', () => {
    const blob = new Blob([JSON.stringify(store.getMenu(), null, 2)], { type: 'application/json' });
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = 'shalimar-hotel-menu-backup.json';
    a.click();
  });
  document.getElementById('reset-menu-btn')?.addEventListener('click', () => {
    if (confirm('Restore the default verified Shalimar Hotel menu catalog?')) {
      store.resetDefaultMenu();
      render();
      showToast('Default verified menu restored.');
    }
  });
  document.getElementById('firebase-cfg-form')?.addEventListener('submit', (e) => {
    e.preventDefault();
    const projectId = document.getElementById('fb-project-id').value.trim();
    const databaseId = document.getElementById('fb-database-id').value.trim() || '(default)';
    if (!projectId) return;
    store.saveFirebaseConfig({ projectId, databaseId });
    render();
    showToast('Firebase project reference saved locally.');
  });
  document.getElementById('clear-fb-btn')?.addEventListener('click', () => {
    store.saveFirebaseConfig(null);
    render();
  });
}

// ---------- Global Chrome Listeners ----------
function initChrome() {
  document.querySelectorAll('header [data-view], footer [data-view]').forEach(el => {
    el.addEventListener('click', (e) => {
      e.preventDefault();
      setView(el.dataset.view);
    });
  });

  document.getElementById('lang-toggle').addEventListener('click', () => {
    state.lang = state.lang === 'en' ? 'ur' : 'en';
    store.savePrefs({ lang: state.lang });
    render();
  });

  document.getElementById('open-cart-btn').addEventListener('click', openCartDrawer);
  document.getElementById('cart-backdrop').addEventListener('click', (e) => {
    if (e.target.id === 'cart-backdrop') closeCartDrawer();
  });
  document.getElementById('modal-backdrop').addEventListener('click', (e) => {
    if (e.target.id === 'modal-backdrop') closeModal();
  });

  document.getElementById('mobile-menu-toggle').addEventListener('click', (e) => {
    const nav = document.getElementById('mobile-drawer-nav');
    const isOpen = nav.classList.toggle('open');
    e.currentTarget.setAttribute('aria-expanded', String(isOpen));
  });

  document.getElementById('clear-table-btn').addEventListener('click', () => {
    state.activeTable = '';
    state.orderSource = 'DIRECT';
    history.replaceState(null, '', `${location.pathname}#${state.view}`);
    updateHeaderState();
  });

  document.getElementById('live-alert-open').addEventListener('click', () => {
    document.getElementById('live-alert-banner').classList.add('hidden');
    setView('waiter');
  });
  document.getElementById('live-alert-close').addEventListener('click', () => {
    document.getElementById('live-alert-banner').classList.add('hidden');
  });

  store.subscribe((evt) => {
    if (evt.type === 'NEW_ORDER' && evt.order) {
      state.newOrderIds.add(evt.order.id);
      showLiveOrderAlert(evt.order);
    }
    render();
  });

  window.addEventListener('keydown', (e) => {
    if (e.key === 'Escape') {
      closeModal();
      closeCartDrawer();
    }
  });
}

parseInitialUrl();
initChrome();
render();
