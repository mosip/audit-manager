import { Injectable } from '@angular/core';
import { AppConfigService } from './app-config.service';

/**
 * Codes that mean "send the browser to Keycloak".
 * Auth-manager puts the code in `errorCode` (KER-ATH-*).
 * kernel-openid-bridge `ClientException` calls `BaseUncheckedException(message, code)`,
 * so an empty session comes back swapped: errorCode "Cookies are empty", message "KER-ACP-001".
 */
const AUTH_ERROR_CODES = ['KER-ATH-007', 'KER-ATH-006', 'KER-ATH-401', 'KER-ACP-001', 'KER-ACP-002'];

export function isAuthError(
  body: { errors?: { errorCode?: string; message?: string }[] } | null | undefined
): boolean {
  const err = body?.errors?.[0];
  if (!err) {
    return false;
  }
  // Proxy swaps fields: errorCode = "Token is not present in cookies", message = "KER-ACP-002".
  const fields = [err.errorCode, err.message].filter((v): v is string => !!v);
  return fields.some((v) => AUTH_ERROR_CODES.includes(v) || AUTH_ERROR_CODES.some((c) => v.includes(c)));
}

/**
 * Keycloak login on this service: set a UUID `state` cookie, then navigate to
 * `{baseUrl}{login}` + btoa(returnUrl) + `?state=` + uuid.
 */
const LOGOUT_FLAG = 'mosip.audit.manualLogout';

@Injectable({ providedIn: 'root' })
export class LoginRedirectService {
  private sent = false;

  constructor(private appConfig: AppConfigService) {}

  redirect(url: string): boolean {
    if (this.sent) {
      return true;
    }
    const cfg = this.appConfig.getConfig();
    const baseUrl = cfg.baseUrl ?? '';
    const login = cfg.login ?? 'auditmanager/login/';
    if (!/^https?:\/\//i.test(baseUrl)) {
      return false;
    }
    this.sent = true;
    const stateParam = crypto.randomUUID();
    document.cookie = `state=${stateParam}; path=/`;
    window.location.href = `${baseUrl}${login}` + btoa(url) + '?state=' + stateParam;
    return true;
  }

  /** True after a Keycloak navigation has been started. */
  openedLogin(): boolean {
    return this.sent;
  }

  /** True after Logout was clicked (Keycloak end-session in progress). */
  isLoggingOut(): boolean {
    return sessionStorage.getItem(LOGOUT_FLAG) === '1';
  }

  beginLogout(): void {
    sessionStorage.setItem(LOGOUT_FLAG, '1');
    this.sent = false;
  }

  clearLogoutFlag(): void {
    sessionStorage.removeItem(LOGOUT_FLAG);
  }

  logout(url: string): void {
    this.beginLogout();
    const cfg = this.appConfig.getConfig();
    const logout = cfg.logout ?? 'auditmanager/logout/user';
    const href = this.appConfig.apiUrl(logout);
    window.location.assign(`${href}?redirecturi=${encodeURIComponent(btoa(url))}`);
  }
}
