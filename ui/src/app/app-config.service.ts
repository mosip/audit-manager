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
    this.appConfig = await firstValueFrom(this.http.get<AppConfig>('assets/config.json'));
    if (!this.appConfig.primaryLangCode) {
      this.appConfig.primaryLangCode = 'eng';
    }
  }

  getConfig(): AppConfig {
    return this.appConfig;
  }
}
