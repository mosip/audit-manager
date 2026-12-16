import { Injectable } from '@angular/core';
import { AppConfigService } from './app-config.service';

/** Same codes admin-ui treats as "send the browser to Keycloak", plus the cookie-missing codes from the auth-code proxy. */
const AUTH_ERROR_CODES = ['KER-ATH-007', 'KER-ATH-006', 'KER-ATH-401', 'KER-ACP-001', 'KER-ACP-002'];

export function isAuthError(body: { errors?: { errorCode?: string }[] } | null | undefined): boolean {
  const code = body?.errors?.[0]?.errorCode;
  return !!code && AUTH_ERROR_CODES.includes(code);
}

/**
 * Keycloak login redirect used by admin-ui: set a UUID `state` cookie, then navigate to
 * `{baseUrl}{login}{base64(returnUrl)}?state={uuid}`.
 */
@Injectable({ providedIn: 'root' })
export class LoginRedirectService {
  private sent = false;

  constructor(private appConfig: AppConfigService) {}

  redirect(url: string): boolean {
    if (this.sent) {
      return true;
    }
    const loginUrl = this.appConfig.apiUrl(this.appConfig.getConfig().login ?? 'admin/login/');
    if (!/^https?:\/\//i.test(loginUrl)) {
      return false;
    }
    this.sent = true;
    const stateParam = crypto.randomUUID();
    document.cookie = `state=${stateParam}; path=/`;
    window.location.href = `${loginUrl}${btoa(url)}?state=${stateParam}`;
    return true;
  }

  logout(url: string): void {
    const logoutPath = this.appConfig.getConfig().logout ?? 'admin/logout/user';
    const logoutUrl = this.appConfig.apiUrl(logoutPath);
    window.location.href = `${logoutUrl}?redirecturi=${btoa(url)}`;
  }
}
