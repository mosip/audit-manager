export type UiLang = 'eng' | 'ara' | 'fra';

const ENG: Record<string, string> = {
  dashboard: 'Dashboard',
  apiDocs: 'API docs',
  logout: 'Logout',
  login: 'Login',
  signingIn: 'Signing in…',
  auditManager: 'Audit Manager',
  explorer: 'Audit explorer',
  updated: 'Updated',
  last1h: 'Last 1h',
  last6h: 'Last 6h',
  last24h: 'Last 24h',
  last7d: 'Last 7d',
  from: 'From',
  to: 'To',
  eventType: 'Event type',
  application: 'Application',
  refresh: 'Refresh',
  off: 'Off',
  apply: 'Apply',
  reset: 'Reset',
  eventsInWindow: 'Events in window',
  eventTypes: 'Event types',
  applications: 'Applications',
  modules: 'Modules',
  tableRows: 'Table rows',
  errors: 'Errors',
  volumeByHour: 'Volume by hour',
  hourHint: 'Hover a point for count. Click an hour to zoom the window.',
  eventsByApp: 'Events by application',
  hoverHint: 'Hover for the full name. Click a bar to open that application.',
  shareByType: 'Share by event type',
  clickSlice: 'Click a slice to filter the table.',
  applicationHeading: 'Application',
  events: 'Events',
  share: 'Share',
  inTable: 'In table',
  typesInApp: 'Event types in this app',
  byModule: 'By module',
  byEventName: 'By event name',
  clickFilter: 'Click to filter the table.',
  latestEvents: 'Latest events',
  search: 'Search',
  searchPh: 'event, app, user, host, log id…',
  rows: 'Rows',
  page: 'Page',
  of: 'of',
  prev: 'Prev',
  next: 'Next',
  first: 'First',
  last: 'Last',
  time: 'Time',
  type: 'Type',
  event: 'Event',
  eventId: 'Event id',
  app: 'App',
  module: 'Module',
  user: 'User',
  host: 'Host',
  ref: 'Ref',
  description: 'Description',
  noVolume: 'No volume in this range.',
  noApps: 'No applications in this range.',
  noTypes: 'No event types in this range.',
  noModules: 'No modules in this range.',
  noNames: 'No event names in this range.',
  noMatch: 'No matching events.',
  noEvents: 'No events. POST /v1/auditmanager/audits then Apply.',
  eventDetail: 'Event detail',
  close: 'Close',
  copyId: 'Copy log_id',
  copyJson: 'Copy JSON',
  copied: 'Copied',
  columns: 'Columns',
  density: 'Density',
  compact: 'Compact',
  comfortable: 'Comfortable',
  theme: 'Theme',
  dark: 'Dark',
  light: 'Light',
  timezone: 'Time',
  utc: 'UTC',
  local: 'Local',
  language: 'Language',
  export: 'Export',
  exportCsv: 'CSV',
  exportJson: 'JSON',
  exportHint: 'This page only (max 200 rows)',
  exportAllHint: 'All matching events in this window (max 50,000). CSV opens in Excel.',
  exportAllCsv: 'All matching · CSV (Excel)',
  exportAllJson: 'All matching · JSON',
  exportAllTxt: 'All matching · Text',
  exportPageCsv: 'This page · CSV',
  exportPageJson: 'This page · JSON',
  exportPdf: 'Print / PDF (this page)',
  exporting: 'Downloading…',
  skipToTable: 'Skip to events',
  loading: 'Loading…',
  clear: 'Clear',
  allTypes: 'All types',
  allApps: 'All applications',
  keyboardHint: 'j/k rows · Enter open · Esc close · / search',
  keyboardHelp:
    'Keyboard shortcuts — click the page first, not an input.\n\n' +
    'j or ↓     Next row in the table and open its detail\n' +
    'k or ↑     Previous row and open its detail\n' +
    'Enter      Open the selected row (or the first row)\n' +
    'Esc        Close the event drawer, or Columns / Export\n' +
    '/          Jump to Search to type a user, app, host, or log id\n\n' +
    'Keys are ignored while you type in a field. On a phone, tap a row instead.',
  any: 'Any'
};

const ARA: Record<string, string> = {
  ...ENG,
  dashboard: 'لوحة التحكم',
  apiDocs: 'وثائق الواجهة',
  logout: 'تسجيل الخروج',
  login: 'تسجيل الدخول',
  signingIn: 'جاري تسجيل الدخول…',
  auditManager: 'مدير التدقيق',
  explorer: 'مستكشف التدقيق',
  updated: 'آخر تحديث',
  last1h: 'آخر ساعة',
  last6h: 'آخر 6 ساعات',
  last24h: 'آخر 24 ساعة',
  last7d: 'آخر 7 أيام',
  from: 'من',
  to: 'إلى',
  eventType: 'نوع الحدث',
  application: 'التطبيق',
  refresh: 'تحديث',
  off: 'إيقاف',
  apply: 'تطبيق',
  reset: 'إعادة تعيين',
  eventsInWindow: 'أحداث في النافذة',
  eventTypes: 'أنواع الأحداث',
  applications: 'التطبيقات',
  modules: 'الوحدات',
  tableRows: 'صفوف الجدول',
  errors: 'أخطاء',
  volumeByHour: 'الحجم حسب الساعة',
  hourHint: 'مرّر لعرض العدد. انقر على ساعة لتكبير النافذة.',
  eventsByApp: 'أحداث حسب التطبيق',
  hoverHint: 'مرّر للاسم الكامل. انقر لفتح أحداث التطبيق.',
  shareByType: 'الحصة حسب نوع الحدث',
  clickSlice: 'انقر على شريحة لتصفية الجدول.',
  applicationHeading: 'التطبيق',
  events: 'أحداث',
  share: 'الحصة',
  inTable: 'في الجدول',
  typesInApp: 'أنواع الأحداث في هذا التطبيق',
  byModule: 'حسب الوحدة',
  byEventName: 'حسب اسم الحدث',
  clickFilter: 'انقر للتصفية.',
  latestEvents: 'أحدث الأحداث',
  search: 'بحث',
  searchPh: 'حدث، تطبيق، مستخدم، مضيف، معرّف…',
  rows: 'صفوف',
  page: 'صفحة',
  of: 'من',
  prev: 'السابق',
  next: 'التالي',
  first: 'الأولى',
  last: 'الأخيرة',
  time: 'الوقت',
  type: 'النوع',
  event: 'الحدث',
  eventId: 'معرّف الحدث',
  app: 'التطبيق',
  module: 'الوحدة',
  user: 'المستخدم',
  host: 'المضيف',
  ref: 'المرجع',
  description: 'الوصف',
  noVolume: 'لا يوجد حجم في هذا النطاق.',
  noApps: 'لا توجد تطبيقات في هذا النطاق.',
  noTypes: 'لا توجد أنواع أحداث في هذا النطاق.',
  noModules: 'لا توجد وحدات في هذا النطاق.',
  noNames: 'لا توجد أسماء أحداث في هذا النطاق.',
  noMatch: 'لا توجد أحداث مطابقة.',
  noEvents: 'لا توجد أحداث. أرسل POST ثم تطبيق.',
  eventDetail: 'تفاصيل الحدث',
  close: 'إغلاق',
  copyId: 'نسخ log_id',
  copyJson: 'نسخ JSON',
  copied: 'تم النسخ',
  columns: 'الأعمدة',
  density: 'الكثافة',
  compact: 'مضغوط',
  comfortable: 'مريح',
  theme: 'المظهر',
  dark: 'داكن',
  light: 'فاتح',
  timezone: 'الوقت',
  utc: 'UTC',
  local: 'محلي',
  language: 'اللغة',
  export: 'تصدير',
  exportCsv: 'CSV',
  exportJson: 'JSON',
  exportHint: 'هذه الصفحة فقط (حد أقصى 200 صف)',
  exportAllHint: 'كل الأحداث المطابقة في النافذة (حد أقصى 50,000). CSV يفتح في Excel.',
  exportAllCsv: 'الكل · CSV (Excel)',
  exportAllJson: 'الكل · JSON',
  exportAllTxt: 'الكل · نص',
  exportPageCsv: 'هذه الصفحة · CSV',
  exportPageJson: 'هذه الصفحة · JSON',
  exportPdf: 'طباعة / PDF (هذه الصفحة)',
  exporting: 'جارٍ التنزيل…',
  skipToTable: 'تخطي إلى الأحداث',
  loading: 'جارٍ التحميل…',
  clear: 'مسح',
  allTypes: 'كل الأنواع',
  allApps: 'كل التطبيقات',
  keyboardHint: 'j/k صفوف · Enter فتح · Esc إغلاق · / بحث',
  keyboardHelp:
    'اختصارات لوحة المفاتيح — انقر الصفحة أولاً وليس حقلاً.\n\n' +
    'j أو ↓     الصف التالي وفتح التفاصيل\n' +
    'k أو ↑     الصف السابق وفتح التفاصيل\n' +
    'Enter      فتح الصف المحدد (أو الأول)\n' +
    'Esc        إغلاق الدرج أو القوائم\n' +
    '/          الانتقال إلى البحث\n\n' +
    'لا تعمل أثناء الكتابة في حقل. على الهاتف اضغط على صف.',
  any: 'الكل'
};

const FRA: Record<string, string> = {
  ...ENG,
  dashboard: 'Tableau de bord',
  apiDocs: 'Docs API',
  logout: 'Déconnexion',
  login: 'Connexion',
  signingIn: 'Connexion…',
  auditManager: 'Gestionnaire d’audit',
  explorer: 'Explorateur d’audit',
  updated: 'Mis à jour',
  last1h: '1 h',
  last6h: '6 h',
  last24h: '24 h',
  last7d: '7 j',
  from: 'Du',
  to: 'Au',
  eventType: 'Type d’événement',
  application: 'Application',
  refresh: 'Actualiser',
  off: 'Off',
  apply: 'Appliquer',
  reset: 'Réinitialiser',
  eventsInWindow: 'Événements',
  eventTypes: 'Types',
  applications: 'Applications',
  modules: 'Modules',
  tableRows: 'Lignes',
  errors: 'Erreurs',
  volumeByHour: 'Volume par heure',
  hourHint: 'Survolez un point. Cliquez une heure pour zoomer.',
  eventsByApp: 'Événements par application',
  hoverHint: 'Survolez le nom complet. Cliquez une barre pour ouvrir l’application.',
  shareByType: 'Répartition par type',
  clickSlice: 'Cliquez une part pour filtrer.',
  applicationHeading: 'Application',
  events: 'Événements',
  share: 'Part',
  inTable: 'Dans le tableau',
  typesInApp: 'Types dans cette application',
  byModule: 'Par module',
  byEventName: 'Par nom d’événement',
  clickFilter: 'Cliquez pour filtrer.',
  latestEvents: 'Derniers événements',
  search: 'Recherche',
  searchPh: 'événement, appli, utilisateur, hôte, log id…',
  rows: 'Lignes',
  page: 'Page',
  of: 'sur',
  prev: 'Préc.',
  next: 'Suiv.',
  first: 'Première',
  last: 'Dernière',
  time: 'Heure',
  type: 'Type',
  event: 'Événement',
  eventId: 'Id événement',
  app: 'App',
  module: 'Module',
  user: 'Utilisateur',
  host: 'Hôte',
  ref: 'Réf.',
  description: 'Description',
  noVolume: 'Aucun volume dans cette plage.',
  noApps: 'Aucune application dans cette plage.',
  noTypes: 'Aucun type dans cette plage.',
  noModules: 'Aucun module dans cette plage.',
  noNames: 'Aucun nom d’événement dans cette plage.',
  noMatch: 'Aucun événement correspondant.',
  noEvents: 'Aucun événement. POST /v1/auditmanager/audits puis Appliquer.',
  eventDetail: 'Détail de l’événement',
  close: 'Fermer',
  copyId: 'Copier log_id',
  copyJson: 'Copier JSON',
  copied: 'Copié',
  columns: 'Colonnes',
  density: 'Densité',
  compact: 'Compact',
  comfortable: 'Confortable',
  theme: 'Thème',
  dark: 'Sombre',
  light: 'Clair',
  timezone: 'Heure',
  utc: 'UTC',
  local: 'Locale',
  language: 'Langue',
  export: 'Exporter',
  exportCsv: 'CSV',
  exportJson: 'JSON',
  exportHint: 'Cette page seulement (max. 200 lignes)',
  exportAllHint: 'Tous les événements de la fenêtre (max. 50 000). CSV s’ouvre dans Excel.',
  exportAllCsv: 'Tous · CSV (Excel)',
  exportAllJson: 'Tous · JSON',
  exportAllTxt: 'Tous · Texte',
  exportPageCsv: 'Cette page · CSV',
  exportPageJson: 'Cette page · JSON',
  exportPdf: 'Imprimer / PDF (cette page)',
  exporting: 'Téléchargement…',
  skipToTable: 'Aller aux événements',
  loading: 'Chargement…',
  clear: 'Effacer',
  allTypes: 'Tous les types',
  allApps: 'Toutes les applications',
  keyboardHint: 'j/k lignes · Entrée ouvrir · Échap fermer · / recherche',
  keyboardHelp:
    'Raccourcis clavier — cliquez d’abord la page, pas un champ.\n\n' +
    'j ou ↓     Ligne suivante et ouvrir le détail\n' +
    'k ou ↑     Ligne précédente et ouvrir le détail\n' +
    'Entrée     Ouvrir la ligne sélectionnée (ou la première)\n' +
    'Échap      Fermer le panneau, ou Colonnes / Exporter\n' +
    '/          Aller à la recherche\n\n' +
    'Ignorés pendant la saisie. Sur téléphone, touchez une ligne.',
  any: 'Tous'
};

const PACKS: Record<UiLang, Record<string, string>> = { eng: ENG, ara: ARA, fra: FRA };

/** MOSIP 3-letter codes and ISO prefixes that must set {@code dir=rtl}. */
const RTL_CODES = new Set(['ara', 'ar', 'heb', 'he', 'urd', 'ur', 'fas', 'fa', 'per', 'pus', 'ps']);

export function normalizeLang(code: string | undefined): UiLang {
  const v = (code || 'eng').toLowerCase();
  if (v.startsWith('ar')) {
    return 'ara';
  }
  if (v.startsWith('fr')) {
    return 'fra';
  }
  if (v === 'ara' || v === 'fra' || v === 'eng') {
    return v;
  }
  return 'eng';
}

/**
 * True for Arabic and other RTL scripts (Hebrew, Urdu, Farsi, Pashto).
 * Add a code here when a new RTL language pack is introduced.
 */
export function isRtl(code: string | undefined): boolean {
  const v = (code || '').toLowerCase();
  if (!v) {
    return false;
  }
  if (RTL_CODES.has(v)) {
    return true;
  }
  return v.startsWith('ar') || v.startsWith('he') || v.startsWith('fa') || v.startsWith('ur') || v.startsWith('ps');
}

export function htmlLang(lang: UiLang): string {
  if (lang === 'ara') {
    return 'ar';
  }
  if (lang === 'fra') {
    return 'fr';
  }
  return 'en';
}

export function labelOf(lang: UiLang, key: string): string {
  return PACKS[lang][key] ?? ENG[key] ?? key;
}
