import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';

export interface AppConfig {
  primaryLangCode?: string;
  localLogin?: boolean;
  tokenUrl?: string;
  clientId?: string;
  secretKey?: string;
  appId?: string;
  baseUrl?: string;
  adminUrl?: string;
  validateToken?: string;
  login?: string;
  logout?: string;
  BASE_URL?: string;
  AUDIT_URL?: string;
}

@Injectable({ providedIn: 'root' })
export class AppConfigService {
  private appConfig: AppConfig = {};

  constructor(private http: HttpClient) {}

  async loadAppConfig(): Promise<void> {
    const local = isLocalHost();
    const path = local ? './assets/config.local.json' : './assets/config.json';
    try {
      this.appConfig = this.normalize(await firstValueFrom(this.http.get<AppConfig>(path)));
    } catch {
      this.appConfig = this.normalize(
        await firstValueFrom(this.http.get<AppConfig>('./assets/config.json'))
      );
    }
    if (!local) {
      this.appConfig.localLogin = false;
    }
  }

  getConfig(): AppConfig {
    return this.appConfig;
  }

  /** Same join as admin-ui: `{baseUrl}{path}` with `baseUrl` already slash-terminated. */
  apiUrl(path: string): string {
    const base = this.appConfig.baseUrl ?? '';
    const suffix = path.startsWith('/') ? path.slice(1) : path;
    return `${base}${suffix}`;
  }

  /** Audit REST root on the MOSIP API host, e.g. `https://api-internal.../v1/auditmanager`. */
  auditApiBase(): string {
    const host = (this.appConfig.BASE_URL ?? '').replace(/\/$/, '');
    const path = (this.appConfig.AUDIT_URL ?? '/v1/auditmanager/').replace(/\/$/, '');
    if (host) {
      return `${host}${path.startsWith('/') ? path : `/${path}`}`;
    }
    const base = (this.appConfig.baseUrl ?? '').replace(/\/$/, '');
    if (/^https?:\/\//i.test(base)) {
      return `${base}/auditmanager`;
    }
    return '/v1/auditmanager';
  }

  private normalize(cfg: AppConfig): AppConfig {
    const host = (cfg.BASE_URL ?? '').replace(/\/$/, '');
    let baseUrl = (cfg.baseUrl ?? '').trim();
    if (!baseUrl && host) {
      baseUrl = `${host}/v1/`;
    }
    if (baseUrl && !baseUrl.endsWith('/')) {
      baseUrl += '/';
    }
    cfg.baseUrl = baseUrl;
    cfg.primaryLangCode = cfg.primaryLangCode || 'eng';
    cfg.adminUrl = cfg.adminUrl || '/audit-manager-ui/';
    cfg.validateToken = cfg.validateToken || 'auditmanager/authorize/admin/validateToken';
    cfg.login = cfg.login || 'auditmanager/login/';
    cfg.logout = cfg.logout || 'auditmanager/logout/user';
    return cfg;
  }
}

function isLocalHost(): boolean {
  const host = window.location.hostname;
  return host === 'localhost' || host === '127.0.0.1';
}
