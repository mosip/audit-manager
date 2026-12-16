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
    this.appConfig = this.normalize(
      await firstValueFrom(this.http.get<AppConfig>('./assets/config.json'))
    );
  }

  getConfig(): AppConfig {
    return this.appConfig;
  }

  /** Absolute URL on the MOSIP API host, e.g. `https://api-internal.../v1/admin/login/`. */
  apiUrl(path: string): string {
    const base = this.appConfig.baseUrl ?? '';
    const suffix = path.startsWith('/') ? path.slice(1) : path;
    return `${base}${suffix}`;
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
    cfg.validateToken = cfg.validateToken || 'admin/authorize/admin/validateToken';
    cfg.login = cfg.login || 'admin/login/';
    cfg.logout = cfg.logout || 'admin/logout/user';
    return cfg;
  }
}
