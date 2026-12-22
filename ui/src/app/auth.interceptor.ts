import { HttpErrorResponse, HttpInterceptorFn, HttpResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { tap } from 'rxjs';
import { AppConfigService } from './app-config.service';
import { isAuthError, LoginRedirectService } from './login-redirect.service';

function readCookie(name: string): string {
  const prefix = `${name}=`;
  for (const part of document.cookie.split(';')) {
    const trimmed = part.trim();
    if (trimmed.startsWith(prefix)) {
      return decodeURIComponent(trimmed.slice(prefix.length));
    }
  }
  return '';
}

function hasSession(body: { response?: unknown } | null | undefined): boolean {
  const user = body?.response;
  return (!!user && typeof user === 'object') || (typeof user === 'string' && user.length > 0);
}

/** Sends the Keycloak session cookie. A validateToken 200 with no session opens Keycloak. */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  if (req.url.includes('assets/config.json') || req.url.includes('assets/config.local.json')) {
    return next(req);
  }
  const xsrf = readCookie('XSRF-TOKEN');
  const authed = req.clone({
    withCredentials: true,
    setHeaders: xsrf ? { 'X-XSRF-TOKEN': xsrf } : {}
  });
  const localLogin = inject(AppConfigService).getConfig().localLogin === true;
  const redirect = inject(LoginRedirectService);
  return next(authed).pipe(
    tap({
      next: (event) => {
        if (localLogin || !(event instanceof HttpResponse) || !event.url?.includes('validateToken')) {
          return;
        }
        const body = event.body as { response?: unknown } | null;
        if (!hasSession(body)) {
          redirect.redirect(window.location.href);
        }
      },
      error: (err) => {
        if (localLogin || !(err instanceof HttpErrorResponse)) {
          return;
        }
        const validate = err.url?.includes('validateToken');
        if (validate && (!err.status || err.status === 400)) {
          return;
        }
        if (validate || err.status === 401 || isAuthError(err.error)) {
          redirect.redirect(window.location.href);
        }
      }
    })
  );
};
