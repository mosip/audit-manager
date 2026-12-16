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

/** Sends the Keycloak session cookie and returns to login on 401, same as admin-ui. */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  if (req.url.includes('assets/config.json')) {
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
        const body = event.body as { response?: unknown; errors?: { errorCode?: string }[] } | null;
        if (!body?.response && isAuthError(body)) {
          redirect.redirect(window.location.href);
        }
      },
      error: (err) => {
        if (!localLogin && err instanceof HttpErrorResponse && err.status === 401) {
          redirect.redirect(window.location.href);
        }
      }
    })
  );
};
