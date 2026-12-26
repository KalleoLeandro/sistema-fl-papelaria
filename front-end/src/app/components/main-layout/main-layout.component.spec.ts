import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { LoginService } from '@services/login.service';
import { MenuService } from '@services/menu.service';
import { NotificacaoService } from '@services/notificacao.service';
import { ToastService } from '@services/toast.service';

import { MainLayoutComponent } from './main-layout.component';

describe('MainLayoutComponent', () => {
  let component: MainLayoutComponent;
  let fixture: ComponentFixture<MainLayoutComponent>;
  let loginServiceSpy: jasmine.SpyObj<LoginService>;
  let notificacaoServiceSpy: jasmine.SpyObj<NotificacaoService>;
  let menuServiceSpy: jasmine.SpyObj<MenuService>;
  let toastServiceSpy: jasmine.SpyObj<ToastService>;

  beforeEach(async () => {
    sessionStorage.clear();
    loginServiceSpy = jasmine.createSpyObj<LoginService>('LoginService', [
      'getPerfil',
      'buscarPorToken',
      'persistSessionMetadata',
      'logout',
      'clearSessionMetadata'
    ]);
    loginServiceSpy.getPerfil.and.returnValue(of({ role: 'ADMIN' }));
    loginServiceSpy.buscarPorToken.and.returnValue(of({ nome: 'Maria' }));
    loginServiceSpy.logout.and.returnValue(of(void 0));
    notificacaoServiceSpy = jasmine.createSpyObj<NotificacaoService>('NotificacaoService', [
      'listar',
      'contarNaoLidas',
      'marcarComoLida',
      'marcarTodasComoLidas'
    ]);
    menuServiceSpy = jasmine.createSpyObj<MenuService>('MenuService', ['buscarOrdem', 'salvarOrdem']);
    menuServiceSpy.buscarOrdem.and.returnValue(of(['financeiro', 'agenda']));
    menuServiceSpy.salvarOrdem.and.returnValue(of(void 0));
    toastServiceSpy = jasmine.createSpyObj<ToastService>('ToastService', ['success', 'error', 'info', 'warning']);
    notificacaoServiceSpy.listar.and.returnValue(of([]));
    notificacaoServiceSpy.contarNaoLidas.and.returnValue(of({ quantidade: 0 }));
    notificacaoServiceSpy.marcarComoLida.and.returnValue(of(void 0));
    notificacaoServiceSpy.marcarTodasComoLidas.and.returnValue(of(void 0));

    await TestBed.configureTestingModule({
      imports: [MainLayoutComponent],
      providers: [
        provideRouter([]),
        { provide: LoginService, useValue: loginServiceSpy },
        { provide: MenuService, useValue: menuServiceSpy },
        { provide: NotificacaoService, useValue: notificacaoServiceSpy },
        { provide: ToastService, useValue: toastServiceSpy }
      ]
    })
    .compileComponents();

    fixture = TestBed.createComponent(MainLayoutComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('mostra o seletor de tema após o login e atualiza o rótulo', () => {
    const botao = fixture.nativeElement.querySelector('.toolbar-actions app-tema button');
    const tema = document.documentElement.getAttribute('data-tema');
    const salvo = localStorage.getItem('fl.tema');
    try {
      expect(botao.textContent.trim()).toBe(tema === 'escuro' ? 'Modo claro' : 'Modo escuro');
      botao.click();
      fixture.detectChanges();
      expect(botao.textContent.trim()).toBe(tema === 'escuro' ? 'Modo escuro' : 'Modo claro');
      expect(document.documentElement.dataset['tema']).toBe(tema === 'escuro' ? 'claro' : 'escuro');
    } finally {
      if (tema === null) document.documentElement.removeAttribute('data-tema');
      else document.documentElement.dataset['tema'] = tema;
      if (salvo === null) localStorage.removeItem('fl.tema');
      else localStorage.setItem('fl.tema', salvo);
    }
  });

  it('aplica a ordem gravada, salva a nova e desfaz quando a gravação falha', () => {
    const rotas = () => component.menuItems.map(item => item.route);
    expect(rotas().slice(0, 3)).toEqual(['financeiro', 'agenda', 'cadastros']);
    const mover = (de: number, para: number) => component.reordenarMenu(
      { previousIndex: de, currentIndex: para } as Parameters<typeof component.reordenarMenu>[0]);

    component.perfil = 'USER';
    mover(0, 1);
    expect(rotas().slice(0, 3)).toEqual(['financeiro', 'cadastros', 'agenda']);
    expect(menuServiceSpy.salvarOrdem).toHaveBeenCalledOnceWith(rotas());

    const antes = rotas();
    menuServiceSpy.salvarOrdem.and.returnValue(throwError(() => new Error('offline')));
    mover(1, 0);
    expect(rotas()).toEqual(antes);
    expect(toastServiceSpy.error).toHaveBeenCalled();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('carrega perfil e nome do usuario ao iniciar', () => {
    component.ngOnInit();

    expect(loginServiceSpy.getPerfil).toHaveBeenCalled();
    expect(loginServiceSpy.buscarPorToken).toHaveBeenCalled();
    expect(component.perfil).toBe('ADMIN');
    expect(component.userName).toBe('Maria');
    expect(loginServiceSpy.persistSessionMetadata).toHaveBeenCalledWith({ role: 'ADMIN' });
    expect(loginServiceSpy.persistSessionMetadata).toHaveBeenCalledWith({
      userName: 'Maria',
      perfil: 'ADMIN'
    });
  });

  it('mantem a tela responsiva e controla a sidebar', () => {
    spyOnProperty(window, 'innerWidth').and.returnValue(800);

    component.handleViewport();
    expect(component.isMobile).toBeTrue();
    expect(component.sidebarOpened).toBeFalse();

    component.toggleSidebar();
    expect(component.sidebarOpened).toBeTrue();

    component.closeSidebarOnMobile();
    expect(component.sidebarOpened).toBeFalse();
  });

  it('nao fecha a sidebar em desktop e respeita permissoes', () => {
    spyOnProperty(window, 'innerWidth').and.returnValue(1280);

    component.handleViewport();
    component.closeSidebarOnMobile();

    expect(component.sidebarOpened).toBeTrue();
    component.perfil = 'DEV';
    expect(component.canAccess(['ADMIN', 'DEV'])).toBeTrue();
    component.perfil = '';
    expect(component.canAccess(['ADMIN'])).toBeFalse();
  });

  it('realiza logout com sucesso', () => {
    const navigateSpy = spyOn(component.route, 'navigate');

    component.sair();

    expect(loginServiceSpy.logout).toHaveBeenCalled();
    expect(loginServiceSpy.clearSessionMetadata).toHaveBeenCalled();
    expect(navigateSpy).toHaveBeenCalledWith(['/login']);
  });

  it('realiza cleanup mesmo quando logout falha', () => {
    loginServiceSpy.logout.and.returnValue(throwError(() => new Error('falha')));
    const navigateSpy = spyOn(component.route, 'navigate');

    component.sair();

    expect(loginServiceSpy.clearSessionMetadata).toHaveBeenCalled();
    expect(navigateSpy).toHaveBeenCalledWith(['/login']);
  });

  it('tolera erros ao carregar perfil e usuario', () => {
    spyOn(console, 'log');
    loginServiceSpy.getPerfil.and.returnValue(throwError(() => new Error('perfil')));
    loginServiceSpy.buscarPorToken.and.returnValue(throwError(() => new Error('usuario')));

    component.ngOnInit();

    expect(console.log).toHaveBeenCalledTimes(2);
  });

  it('mantem o nome atual quando a busca por token nao retorna nome', () => {
    component.userName = 'Nome Atual';
    loginServiceSpy.buscarPorToken.and.returnValue(of({ nome: '' }));

    component.ngOnInit();

    expect(component.userName).toBe('Nome Atual');
    expect(loginServiceSpy.persistSessionMetadata).toHaveBeenCalledWith({
      userName: 'Nome Atual',
      perfil: 'ADMIN'
    });
  });

  it('carrega notificacoes, mostra toast quando aumenta e controla leitura', () => {
    const notificacao = {
      id: 'n1',
      titulo: 'Titulo',
      mensagem: 'Mensagem',
      tipo_registro: 'VENDA',
      registro_id: 1,
      usuario_origem_id: 2,
      usuario_origem_nome: 'Ana',
      lida: false,
      criado_em: new Date().toISOString(),
      lida_em: null
    };
    notificacaoServiceSpy.listar.and.returnValue(of([notificacao]));
    notificacaoServiceSpy.contarNaoLidas.and.returnValue(of({ quantidade: 1 }));

    component.carregarNotificacoes(false);
    component.carregarNotificacoes(true);

    expect(component.notificacoes.length).toBe(1);
    expect(component.quantidadeNaoLidas).toBe(1);
    expect(toastServiceSpy.info).not.toHaveBeenCalled();

    component.toggleNotifications();
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('.notification-item').textContent).toContain('Titulo');
    expect(fixture.nativeElement.querySelector('.notification-item').textContent).toContain('Mensagem');
    expect(fixture.nativeElement.querySelector('.notification-badge').textContent.trim()).toBe('1');

    const event = jasmine.createSpyObj<Event>('Event', ['preventDefault', 'stopPropagation']);
    notificacaoServiceSpy.listar.and.returnValue(of([{ ...notificacao, lida: true }]));
    notificacaoServiceSpy.contarNaoLidas.and.returnValue(of({ quantidade: 0 }));
    component.marcarNotificacaoComoLida(notificacao, event);

    expect(event.preventDefault).toHaveBeenCalled();
    expect(component.notificacaoEstaLida(component.notificacoes[0])).toBeTrue();
    expect(component.quantidadeNaoLidas).toBe(0);
    expect(notificacaoServiceSpy.marcarComoLida).toHaveBeenCalledWith('n1');
  });

  it('marca todas como lidas, alterna painel e fecha ao clicar fora', () => {
    component.notificacoes = [{
      id: 'n1',
      titulo: 'Titulo',
      mensagem: 'Mensagem',
      tipo_registro: 'VENDA',
      registro_id: 1,
      usuario_origem_id: 2,
      usuario_origem_nome: 'Ana',
      lida: false,
      criado_em: new Date().toISOString(),
      lida_em: null
    }];
    component.quantidadeNaoLidas = 1;
    const event = jasmine.createSpyObj<Event>('Event', ['preventDefault', 'stopPropagation']);

    component.toggleNotifications(event);
    expect(component.notificationsOpen).toBeTrue();
    component.notificationsOpen = false;
    component.handleDocumentClick(new MouseEvent('click'));
    expect(component.notificationsOpen).toBeFalse();

    component.quantidadeNaoLidas = 1;
    component.marcarTodasComoLidas(event);
    expect(component.quantidadeNaoLidas).toBe(0);
    expect(notificacaoServiceSpy.marcarTodasComoLidas).toHaveBeenCalled();

    component.marcarTodasComoLidas();
    expect(notificacaoServiceSpy.marcarTodasComoLidas).toHaveBeenCalledTimes(1);
  });

  it('tolera erro nas notificacoes e desmonta assinatura', () => {
    spyOn(console, 'log');
    notificacaoServiceSpy.listar.and.returnValue(throwError(() => new Error('notificacoes')));

    component.carregarNotificacoes();
    component.ngOnDestroy();

    expect(console.log).toHaveBeenCalled();
  });

  it('mantem o total de nao lidas independente do limite da lista e avisa quando aumenta', () => {
    component.carregarNotificacoes(false);
    notificacaoServiceSpy.contarNaoLidas.and.returnValue(of({ quantidade: 25 }));
    component.carregarNotificacoes();

    expect(component.quantidadeNaoLidas).toBe(25);
    expect(toastServiceSpy.info).toHaveBeenCalledWith('Você recebeu 25 novas notificações.');
  });

  it('preserva notificacoes nao lidas quando a gravacao falha', () => {
    spyOn(console, 'log');
    const notificacao = {
      id: 'n1', titulo: 'Venda atualizada', mensagem: 'Ana atualizou a venda',
      tipo_registro: 'VENDA', registro_id: 1, usuario_origem_id: 2,
      usuario_origem_nome: 'Ana', lida: false, criado_em: new Date().toISOString(), lida_em: null
    };
    component.notificacoes = [notificacao];
    component.quantidadeNaoLidas = 1;
    notificacaoServiceSpy.marcarComoLida.and.returnValue(throwError(() => new Error('offline')));
    notificacaoServiceSpy.marcarTodasComoLidas.and.returnValue(throwError(() => new Error('offline')));

    component.marcarNotificacaoComoLida(notificacao);
    component.marcarTodasComoLidas();

    expect(component.notificacaoEstaLida(component.notificacoes[0])).toBeFalse();
    expect(component.quantidadeNaoLidas).toBe(1);
    expect(toastServiceSpy.error).toHaveBeenCalledTimes(2);
  });
});
