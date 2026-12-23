import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { of, throwError } from 'rxjs';

import { LoginComponent } from './login.component';
import { LoginService } from '@services/login.service';
import { ToastService } from '@services/toast.service';

describe('LoginComponent', () => {
  let component: LoginComponent;
  let fixture: ComponentFixture<LoginComponent>;
  let loginService: jasmine.SpyObj<LoginService>;
  let router: jasmine.SpyObj<Router>;
  let toastService: jasmine.SpyObj<ToastService>;

  beforeEach(async () => {
    loginService = jasmine.createSpyObj<LoginService>('LoginService', ['validarLogin', 'persistSessionMetadata', 'restaurarSessao']);
    router = jasmine.createSpyObj<Router>('Router', ['navigate']);
    toastService = jasmine.createSpyObj<ToastService>('ToastService', ['error']);
    loginService.restaurarSessao.and.returnValue(of(false));

    await TestBed.configureTestingModule({
      imports: [LoginComponent],
      providers: [
        { provide: LoginService, useValue: loginService },
        { provide: Router, useValue: router },
        { provide: ToastService, useValue: toastService }
      ]
    })
    .compileComponents();

    fixture = TestBed.createComponent(LoginComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('alterna o tema da página e salva a preferência', () => {
    const raiz = document.documentElement;
    const anterior = raiz.getAttribute('data-tema');
    const salvo = localStorage.getItem('fl.tema');
    try {
      raiz.dataset['tema'] = 'claro';
      const botao = fixture.nativeElement.querySelector('app-tema button');
      botao.click();
      fixture.detectChanges();
      expect(raiz.dataset['tema']).toBe('escuro');
      expect(localStorage.getItem('fl.tema')).toBe('escuro');
      expect(botao.getAttribute('aria-pressed')).toBe('true');
      botao.click();
      expect(raiz.dataset['tema']).toBe('claro');
    } finally {
      if (anterior === null) raiz.removeAttribute('data-tema');
      else raiz.dataset['tema'] = anterior;
      if (salvo === null) localStorage.removeItem('fl.tema');
      else localStorage.setItem('fl.tema', salvo);
    }
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('redireciona ao dashboard ao abrir a tela com sessao valida', () => {
    loginService.restaurarSessao.and.returnValue(of(true));

    fixture = TestBed.createComponent(LoginComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    expect(router.navigate).toHaveBeenCalledWith(['/dashboard']);
  });

  it('limpa o estado invalido quando o usuario altera os campos', () => {
    component.invalido = true;
    component.loginForm.patchValue({ login: 'maria' });

    component.change();

    expect(component.invalido).toBeFalse();
  });

  it('informa invalidade do campo quando tocado', () => {
    const control = component.loginForm.get('login');
    control?.markAsTouched();

    expect(component.isInvalid('login')).toBeTrue();
  });

  it('marca o formulario quando tenta logar com campos invalidos', () => {
    spyOn(component.loginForm, 'markAllAsTouched');

    component.logar();

    expect(component.loginForm.markAllAsTouched).toHaveBeenCalled();
    expect(loginService.validarLogin).not.toHaveBeenCalled();
  });

  it('persiste a sessao e navega quando o login da certo', () => {
    component.loginForm.patchValue({ login: 'maria', senha: '123' });
    loginService.validarLogin.and.returnValue(of({ userName: 'Maria', perfil: 'ADMIN' } as any));

    component.logar();

    expect(loginService.persistSessionMetadata).toHaveBeenCalled();
    expect(router.navigate).toHaveBeenCalledWith(['/dashboard']);
  });

  it('trata erro 401 limpando o formulario e marcando invalido', () => {
    component.loginForm.patchValue({ login: 'maria', senha: '123' });
    loginService.validarLogin.and.returnValue(throwError(() => ({
      status: 401,
      error: { message: 'Credenciais invalidas' }
    })));

    component.logar();

    expect(toastService.error).toHaveBeenCalledWith('Credenciais invalidas');
    expect(component.invalido).toBeTrue();
    expect(component.loginForm.value).toEqual({ login: '', senha: '' });
  });
});
