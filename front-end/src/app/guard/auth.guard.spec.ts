import { TestBed } from '@angular/core/testing';
import { Router, UrlTree } from '@angular/router';
import { Observable, of, throwError } from 'rxjs';

import { authGuard } from './auth.guard';
import { LoginService } from '@services/login.service';

describe('authGuard', () => {
  let loginService: jasmine.SpyObj<LoginService>;
  let router: jasmine.SpyObj<Router>;

  beforeEach(() => {
    loginService = jasmine.createSpyObj<LoginService>('LoginService', ['restaurarSessao', 'clearSessionMetadata']);
    router = jasmine.createSpyObj<Router>('Router', ['createUrlTree']);
    router.createUrlTree.and.returnValue({} as UrlTree);

    TestBed.configureTestingModule({
      providers: [
        { provide: LoginService, useValue: loginService },
        { provide: Router, useValue: router }
      ]
    });
  });

  it('permite a navegacao quando o token e valido', (done) => {
    loginService.restaurarSessao.and.returnValue(of(true));

    const result$ = TestBed.runInInjectionContext(() => authGuard({} as any, {} as any)) as Observable<boolean | UrlTree>;

    result$.subscribe((result: boolean | UrlTree) => {
      expect(result).toBeTrue();
      expect(loginService.clearSessionMetadata).not.toHaveBeenCalled();
      done();
    });
  });

  it('redireciona para login quando o token nao e valido', (done) => {
    const tree = {} as UrlTree;
    router.createUrlTree.and.returnValue(tree);
    loginService.restaurarSessao.and.returnValue(of(false));

    const result$ = TestBed.runInInjectionContext(() => authGuard({} as any, {} as any)) as Observable<boolean | UrlTree>;

    result$.subscribe((result: boolean | UrlTree) => {
      expect(result).toBe(tree);
      expect(loginService.clearSessionMetadata).toHaveBeenCalled();
      expect(router.createUrlTree).toHaveBeenCalledWith(['login']);
      done();
    });
  });

  it('limpa a sessao e redireciona quando a validacao falha', (done) => {
    const tree = {} as UrlTree;
    router.createUrlTree.and.returnValue(tree);
    loginService.restaurarSessao.and.returnValue(throwError(() => new Error('falha')));

    const result$ = TestBed.runInInjectionContext(() => authGuard({} as any, {} as any)) as Observable<boolean | UrlTree>;

    result$.subscribe((result: boolean | UrlTree) => {
      expect(result).toBe(tree);
      expect(loginService.clearSessionMetadata).toHaveBeenCalled();
      done();
    });
  });
});

describe('Acesso de cliente ao portal',()=>{
 beforeEach(()=>sessionStorage.clear());afterEach(()=>sessionStorage.clear());
 it('redireciona cliente que tenta abrir o painel interno',(done)=>{const tree={} as UrlTree;const router={createUrlTree:jasmine.createSpy().and.returnValue(tree)};TestBed.configureTestingModule({providers:[{provide:LoginService,useValue:{restaurarSessao:()=>of(true)}},{provide:Router,useValue:router}]});sessionStorage.setItem('perfil','CLIENTE');const result=TestBed.runInInjectionContext(()=>authGuard({} as any,{url:'/dashboard'} as any)) as Observable<boolean|UrlTree>;result.subscribe(r=>{expect(r).toBe(tree);expect(router.createUrlTree).toHaveBeenCalledWith(['/portal']);done();});});
 it('permite cliente autenticado acessar o portal',(done)=>{TestBed.configureTestingModule({providers:[{provide:LoginService,useValue:{restaurarSessao:()=>of(true)}},{provide:Router,useValue:{createUrlTree:jasmine.createSpy()}}]});sessionStorage.setItem('perfil','CLIENTE');const result=TestBed.runInInjectionContext(()=>authGuard({} as any,{url:'/portal'} as any)) as Observable<boolean|UrlTree>;result.subscribe(r=>{expect(r).toBeTrue();done();});});
});
