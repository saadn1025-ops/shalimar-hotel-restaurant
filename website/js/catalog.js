export const LIVE_SITE_URL = 'https://saadn1025-ops.github.io/shalimar-hotel-restaurant/';

export const RESTAURANT_INFO = {
  nameEn: 'Shalimar Hotel & Family Restaurant',
  nameUr: 'شالیمار ہوٹل اینڈ فیملی ریسٹورنٹ',
  cityEn: 'Chakwal, Pakistan',
  cityUr: 'چکوال، پاکستان',
  ownerEn: 'Malik Nazir',
  ownerUr: 'ملک نذیر',
  phone: '+92 333 1234567',
  taglineEn: 'Delicious Food • Happy Family • Great Taste',
  taglineUr: 'لذیذ کھانے • خوشحال خاندان • بہترین ذائقہ',
  ribbonEn: 'Good Food is Good Mood',
  ribbonUr: 'اچھا کھانا، اچھا موڈ'
};

export const CATEGORIES = [
  { key: 'ALL', en: 'All Dishes', ur: 'تمام ڈشز' },
  { key: 'CHICKEN_KARAHI', en: 'Chicken Karahi', ur: 'چکن کڑاہی' },
  { key: 'CHICKEN_HANDI', en: 'Chicken Handi', ur: 'چکن ہانڈی' },
  { key: 'CHICKEN_DISHES', en: 'Chicken Dishes', ur: 'چکن ڈشز' },
  { key: 'BBQ', en: 'BBQ', ur: 'باربی کیو' },
  { key: 'DAAL', en: 'Daal', ur: 'دال' },
  { key: 'RICE_PULAO', en: 'Rice & Pulao', ur: 'چاول اور پلاؤ' },
  { key: 'NAAN_ROTI', en: 'Naan & Roti', ur: 'نان اور روٹی' }
];

export const BUILTIN_IMAGES = {
  chicken_karahi: 'assets/chicken-karahi.jpg',
  white_handi: 'assets/white-handi.jpg',
  chicken_qorma: 'assets/chicken-qorma.jpg',
  chicken_tikka: 'assets/chicken-tikka.jpg',
  chicken_boti: 'assets/chicken-boti.jpg',
  daal_mash: 'assets/daal-mash.jpg',
  daal_chana: 'assets/daal-chana.jpg',
  matka_biryani: 'assets/matka-biryani.jpg',
  roghni_naan: 'assets/roghni-naan.jpg'
};

export const IMAGE_OPTIONS = [
  { key: 'chicken_karahi', label: 'Chicken Karahi' },
  { key: 'white_handi', label: 'White Handi' },
  { key: 'chicken_qorma', label: 'Chicken Qorma' },
  { key: 'chicken_tikka', label: 'Chicken Tikka' },
  { key: 'chicken_boti', label: 'Chicken Boti' },
  { key: 'daal_mash', label: 'Daal Mash' },
  { key: 'daal_chana', label: 'Daal Chana' },
  { key: 'matka_biryani', label: 'Special Matka Biryani' },
  { key: 'roghni_naan', label: 'Roghni Naan' }
];

/**
 * Exact reference menu verified against the uploaded Shalimar Hotel menu banner.
 * Visible prices are preserved verbatim (priceConfirmed: true).
 * Dishes whose prices were not visible on the uploaded banner remain unconfirmed
 * (priceConfirmed: false) so Owner Malik Nazir can set exact rates without guessing.
 */
export const DEFAULT_MENU_ITEMS = [
  {
    id: 'chicken_karahi',
    nameEn: 'Chicken Karahi',
    nameUr: 'چکن کڑاہی',
    category: 'CHICKEN_KARAHI',
    descriptionEn: 'Sizzling iron-wok chicken simmered in ripe tomatoes, cracked black pepper, green chilies, and fresh ginger.',
    descriptionUr: 'تازہ ٹماٹر، کالی مرچ، سبز مرچ اور ادرک کے ساتھ لوہے کی کڑاہی میں تیار روایتی چکن کڑاہی۔',
    fullPrice: 1400,
    halfPrice: 800,
    priceConfirmed: true,
    featuredSpecial: true,
    available: true,
    imageKey: 'chicken_karahi',
    customImageData: null,
    sortOrder: 1
  },
  {
    id: 'white_handi',
    nameEn: 'White Handi',
    nameUr: 'وائٹ ہانڈی',
    category: 'CHICKEN_HANDI',
    descriptionEn: 'Velvety clay-pot boneless chicken cooked in rich cream, yogurt, white pepper, and toasted almonds.',
    descriptionUr: 'مٹی کی ہانڈی میں کریم، دہی، سفید مرچ اور بادام کے ساتھ تیار لذیذ بون لیس چکن۔',
    fullPrice: 1400,
    halfPrice: 800,
    priceConfirmed: true,
    featuredSpecial: true,
    available: true,
    imageKey: 'white_handi',
    customImageData: null,
    sortOrder: 2
  },
  {
    id: 'chicken_qorma',
    nameEn: 'Chicken Qorma',
    nameUr: 'چکن قورمہ',
    category: 'CHICKEN_DISHES',
    descriptionEn: 'Aromatic Shahi qorma with slow-caramelized onions, whole garam masala, cardamom, and saffron.',
    descriptionUr: 'بھنی ہوئی پیاز، الائچی اور شاہی مصالحوں کے ساتھ خوشبودار چکن قورمہ۔',
    fullPrice: 0,
    halfPrice: null,
    priceConfirmed: false,
    featuredSpecial: false,
    available: true,
    imageKey: 'chicken_qorma',
    customImageData: null,
    sortOrder: 3
  },
  {
    id: 'chicken_tikka',
    nameEn: 'Chicken Tikka',
    nameUr: 'چکن تکہ',
    category: 'BBQ',
    descriptionEn: 'Charcoal-grilled spiced chicken piece served sizzling with mint chutney, lemon, and onion rings.',
    descriptionUr: 'کوئلوں پر سکا ہوا مصالحہ دار چکن تکہ، پودینے کی چٹنی اور تازہ سلاد کے ساتھ۔',
    fullPrice: 1400,
    halfPrice: 800,
    priceConfirmed: true,
    featuredSpecial: true,
    available: true,
    imageKey: 'chicken_tikka',
    customImageData: null,
    sortOrder: 4
  },
  {
    id: 'chicken_boti',
    nameEn: 'Chicken Boti',
    nameUr: 'چکن بوٹی',
    category: 'BBQ',
    descriptionEn: 'Juicy boneless chicken cubes marinated in signature Shalimar spices and roasted over live embers.',
    descriptionUr: 'شالیمار کے خاص مصالحوں میں میرینیٹ اور کوئلوں پر تیار نرم چکن بوٹی۔',
    fullPrice: 1400,
    halfPrice: 800,
    priceConfirmed: true,
    featuredSpecial: true,
    available: true,
    imageKey: 'chicken_boti',
    customImageData: null,
    sortOrder: 5
  },
  {
    id: 'daal_mash',
    nameEn: 'Daal Mash',
    nameUr: 'دال ماش',
    category: 'DAAL',
    descriptionEn: 'Slow-cooked urad lentils finished with a sizzling desi ghee tarka of cumin, ginger, and red chilies.',
    descriptionUr: 'دیسی گھی، زیرہ، ادرک اور ثابت لال مرچ کے تڑکے والی خاص فرائی دال ماش۔',
    fullPrice: 0,
    halfPrice: null,
    priceConfirmed: false,
    featuredSpecial: false,
    available: true,
    imageKey: 'daal_mash',
    customImageData: null,
    sortOrder: 6
  },
  {
    id: 'daal_chana',
    nameEn: 'Daal Chana',
    nameUr: 'دال چنا',
    category: 'DAAL',
    descriptionEn: 'Golden split chickpea lentils tempered with aromatic garlic butter tarka and fresh coriander.',
    descriptionUr: 'لہسن اور مکھن کے خوشبودار تڑکے کے ساتھ روایتی دال چنا فرائی۔',
    fullPrice: 0,
    halfPrice: null,
    priceConfirmed: false,
    featuredSpecial: false,
    available: true,
    imageKey: 'daal_chana',
    customImageData: null,
    sortOrder: 7
  },
  {
    id: 'special_matka_biryani',
    nameEn: 'Special Matka Biryani',
    nameUr: 'سپیشل مٹکا بریانی',
    category: 'RICE_PULAO',
    descriptionEn: 'Fragrant saffron basmati rice layered with spiced chicken and sealed in an earthen terracotta matka.',
    descriptionUr: 'مٹی کے مٹکے میں دم کی گئی زعفرانی باسمتی چاول اور مصالحہ دار چکن بریانی۔',
    fullPrice: 2000,
    halfPrice: 1000,
    priceConfirmed: true,
    featuredSpecial: true,
    available: true,
    imageKey: 'matka_biryani',
    customImageData: null,
    sortOrder: 8
  },
  {
    id: 'roghni_naan',
    nameEn: 'Roghni Naan',
    nameUr: 'روغنی نان',
    category: 'NAAN_ROTI',
    descriptionEn: 'Fluffy clay-tandoor flatbread brushed with melted desi ghee and toasted white sesame seeds.',
    descriptionUr: 'تندور سے تازہ نکلا ہوا، دیسی گھی اور سفید تل لگا نرم روغنی نان۔',
    fullPrice: 150,
    halfPrice: null,
    priceConfirmed: true,
    featuredSpecial: true,
    available: true,
    imageKey: 'roghni_naan',
    customImageData: null,
    sortOrder: 9
  }
];

export const PRAISE_CHIPS = [
  { en: 'Delicious Taste', ur: 'لاجواب ذائقہ' },
  { en: 'Fresh & Hot', ur: 'تازہ اور گرم' },
  { en: 'Fast Service', ur: 'تیز سروس' },
  { en: 'Great Family Ambience', ur: 'بہترین فیملی ماحول' },
  { en: 'Generous Portion', ur: 'عمدہ مقدار' }
];

export function escapeHtml(value) {
  return String(value ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

export function resolveDishImage(item) {
  if (item.customImageData && /^data:image\/(png|jpe?g|webp);base64,/i.test(item.customImageData)) {
    return item.customImageData;
  }
  return BUILTIN_IMAGES[item.imageKey] || BUILTIN_IMAGES.chicken_karahi;
}

export function categoryLabel(key, lang) {
  const found = CATEGORIES.find(c => c.key === key);
  if (!found) return key;
  return lang === 'ur' ? found.ur : found.en;
}

export function formatPkr(amount, lang = 'en') {
  const num = Number(amount) || 0;
  const formatted = num.toLocaleString('en-PK');
  return lang === 'ur' ? `روپے ${formatted}` : `Rs. ${formatted}`;
}

export function statusLabel(status, lang = 'en') {
  const map = {
    PENDING: { en: 'Pending', ur: 'زیر التواء' },
    PREPARING: { en: 'Preparing', ur: 'تیار ہو رہا ہے' },
    READY: { en: 'Ready', ur: 'تیار ہے' },
    SERVED: { en: 'Served', ur: 'سرو ہو گیا' },
    CANCELLED: { en: 'Cancelled', ur: 'منسوخ' }
  };
  return (map[status] || map.PENDING)[lang] || status;
}

export function tr(lang, en, ur) {
  return lang === 'ur' ? ur : en;
}
