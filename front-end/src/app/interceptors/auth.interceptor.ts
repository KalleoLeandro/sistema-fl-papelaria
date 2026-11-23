import { HttpContextToken, HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { LoginService } from '@services/login.service';
import { catchError, switchMap, throwError } from 'rxjs';

export const PRESERVAR_SESSAO_NA_FALHA = new HttpContextToken<boolean>(() => false);

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const loginService = inject(LoginService);
  const router = inject(Router);
  const isExternalRequest = /^https?:\/\//i.test(req.url);
  const isViaCepRequest = req.url.includes('viacep.com.br');

  const request = isExternalRequest || isViaCepRequest
    ? req
    : req.clone({
        withCredentials: true
      });

  const isAuthRoute = request.url.includes('/login/validar-login')
    || request.url.includes('/login/refresh')
    || request.url.includes('/login/logout')
    || request.url.includes('/login/validar-token');
  const isNotificationReadRoute = request.method === 'PUT'
    && request.url.includes('/notificacoes/')
    && (request.url.includes('/ler') || request.url.includes('/ler-todas'));

  return next(request).pipe(
    catchError((error: HttpErrorResponse) => {
      if (isAuthRoute || error.status !== 401) {
        return throwError(() => error);
      }

      return loginService.refreshToken().pipe(
        catchError((refreshError) => {
          if (isNotificationReadRoute || request.context.get(PRESERVAR_SESSAO_NA_FALHA)) {
            return throwError(() => refreshError);
          }

          if (loginService.isAuthenticationError(refreshError)) {
            loginService.clearSessionMetadata();
            void router.navigate(['/login']);
          }

          return throwError(() => refreshError);
        }),
        switchMap(() => next(request))
      );
    })
  );
};
