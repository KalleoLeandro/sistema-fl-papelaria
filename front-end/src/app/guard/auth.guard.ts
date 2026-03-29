import { inject } from '@angular/core';
import { ActivatedRouteSnapshot, CanActivateFn, Router, RouterStateSnapshot } from '@angular/router';
import { LoginService } from '@services/login.service';
import { map, catchError, of } from 'rxjs';

export const authGuard: CanActivateFn = (route: ActivatedRouteSnapshot, state: RouterStateSnapshot) => {
  const authService = inject(LoginService);
  const router = inject(Router);

  return authService.restaurarSessao().pipe(
    map((isAuthenticated) => {
      if (isAuthenticated) {
        return true;
      }

      authService.clearSessionMetadata();
      return router.createUrlTree(['login']);
    }),
    catchError(() => {
      authService.clearSessionMetadata();
      return of(router.createUrlTree(['login']));
    })
  );  
};
