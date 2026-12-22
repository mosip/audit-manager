import { CommonModule } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, ElementRef, HostBinding, HostListener, OnDestroy, OnInit, ViewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { forkJoin, Subscription } from 'rxjs';
import { AppConfigService } from './app-config.service';
import { htmlLang, isRtl, labelOf, normalizeLang, UiLang } from './labels';
import { LoginRedirectService } from './login-redirect.service';

interface CountItem {
  name: string;
  count: number;
}

interface AuditEvent {
  logId: string;
  logDtimes: string | number[];
  actionDtimes?: string | number[];
  eventId: string;
  eventName: string;
  eventType: string;
  applicationId: string;
  applicationName: string;
  moduleId?: string;
  moduleName: string;
  sessionUserId: string;
  sessionUserName?: string;
  description: string;
  hostName: string;
  hostIp?: string;
  refId?: string;
  refIdType?: string;
  createdBy: string;
}

interface Wrapper<T> {
  response?: T;
  errors?: { message?: string }[];
}

interface ValidateUser {
  name?: string;
  userId?: string;
  token?: string;
}

interface ValidateBody {
  response?: ValidateUser | string;
  errors?: { errorCode?: string; message?: string }[];
}

interface ColDef {
  id: string;
  labelKey: string;
  on: boolean;
}

const PREFS_KEY = 'mosip.audit.ui';
const DEFAULT_COLS: ColDef[] = [
  { id: 'time', labelKey: 'time', on: true },
  { id: 'type', labelKey: 'type', on: true },
  { id: 'event', labelKey: 'event', on: true },
  { id: 'eventId', labelKey: 'eventId', on: false },
  { id: 'app', labelKey: 'app', on: true },
  { id: 'module', labelKey: 'module', on: true },
  { id: 'user', labelKey: 'user', on: true },
  { id: 'host', labelKey: 'host', on: false },
  { id: 'ref', labelKey: 'ref', on: false },
  { id: 'description', labelKey: 'description', on: true }
];

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './app.component.html',
  styleUrl: './app.component.css'
})
export class AppComponent implements OnInit, OnDestroy {
  readonly appVersion = '1.4.1';
  readonly pageSizes = [10, 25, 50, 100, 200];
  readonly langs: UiLang[] = ['eng', 'ara', 'fra'];
  readonly appColors = ['#0b6a82', '#ff4081', '#2e9e8f', '#fd518c', '#5c6bc0', '#ffa726', '#26c6da', '#8d6e63'];
  apiBase = '/v1/auditmanager';
  from = '';
  to = '';
  eventType = '';
  applicationId = '';
  q = '';
  userName = '';
  authenticated = false;
  authReady = false;
  refreshSec = 0;
  total = 0;
  tableTotal = 0;
  page = 0;
  size = 50;
  presetHours: number | null = 24;
  byEventType: CountItem[] = [];
  byApplication: CountItem[] = [];
  byHour: CountItem[] = [];
  byModule: CountItem[] = [];
  byEventName: CountItem[] = [];
  events: AuditEvent[] = [];
  selected: AuditEvent | null = null;
  selectedApp: CountItem | null = null;
  loading = false;
  error = '';
  lastRefresh = '';
  tip = '';
  tipX = 0;
  tipY = 0;
  copied = '';
  dark = false;
  compact = false;
  useUtc = false;
  lang: UiLang = 'eng';
  cols: ColDef[] = DEFAULT_COLS.map((c) => ({ ...c }));
  colMenu = false;
  exportMenu = false;
  exporting = false;
  logIdParam = '';
  @ViewChild('searchBox') searchBox?: ElementRef<HTMLInputElement>;
  private timer: ReturnType<typeof setInterval> | null = null;
  private queryTimer: ReturnType<typeof setTimeout> | null = null;
  private copyTimer: ReturnType<typeof setTimeout> | null = null;
  private sub?: Subscription;

  @HostBinding('class.theme-dark') get darkHost(): boolean {
    return this.dark;
  }

  @HostBinding('class.compact') get compactHost(): boolean {
    return this.compact;
  }

  @HostBinding('attr.dir') get dir(): string {
    return isRtl(this.lang) ? 'rtl' : 'ltr';
  }

  constructor(
    private http: HttpClient,
    private appConfig: AppConfigService,
    private loginRedirect: LoginRedirectService
  ) {}

  ngOnInit(): void {
    this.restorePrefs();
    const cfg = this.appConfig.getConfig();
    this.apiBase = this.appConfig.auditApiBase();
    if (!this.lang && cfg.primaryLangCode) {
      this.lang = normalizeLang(cfg.primaryLangCode);
    }
    if (cfg.localLogin) {
      this.loginLocal();
      return;
    }
    if (new URLSearchParams(window.location.search).get('error')) {
      this.error = 'Keycloak login was cancelled or failed.';
      this.authReady = true;
      return;
    }
    if (this.loginRedirect.isLoggingOut()) {
      this.authenticated = false;
      this.authReady = false;
      this.login();
      return;
    }
    const validate = this.appConfig.apiUrl(cfg.validateToken ?? 'auditmanager/authorize/admin/validateToken');
    this.http.get<ValidateBody>(validate).subscribe({
      next: (body) => {
        const user = body.response;
        if (user && typeof user !== 'string') {
          this.loginRedirect.clearLogoutFlag();
          this.userName = user.name || jwtName(user.token) || user.userId || '';
          this.authenticated = true;
          this.authReady = true;
          this.startDashboard();
          return;
        }
        if (typeof user === 'string' && user) {
          this.loginRedirect.clearLogoutFlag();
          this.authenticated = true;
          this.authReady = true;
          this.startDashboard();
          return;
        }
        if (!this.loginRedirect.openedLogin()) {
          this.authReady = true;
          this.error = 'Keycloak login is not configured. Set BASE_URL / baseUrl to the internal API host.';
        }
      },
      error: (err) => {
        const status = err?.status ?? 0;
        if (!status || status === 400) {
          this.authReady = true;
          this.error = !status
            ? 'Cannot reach the sign-in service.'
            : err.error?.errors?.[0]?.message || err.error?.message || err.message || 'Sign-in failed.';
          return;
        }
        if (!this.loginRedirect.openedLogin()) {
          this.authReady = true;
          this.error = 'Keycloak login is not configured. Set BASE_URL / baseUrl to the internal API host.';
        }
      }
    });
  }

  t(key: string): string {
    return labelOf(this.lang, key);
  }

  login(): void {
    if (this.appConfig.getConfig().localLogin) {
      this.loginLocal();
      return;
    }
    this.loginRedirect.clearLogoutFlag();
    const home = this.uiHome();
    if (!this.loginRedirect.redirect(home)) {
      this.authReady = true;
      this.error = 'Keycloak login is not configured. Set BASE_URL / baseUrl to the internal API host.';
    }
  }

  logout(): void {
    this.hideTip();
    if (this.appConfig.getConfig().localLogin) {
      document.cookie = 'Authorization=; path=/; max-age=0';
      this.authenticated = false;
      this.userName = '';
      this.authReady = true;
      this.error = '';
      return;
    }
    this.authenticated = false;
    this.userName = '';
    this.authReady = false;
    this.loginRedirect.logout(this.uiHome());
  }

  /** Canonical UI URL listed in `auth.allowed.urls` (no query/hash). */
  private uiHome(): string {
    const path = this.appConfig.getConfig().adminUrl || '/audit-manager-ui/';
    return `${window.location.origin}${path.startsWith('/') ? path : `/${path}`}`;
  }

  private loginLocal(): void {
    const cfg = this.appConfig.getConfig();
    const url = cfg.tokenUrl ?? '/v1/authmanager/authenticate/clientidsecretkey';
    this.error = '';
    this.authReady = false;
    this.http
      .post<{ response?: { token?: string }; errors?: { message?: string }[] }>(url, {
        id: 'io.mosip.kernel.authmanager',
        version: 'v1.0',
        requesttime: new Date().toISOString(),
        metadata: {},
        request: {
          clientId: cfg.clientId ?? 'mosip-audit-client',
          secretKey: cfg.secretKey ?? 'local-secret',
          appId: cfg.appId ?? 'audit'
        }
      })
      .subscribe({
        next: (body) => {
          const token = body.response?.token;
          if (!token) {
            this.authReady = true;
            this.error = body.errors?.[0]?.message || 'WireMock did not return a token.';
            return;
          }
          document.cookie = `Authorization=${token}; path=/`;
          this.userName = jwtName(token) || 'audit-local';
          this.authenticated = true;
          this.authReady = true;
          this.startDashboard();
        },
        error: () => {
          this.authReady = true;
          this.authenticated = false;
          this.error = 'Local token is unavailable. From kernel/local-dev-setup run run-local-stack up (WireMock :8082).';
        }
      });
  }

  get apiDocsUrl(): string {
    return `${this.apiBase}/swagger-ui/index.html`;
  }

  get pageCount(): number {
    return Math.max(1, Math.ceil(this.tableTotal / this.size) || 1);
  }

  get errorCount(): number {
    return this.byEventType
      .filter((item) => isErrorType(item.name))
      .reduce((sum, item) => sum + item.count, 0);
  }

  ngOnDestroy(): void {
    this.clearTimer();
    this.clearQueryTimer();
    if (this.copyTimer) {
      clearTimeout(this.copyTimer);
    }
    this.sub?.unsubscribe();
  }

  setRange(hours: number): void {
    const now = new Date(Date.now() + 60 * 1000);
    this.to = this.toLocalInput(now);
    this.from = this.toLocalInput(new Date(now.getTime() - hours * 60 * 60 * 1000));
    this.presetHours = hours;
    this.page = 0;
    this.refresh();
  }

  apply(): void {
    this.presetHours = null;
    this.page = 0;
    this.refresh();
  }

  onFilterChange(): void {
    if (this.applicationId) {
      this.selectedApp =
        this.byApplication.find((item) => item.name === this.applicationId) ??
        { name: this.applicationId, count: 0 };
    } else {
      this.selectedApp = null;
    }
    this.page = 0;
    this.refresh();
  }

  resetFilters(): void {
    this.eventType = '';
    this.applicationId = '';
    this.q = '';
    this.selectedApp = null;
    this.logIdParam = '';
    this.page = 0;
    this.refresh();
  }

  onQueryInput(): void {
    this.clearQueryTimer();
    this.queryTimer = setTimeout(() => this.applyQuery(), 400);
  }

  applyQuery(): void {
    this.clearQueryTimer();
    this.page = 0;
    this.refresh();
  }

  onSizeChange(): void {
    this.page = 0;
    this.refresh();
  }

  selectEvent(event: AuditEvent): void {
    this.hideTip();
    this.selected = event;
    this.logIdParam = event.logId;
    this.writeUrl();
  }

  closeDetail(): void {
    this.selected = null;
    this.logIdParam = '';
    this.writeUrl();
  }

  display(value: string | undefined | null): string {
    return value == null || String(value).trim() === '' ? '—' : String(value);
  }

  /**
   * MOSIP callers (regproc, batch, adapters) POST {@code sessionUserId=UnknownSessionId}
   * when there is no HTTP user. Prefer name, then a real id, then {@code cr_by}.
   */
  userLabel(event: AuditEvent): string {
    const name = event.sessionUserName?.trim();
    if (name) {
      return name;
    }
    const session = event.sessionUserId?.trim();
    if (session && !isUnknownSession(session)) {
      return session;
    }
    const created = event.createdBy?.trim();
    if (created && !isUnknownSession(created)) {
      return created;
    }
    return '—';
  }

  filterType(name: string): void {
    this.eventType = name === 'unknown' ? '' : name;
    this.page = 0;
    this.refresh();
    this.scrollToEvents();
  }

  filterApp(name: string): void {
    this.applicationId = name === 'unknown' ? '' : name;
    this.selectedApp = this.byApplication.find((item) => item.name === name) ?? { name, count: 0 };
    this.page = 0;
    this.refresh();
    this.scrollToEvents();
  }

  filterText(value: string): void {
    const next = value === 'unknown' ? '' : value;
    this.q = next;
    this.page = 0;
    this.refresh();
    this.scrollToEvents();
  }

  filterHour(item: CountItem): void {
    const start = parseHour(item.name);
    if (!start) {
      return;
    }
    this.from = this.toLocalInput(start);
    this.to = this.toLocalInput(new Date(start.getTime() + 60 * 60 * 1000));
    this.presetHours = null;
    this.page = 0;
    this.refresh();
    this.scrollToEvents();
  }

  clearChip(key: string): void {
    if (key === 'eventType') {
      this.eventType = '';
    } else if (key === 'applicationId') {
      this.applicationId = '';
      this.selectedApp = null;
    } else if (key === 'q') {
      this.q = '';
    }
    this.page = 0;
    this.refresh();
  }

  chips(): { key: string; label: string }[] {
    const out: { key: string; label: string }[] = [];
    if (this.eventType) {
      out.push({ key: 'eventType', label: `${this.t('type')}: ${this.eventType}` });
    }
    if (this.applicationId) {
      out.push({ key: 'applicationId', label: `${this.t('app')}: ${this.applicationId}` });
    }
    if (this.q.trim()) {
      out.push({ key: 'q', label: `${this.t('search')}: ${this.q.trim()}` });
    }
    return out;
  }

  isPreset(hours: number): boolean {
    return this.presetHours === hours;
  }

  onRefreshChange(): void {
    this.clearTimer();
    if (this.refreshSec > 0) {
      this.timer = setInterval(() => this.refresh(), this.refreshSec * 1000);
    }
  }

  prevPage(): void {
    if (this.page > 0) {
      this.page -= 1;
      this.refresh();
    }
  }

  nextPage(): void {
    if ((this.page + 1) * this.size < this.tableTotal) {
      this.page += 1;
      this.refresh();
    }
  }

  firstPage(): void {
    if (this.page !== 0) {
      this.page = 0;
      this.refresh();
    }
  }

  lastPage(): void {
    const last = this.pageCount - 1;
    if (this.page !== last) {
      this.page = last;
      this.refresh();
    }
  }

  colOn(id: string): boolean {
    return this.cols.find((c) => c.id === id)?.on ?? false;
  }

  toggleColMenu(ev: Event): void {
    ev.stopPropagation();
    this.exportMenu = false;
    this.colMenu = !this.colMenu;
  }

  toggleExportMenu(ev: Event): void {
    ev.stopPropagation();
    this.colMenu = false;
    this.exportMenu = !this.exportMenu;
  }

  toggleCol(id: string): void {
    const col = this.cols.find((c) => c.id === id);
    if (col) {
      col.on = !col.on;
      this.savePrefs();
    }
  }

  setLang(lang: UiLang): void {
    this.lang = lang;
    this.applyChrome();
    this.savePrefs();
  }

  toggleDark(): void {
    this.dark = !this.dark;
    this.applyChrome();
    this.savePrefs();
  }

  toggleCompact(): void {
    this.compact = !this.compact;
    this.savePrefs();
  }

  toggleUtc(): void {
    this.useUtc = !this.useUtc;
    this.savePrefs();
  }

  refresh(): void {
    this.hideTip();
    this.loading = true;
    this.error = '';
    const from = this.toIso(this.from, 'from');
    const to = this.toIso(this.to, 'to');
    const statsUrl = `${this.apiBase}/audits/stats?from=${encodeURIComponent(from)}&to=${encodeURIComponent(to)}`;
    let searchUrl = `${this.apiBase}/audits/search?from=${encodeURIComponent(from)}&to=${encodeURIComponent(to)}&page=${this.page}&size=${this.size}`;
    if (this.eventType.trim()) {
      searchUrl += `&eventType=${encodeURIComponent(this.eventType.trim())}`;
    }
    if (this.applicationId.trim()) {
      searchUrl += `&applicationId=${encodeURIComponent(this.applicationId.trim())}`;
    }
    if (this.q.trim()) {
      searchUrl += `&q=${encodeURIComponent(this.q.trim())}`;
    }
    this.sub?.unsubscribe();
    this.sub = forkJoin({
      stats: this.http.get<
        Wrapper<{
          total: number;
          byEventType: CountItem[];
          byApplication: CountItem[];
          byHour: CountItem[];
          byModule: CountItem[];
          byEventName: CountItem[];
        }>
      >(statsUrl),
      search: this.http.get<Wrapper<{ total: number; events: AuditEvent[] }>>(searchUrl)
    }).subscribe({
      next: ({ stats, search }) => {
        this.total = stats.response?.total ?? 0;
        this.byEventType = stats.response?.byEventType ?? [];
        this.byApplication = stats.response?.byApplication ?? [];
        this.byHour = stats.response?.byHour ?? [];
        this.byModule = stats.response?.byModule ?? [];
        this.byEventName = stats.response?.byEventName ?? [];
        this.events = search.response?.events ?? [];
        this.tableTotal = search.response?.total ?? this.events.length;
        if (this.applicationId) {
          this.selectedApp =
            this.byApplication.find((item) => item.name === this.applicationId) ??
            this.selectedApp ??
            { name: this.applicationId, count: this.tableTotal };
        }
        this.lastRefresh = new Date().toLocaleTimeString();
        this.loading = false;
        this.resolveSelected();
        this.writeUrl();
      },
      error: (err) => {
        this.error =
          err.error?.errors?.[0]?.message ||
          err.error?.message ||
          err.message ||
          'Failed to load audits. Start the service on :8081.';
        this.loading = false;
      }
    });
  }

  copyText(text: string, what: string): void {
    const mark = () => {
      this.copied = what;
      if (this.copyTimer) {
        clearTimeout(this.copyTimer);
      }
      this.copyTimer = setTimeout(() => (this.copied = ''), 1600);
    };
    if (navigator.clipboard?.writeText) {
      navigator.clipboard.writeText(text).then(mark).catch(() => this.copyFallback(text, mark));
    } else {
      this.copyFallback(text, mark);
    }
  }

  copyLogId(): void {
    if (this.selected?.logId) {
      this.copyText(this.selected.logId, 'id');
    }
  }

  copyJson(): void {
    if (this.selected) {
      this.copyText(JSON.stringify(this.selected, null, 2), 'json');
    }
  }

  exportCsv(): void {
    this.exportMenu = false;
    const cols = this.cols.filter((c) => c.on);
    const header = cols.map((c) => csvCell(this.t(c.labelKey))).join(',');
    const lines = this.events.map((e) => cols.map((c) => csvCell(this.cell(e, c.id))).join(','));
    this.download(`audits-page-${this.from}-${this.to}.csv`, [header, ...lines].join('\n'), 'text/csv');
  }

  exportJson(): void {
    this.exportMenu = false;
    this.download(`audits-page-${this.from}-${this.to}.json`, JSON.stringify(this.events, null, 2), 'application/json');
  }

  printPdf(): void {
    this.exportMenu = false;
    window.print();
  }

  exportAll(format: 'csv' | 'json' | 'txt'): void {
    this.exportMenu = false;
    this.exporting = true;
    this.error = '';
    const from = this.toIso(this.from, 'from');
    const to = this.toIso(this.to, 'to');
    let url = `${this.apiBase}/audits/export?from=${encodeURIComponent(from)}&to=${encodeURIComponent(to)}&format=${format}`;
    if (this.eventType.trim()) {
      url += `&eventType=${encodeURIComponent(this.eventType.trim())}`;
    }
    if (this.applicationId.trim()) {
      url += `&applicationId=${encodeURIComponent(this.applicationId.trim())}`;
    }
    if (this.q.trim()) {
      url += `&q=${encodeURIComponent(this.q.trim())}`;
    }
    this.http.get(url, { responseType: 'blob', observe: 'response' }).subscribe({
      next: (res) => {
        const blob = res.body;
        if (blob) {
          const name = filenameFrom(res.headers.get('Content-Disposition')) || `audits.${format}`;
          this.downloadBlob(name, blob);
        }
        this.exporting = false;
      },
      error: (err) => {
        this.exporting = false;
        this.error =
          err.error?.errors?.[0]?.message ||
          err.error?.message ||
          err.message ||
          'Export failed.';
      }
    });
  }

  typeKind(type: string | undefined): string {
    if (!type) {
      return 'neutral';
    }
    if (isErrorType(type)) {
      return 'bad';
    }
    const u = type.toUpperCase();
    if (u.includes('SUCCESS') || u === 'USER' || u === 'SYSTEM') {
      return 'ok';
    }
    return 'neutral';
  }

  maxCount(items: CountItem[]): number {
    return items.reduce((m, i) => Math.max(m, i.count), 1);
  }

  barWidth(count: number, items: CountItem[]): string {
    return `${Math.max(4, (count / this.maxCount(items)) * 100)}%`;
  }

  appColor(index: number): string {
    return this.appColors[index % this.appColors.length];
  }

  appShare(count: number): string {
    return this.shareOf(count, this.byApplication);
  }

  typeShare(count: number): string {
    return this.shareOf(count, this.byEventType);
  }

  shareOf(count: number, items: CountItem[]): string {
    const sum = items.reduce((s, i) => s + i.count, 0);
    return sum ? `${Math.round((count / sum) * 100)}%` : '0%';
  }

  appTypes(): CountItem[] {
    const map = new Map<string, number>();
    for (const event of this.events) {
      const key = event.eventType || 'unknown';
      map.set(key, (map.get(key) ?? 0) + 1);
    }
    return [...map.entries()].map(([name, count]) => ({ name, count }));
  }

  appColumns(): {
    item: CountItem;
    x: number;
    y: number;
    w: number;
    h: number;
    color: string;
    labelX: number;
    label: string;
    showLabel: boolean;
    hitH: number;
  }[] {
    const items = this.byApplication;
    const w = 800;
    const showLabel = items.length <= 8;
    const h = showLabel ? 268 : 220;
    const padL = 28;
    const padB = showLabel ? 88 : 28;
    const padT = 28;
    const n = Math.max(items.length, 1);
    const gap = n > 10 ? 6 : n > 6 ? 10 : 16;
    const barW = Math.min(56, Math.max(14, (w - padL - 16 - gap * (n - 1)) / n));
    const max = this.maxCount(items);
    const plotH = h - padT - padB;
    return items.map((item, i) => {
      const bh = Math.max(4, (item.count / max) * plotH);
      const x = padL + i * (barW + gap);
      return {
        item,
        x,
        y: padT + plotH - bh,
        w: barW,
        h: bh,
        color: this.appColor(i),
        labelX: x + barW / 2,
        label: this.shortLabel(item.name, n),
        showLabel,
        hitH: plotH + padB
      };
    });
  }

  shortLabel(name: string, barCount: number): string {
    const max = barCount > 8 ? 6 : barCount > 5 ? 8 : 12;
    return name.length > max ? `${name.slice(0, max)}…` : name;
  }

  showTip(ev: { clientX: number; clientY: number }, text: string): void {
    this.tip = text;
    this.placeTip(ev);
  }

  moveTip(ev: MouseEvent): void {
    if (this.tip) {
      this.placeTip(ev);
    }
  }

  hideTip(): void {
    this.tip = '';
  }

  tipText(item: CountItem): string {
    return `${item.name} · ${item.count}`;
  }

  typeDonut(): { d: string; color: string; item: CountItem }[] {
    return this.donutSlices(this.byEventType);
  }

  donutSlices(items: CountItem[]): { d: string; color: string; item: CountItem }[] {
    const cx = 110;
    const cy = 110;
    const r = 78;
    const r0 = 44;
    const sum = items.reduce((s, i) => s + i.count, 0) || 1;
    if (items.length === 1) {
      return [
        {
          item: items[0],
          color: this.appColor(0),
          d: `M ${cx} ${cy - r} A ${r} ${r} 0 1 1 ${cx} ${cy + r} A ${r} ${r} 0 1 1 ${cx} ${cy - r} M ${cx} ${cy - r0} A ${r0} ${r0} 0 1 0 ${cx} ${cy + r0} A ${r0} ${r0} 0 1 0 ${cx} ${cy - r0}`
        }
      ];
    }
    let angle = -Math.PI / 2;
    const polar = (rad: number, a: number) => ({ x: cx + rad * Math.cos(a), y: cy + rad * Math.sin(a) });
    return items.map((item, i) => {
      const sweep = (item.count / sum) * Math.PI * 2;
      const a1 = angle;
      const a2 = angle + sweep;
      angle = a2;
      const p1 = polar(r, a1);
      const p2 = polar(r, a2);
      const p3 = polar(r0, a2);
      const p4 = polar(r0, a1);
      const large = sweep > Math.PI ? 1 : 0;
      return {
        item,
        color: this.appColor(i),
        d: `M ${p1.x} ${p1.y} A ${r} ${r} 0 ${large} 1 ${p2.x} ${p2.y} L ${p3.x} ${p3.y} A ${r0} ${r0} 0 ${large} 0 ${p4.x} ${p4.y} Z`
      };
    });
  }

  chartPath(): string {
    const items = this.byHour;
    if (!items.length) {
      return '';
    }
    const w = 800;
    const h = 160;
    const pad = 12;
    const max = this.maxCount(items);
    const step = (w - pad * 2) / Math.max(items.length - 1, 1);
    let d = `M ${pad} ${h - pad}`;
    items.forEach((item, i) => {
      const x = pad + i * step;
      const y = h - pad - (item.count / max) * (h - pad * 2);
      d += ` L ${x} ${y}`;
    });
    const lastX = pad + (items.length - 1) * step;
    d += ` L ${lastX} ${h - pad} Z`;
    return d;
  }

  chartLine(): string {
    const items = this.byHour;
    if (!items.length) {
      return '';
    }
    const w = 800;
    const h = 160;
    const pad = 12;
    const max = this.maxCount(items);
    const step = (w - pad * 2) / Math.max(items.length - 1, 1);
    return items
      .map((item, i) => {
        const x = pad + i * step;
        const y = h - pad - (item.count / max) * (h - pad * 2);
        return `${i === 0 ? 'M' : 'L'} ${x} ${y}`;
      })
      .join(' ');
  }

  hourPoints(): { item: CountItem; x: number; y: number }[] {
    const items = this.byHour;
    const w = 800;
    const h = 160;
    const pad = 12;
    const max = this.maxCount(items);
    const step = (w - pad * 2) / Math.max(items.length - 1, 1);
    return items.map((item, i) => ({
      item,
      x: pad + i * step,
      y: h - pad - (item.count / max) * (h - pad * 2)
    }));
  }

  formatTime(value: string | number[] | undefined): string {
    const d = parseTs(value);
    if (!d) {
      return '';
    }
    if (this.useUtc) {
      return `${d.toISOString().replace('T', ' ').slice(0, 19)} UTC`;
    }
    const pad = (n: number) => n.toString().padStart(2, '0');
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`;
  }

  relativeTime(value: string | number[] | undefined): string {
    const d = parseTs(value);
    if (!d) {
      return '';
    }
    const sec = Math.round((Date.now() - d.getTime()) / 1000);
    const abs = Math.abs(sec);
    const ago = sec >= 0;
    let text: string;
    if (abs < 60) {
      text = `${abs}s`;
    } else if (abs < 3600) {
      text = `${Math.round(abs / 60)}m`;
    } else if (abs < 86400) {
      text = `${Math.round(abs / 3600)}h`;
    } else {
      text = `${Math.round(abs / 86400)}d`;
    }
    return ago ? `${text} ago` : `in ${text}`;
  }

  hourLabel(name: string): string {
    return name.length > 13 ? name.slice(11, 16) : name;
  }

  @HostListener('document:keydown', ['$event'])
  onKey(ev: KeyboardEvent): void {
    if (!this.authenticated || ev.metaKey || ev.ctrlKey || ev.altKey || ev.isComposing) {
      return;
    }
    const el = ev.target as HTMLElement | null;
    const typing = el && (el.tagName === 'INPUT' || el.tagName === 'SELECT' || el.tagName === 'TEXTAREA' || el.isContentEditable);
    if (ev.key === 'Escape') {
      if (this.colMenu) {
        this.colMenu = false;
        return;
      }
      if (this.selected) {
        this.closeDetail();
      }
      return;
    }
    if (typing) {
      return;
    }
    if (ev.key === '/') {
      ev.preventDefault();
      this.searchBox?.nativeElement.focus();
      this.searchBox?.nativeElement.select();
      return;
    }
    if (ev.key === 'j' || ev.key === 'ArrowDown') {
      ev.preventDefault();
      this.moveRow(1);
    } else if (ev.key === 'k' || ev.key === 'ArrowUp') {
      ev.preventDefault();
      this.moveRow(-1);
    } else if (ev.key === 'Enter') {
      ev.preventDefault();
      if (this.selected) {
        return;
      }
      if (this.events.length) {
        this.selectEvent(this.events[0]);
      }
    }
  }

  @HostListener('window:popstate')
  onPop(): void {
    if (this.authenticated && this.readUrl()) {
      this.refresh();
    }
  }

  @HostListener('document:click')
  onDocClick(): void {
    this.colMenu = false;
    this.exportMenu = false;
  }

  private moveRow(delta: number): void {
    if (!this.events.length) {
      return;
    }
    const i = this.selected ? this.events.findIndex((e) => e.logId === this.selected?.logId) : -1;
    const next = i < 0 ? (delta > 0 ? 0 : this.events.length - 1) : Math.min(this.events.length - 1, Math.max(0, i + delta));
    this.selectEvent(this.events[next]);
    document.getElementById(`row-${this.events[next].logId}`)?.scrollIntoView({ block: 'nearest' });
  }

  private startDashboard(): void {
    if (!this.readUrl()) {
      this.setRange(24);
    } else {
      this.refresh();
    }
  }

  private readUrl(): boolean {
    const p = new URLSearchParams(window.location.search);
    if (p.get('error')) {
      return false;
    }
    this.logIdParam = p.get('logId') || '';
    const from = p.get('from');
    const to = p.get('to');
    if (!from || !to) {
      return false;
    }
    this.from = from;
    this.to = to;
    this.eventType = p.get('eventType') || '';
    this.applicationId = p.get('applicationId') || '';
    this.q = p.get('q') || '';
    this.page = Math.max(0, parseInt(p.get('page') || '0', 10) || 0);
    const size = parseInt(p.get('size') || '', 10);
    if (this.pageSizes.includes(size)) {
      this.size = size;
    }
    this.presetHours = null;
    return true;
  }

  private writeUrl(): void {
    if (!this.authenticated) {
      return;
    }
    const p = new URLSearchParams();
    if (this.from) {
      p.set('from', this.from);
    }
    if (this.to) {
      p.set('to', this.to);
    }
    if (this.eventType.trim()) {
      p.set('eventType', this.eventType.trim());
    }
    if (this.applicationId.trim()) {
      p.set('applicationId', this.applicationId.trim());
    }
    if (this.q.trim()) {
      p.set('q', this.q.trim());
    }
    if (this.page) {
      p.set('page', String(this.page));
    }
    if (this.size !== 50) {
      p.set('size', String(this.size));
    }
    if (this.selected?.logId || this.logIdParam) {
      p.set('logId', this.selected?.logId || this.logIdParam);
    }
    const q = p.toString();
    const url = `${window.location.pathname}${q ? `?${q}` : ''}`;
    history.replaceState(null, '', url);
  }

  private resolveSelected(): void {
    const want = this.logIdParam || this.selected?.logId || '';
    if (!want) {
      this.selected = null;
      return;
    }
    const found = this.events.find((e) => e.logId === want);
    if (found) {
      this.selected = found;
      return;
    }
    if (this.logIdParam) {
      this.fetchLog(this.logIdParam);
    }
  }

  private fetchLog(id: string): void {
    this.http.get<Wrapper<AuditEvent>>(`${this.apiBase}/audits/${encodeURIComponent(id)}`).subscribe({
      next: (body) => {
        if (body.response) {
          this.selected = body.response;
          this.writeUrl();
        }
      },
      error: () => {
        this.logIdParam = '';
      }
    });
  }

  private restorePrefs(): void {
    try {
      const raw = localStorage.getItem(PREFS_KEY);
      const cfgLang = normalizeLang(this.appConfig.getConfig().primaryLangCode);
      this.lang = cfgLang;
      if (!raw) {
        this.applyChrome();
        return;
      }
      const p = JSON.parse(raw) as {
        dark?: boolean;
        compact?: boolean;
        utc?: boolean;
        lang?: string;
        cols?: Record<string, boolean>;
      };
      this.dark = !!p.dark;
      this.compact = !!p.compact;
      this.useUtc = !!p.utc;
      if (p.lang) {
        this.lang = normalizeLang(p.lang);
      }
      if (p.cols) {
        this.cols = DEFAULT_COLS.map((c) => ({ ...c, on: p.cols?.[c.id] ?? c.on }));
      }
      this.applyChrome();
    } catch {
      this.applyChrome();
    }
  }

  private applyChrome(): void {
    document.body.classList.toggle('theme-dark', this.dark);
    document.body.classList.toggle('rtl', isRtl(this.lang));
    const dir = isRtl(this.lang) ? 'rtl' : 'ltr';
    document.documentElement.setAttribute('dir', dir);
    document.documentElement.setAttribute('lang', htmlLang(this.lang));
    document.body.setAttribute('dir', dir);
  }

  private copyFallback(text: string, done: () => void): void {
    const ta = document.createElement('textarea');
    ta.value = text;
    document.body.appendChild(ta);
    ta.select();
    document.execCommand('copy');
    ta.remove();
    done();
  }

  private savePrefs(): void {
    const cols: Record<string, boolean> = {};
    for (const c of this.cols) {
      cols[c.id] = c.on;
    }
    localStorage.setItem(PREFS_KEY, JSON.stringify({ dark: this.dark, compact: this.compact, utc: this.useUtc, lang: this.lang, cols }));
  }

  private cell(event: AuditEvent, id: string): string {
    switch (id) {
      case 'time':
        return this.formatTime(event.logDtimes);
      case 'type':
        return event.eventType || '';
      case 'event':
        return event.eventName || '';
      case 'eventId':
        return event.eventId || '';
      case 'app':
        return event.applicationName || event.applicationId || '';
      case 'module':
        return event.moduleName || '';
      case 'user':
        return this.userLabel(event);
      case 'host':
        return event.hostName || '';
      case 'ref':
        return event.refId || '';
      case 'description':
        return event.description || '';
      default:
        return '';
    }
  }

  private download(name: string, body: string, type: string): void {
    this.downloadBlob(name, new Blob([body], { type }));
  }

  private downloadBlob(name: string, blob: Blob): void {
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = name;
    a.rel = 'noopener';
    a.style.display = 'none';
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(a.href), 1000);
  }

  private scrollToEvents(): void {
    const reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    setTimeout(
      () => document.getElementById('events')?.scrollIntoView({ behavior: reduce ? 'auto' : 'smooth', block: 'start' }),
      50
    );
  }

  private placeTip(ev: { clientX: number; clientY: number }): void {
    const pad = 14;
    const coarse = window.matchMedia('(pointer: coarse)').matches;
    this.tipX = Math.min(Math.max(8, ev.clientX + pad), window.innerWidth - 220);
    this.tipY = coarse
      ? Math.max(8, ev.clientY - 48)
      : Math.min(ev.clientY + pad, window.innerHeight - 56);
  }

  private toLocalInput(d: Date): string {
    const pad = (n: number) => n.toString().padStart(2, '0');
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`;
  }

  private toIso(local: string, bound: 'from' | 'to'): string {
    if (local.length === 16) {
      return bound === 'to' ? `${local}:59` : `${local}:00`;
    }
    return local;
  }

  private clearTimer(): void {
    if (this.timer) {
      clearInterval(this.timer);
      this.timer = null;
    }
  }

  private clearQueryTimer(): void {
    if (this.queryTimer) {
      clearTimeout(this.queryTimer);
      this.queryTimer = null;
    }
  }
}

function isUnknownSession(value: string): boolean {
  const v = value.trim().toLowerCase();
  return v === 'unknownsessionid' || v === 'unknown';
}

function isErrorType(type: string): boolean {
  const u = type.toUpperCase();
  return u.includes('EXCEPTION') || u.includes('ERROR') || u.includes('FAIL');
}

function parseHour(name: string): Date | null {
  const d = new Date(name.length === 16 ? `${name}:00` : name);
  return Number.isNaN(d.getTime()) ? null : d;
}

function parseTs(value: string | number[] | undefined): Date | null {
  if (!value) {
    return null;
  }
  if (Array.isArray(value)) {
    const [y, m, d, h = 0, min = 0, s = 0] = value;
    return new Date(y, m - 1, d, h, min, s);
  }
  const d = new Date(value);
  return Number.isNaN(d.getTime()) ? null : d;
}

function filenameFrom(header: string | null): string {
  if (!header) {
    return '';
  }
  const star = /filename\*=UTF-8''([^;]+)/i.exec(header);
  if (star) {
    return decodeURIComponent(star[1]);
  }
  const plain = /filename="?([^";]+)"?/i.exec(header);
  return plain ? plain[1] : '';
}

function csvCell(value: string): string {
  if (/[",\n\r]/.test(value)) {
    return `"${value.replace(/"/g, '""')}"`;
  }
  return value;
}

function jwtName(token: string | undefined): string {
  if (!token) {
    return '';
  }
  try {
    const part = token.split('.')[1];
    if (!part) {
      return '';
    }
    const json = atob(part.replace(/-/g, '+').replace(/_/g, '/'));
    const claims = JSON.parse(json) as { name?: string };
    return claims.name ?? '';
  } catch {
    return '';
  }
}
