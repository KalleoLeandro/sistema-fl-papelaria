import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { DashboardService } from '@services/dashboard.service';
import { LoginService } from '@services/login.service';
import { of, throwError } from 'rxjs';

import { DashboardComponent } from './dashboard.component';
import Chart from 'chart.js/auto';

describe('DashboardComponent', () => {
  let component: DashboardComponent;
  let fixture: ComponentFixture<DashboardComponent>;
  let dashboardServiceSpy: jasmine.SpyObj<DashboardService>;
  let loginServiceSpy: jasmine.SpyObj<LoginService>;
  let routerSpy: jasmine.SpyObj<Router>;

  beforeEach(async () => {
    sessionStorage.setItem('perfil', 'ADMIN');
    dashboardServiceSpy = jasmine.createSpyObj<DashboardService>('DashboardService', [
      'retornarLucrosDoMes',
      'retornarLucrosDoAno',
      'retornarContratosAcabando',
      'retornarContratosCalendario',
      'retornarChamadosCancelados',
      'retornarTotalChamadosMes',
      'retornarChamadosAtrasados',
      'retornarChamadosAtendidosPorMim',
      'retornarLucrosPorMes',
      'retornarQuantidadeAtendimentosPorTipo',
      'retornarVendasPorMes',
      'retornarFaturamentoPorPeriodo'
    ]);

    loginServiceSpy = jasmine.createSpyObj<LoginService>('LoginService', ['getPerfil', 'persistSessionMetadata']);
    routerSpy = jasmine.createSpyObj<Router>('Router', ['navigate']);

    dashboardServiceSpy.retornarLucrosDoMes.and.returnValue(of({ lucro: 0 }));
    dashboardServiceSpy.retornarLucrosDoAno.and.returnValue(of({ lucro: 0 }));
    dashboardServiceSpy.retornarContratosAcabando.and.returnValue(of({ total: 0 }));
    dashboardServiceSpy.retornarContratosCalendario.and.returnValue(of([]));
    dashboardServiceSpy.retornarChamadosCancelados.and.returnValue(of({ total: 0 }));
    dashboardServiceSpy.retornarTotalChamadosMes.and.returnValue(of({ total: 0 }));
    dashboardServiceSpy.retornarChamadosAtrasados.and.returnValue(of({ total: 0 }));
    dashboardServiceSpy.retornarChamadosAtendidosPorMim.and.returnValue(of({ total: 0 }));
    dashboardServiceSpy.retornarLucrosPorMes.and.returnValue(of([]));
    dashboardServiceSpy.retornarQuantidadeAtendimentosPorTipo.and.returnValue(of([]));
    dashboardServiceSpy.retornarVendasPorMes.and.returnValue(of([]));
    dashboardServiceSpy.retornarFaturamentoPorPeriodo.and.returnValue(of([]));
    loginServiceSpy.getPerfil.and.returnValue(of({ role: 'ADMIN' }));

    await TestBed.configureTestingModule({
      imports: [DashboardComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: DashboardService, useValue: dashboardServiceSpy },
        { provide: LoginService, useValue: loginServiceSpy },
        { provide: Router, useValue: routerSpy }
      ]
    })
    .compileComponents();

    fixture = TestBed.createComponent(DashboardComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('carrega o dashboard mesmo se a consulta de perfil falhar', () => {
    loginServiceSpy.getPerfil.and.returnValue(throwError(() => new Error('falha')));
    spyOn<any>(DashboardComponent.prototype, 'carregarDashboard');

    const localFixture = TestBed.createComponent(DashboardComponent);
    localFixture.detectChanges();

    expect((DashboardComponent.prototype as any).carregarDashboard).toHaveBeenCalled();
  });

  it('expõe descricoes e status derivados do perfil', () => {
    component.perfil = 'ADMIN';
    expect(component.isAdmin).toBeTrue();
    expect(component.dashboardDescricao).toContain('financeiros');

    component.perfil = 'USER';
    expect(component.isAdmin).toBeFalse();
    expect(component.dashboardDescricao).toContain('sua execu');
  });

  it('alterna para a visao operacional e salva a visibilidade por visao', () => {
    try {
      const tela: HTMLElement = fixture.nativeElement;
      const checkbox = tela.querySelector<HTMLInputElement>('input[type="checkbox"]')!;
      checkbox.checked = false;
      checkbox.dispatchEvent(new Event('change'));
      fixture.detectChanges();
      expect(component.itemVisivel('lucroMes')).toBeFalse();

      component.alternarVisao(true);
      fixture.detectChanges();
      expect(component.isAdmin).toBeFalse();
      expect(dashboardServiceSpy.retornarLucrosPorMes).toHaveBeenCalledWith(undefined, true);
      expect(dashboardServiceSpy.retornarTotalChamadosMes).toHaveBeenCalled();
      expect(component.itemVisivel('chamadosMes')).toBeTrue();

      component.alternarVisao(false);
      expect(component.itemVisivel('lucroMes')).toBeFalse();
    } finally {
      component.alterarVisibilidade('lucroMes', true);
    }
  });

  it('so consulta o faturamento por periodo depois de ativado', () => {
    const consulta = dashboardServiceSpy.retornarFaturamentoPorPeriodo;
    try {
      expect(component.itemVisivel('faturamentoPeriodo')).toBeFalse();
      expect(consulta).not.toHaveBeenCalled();

      consulta.and.returnValue(of([{ mes: '2026-01-01', valor: 10 }, { mes: '2026-01-02', valor: 5.5 }]));
      component.alterarVisibilidade('faturamentoPeriodo', true);
      expect(component.itemVisivel('faturamentoPeriodo')).toBeTrue();
      expect(consulta).toHaveBeenCalledOnceWith(component.periodo.inicio, component.periodo.fim);
      expect(component.periodo.inicio.slice(-2)).toBe('01');
      expect(component.totalPeriodo).toBe(15.5);

      component.pesquisarPeriodo('2026-01-01', '2026-01-02');
      expect(consulta).toHaveBeenCalledWith('2026-01-01', '2026-01-02');

      consulta.calls.reset();
      component.pesquisarPeriodo('2026-02-01', '2026-01-01');
      expect(component.erroPeriodo).not.toBe('');
      component.alternarVisao(true);
      component.alternarVisao(false);
      expect(consulta).toHaveBeenCalledTimes(1);

      consulta.calls.reset();
      component.alterarVisibilidade('faturamentoPeriodo', false);
      (component as any).carregarDashboard();
      expect(consulta).not.toHaveBeenCalled();
    } finally {
      component.alterarVisibilidade('faturamentoPeriodo', false);
    }
  });

  it('usa a visao operacional para DEV', () => {
    loginServiceSpy.getPerfil.and.returnValue(of({ role: 'DEV' }));
    const devFixture = TestBed.createComponent(DashboardComponent);
    spyOn<any>(devFixture.componentInstance, 'renderAreaChart');
    spyOn<any>(devFixture.componentInstance, 'renderTipoChart');
    spyOn<any>(devFixture.componentInstance, 'renderVendasChart');
    devFixture.detectChanges();
    expect(devFixture.componentInstance.isAdmin).toBeFalse();
    expect(devFixture.componentInstance.itensDashboard.map(item => item.id)).toContain('chamadosMes');
    expect(dashboardServiceSpy.retornarQuantidadeAtendimentosPorTipo).toHaveBeenCalledWith(undefined, true);
    devFixture.destroy();
  });

  it('formata contratos e descreve dias restantes', () => {
    expect(component.formatarDataContrato('2026-03-21T00:00:00')).toBe('21/03/2026');
    expect(component.formatarDataContrato('')).toBe('-');
    expect(component.descricaoDiasRestantes(-2)).toContain('2 dias');
    expect(component.descricaoDiasRestantes(0)).toBe('Encerra hoje');
    expect(component.descricaoDiasRestantes(1)).toBe('Encerra amanhã');
    expect(component.descricaoDiasRestantes(5)).toBe('Encerra em 5 dias');
  });

  it('navega para empresa a partir da acao direta e do click do calendario', () => {
    component.navegarParaEmpresa(9);
    expect(routerSpy.navigate).toHaveBeenCalledWith(['/empresas/detalhes', 9]);

    component.calendarioContratosOptions.eventClick?.({
      event: { extendedProps: { idEmpresa: 11 } }
    } as any);
    expect(routerSpy.navigate).toHaveBeenCalledWith(['/empresas/detalhes', 11]);
  });

  it('atualiza eventos do calendario com as cores esperadas', () => {
    component.contratosCalendario = [{
      idEmpresa: 1,
      nomeFantasia: 'Acme',
      razaoSocial: 'Acme LTDA',
      dataFim: '2026-03-30T00:00:00',
      diasParaEncerrar: 5
    } as any];

    (component as any).atualizarEventosCalendario();

    const events = component.calendarioContratosOptions.events as any[];
    expect(events.length).toBe(1);
    expect(events[0].start).toBe('2026-03-30');
    expect(events[0].backgroundColor).toBe('#fdba74');
  });

  it('resolve as cores dos contratos por faixa de vencimento', () => {
    expect((component as any).resolverCorEventoContrato(-1)).toBe('#fca5a5');
    expect((component as any).resolverCorEventoContrato(7)).toBe('#fdba74');
    expect((component as any).resolverCorEventoContrato(20)).toBe('#fde68a');
    expect((component as any).resolverCorEventoContrato(60)).toBe('#93c5fd');
  });

  it('destroi os graficos ao encerrar o componente', () => {
    const destroy = jasmine.createSpy('destroy');
    (component as any).areaChart = { destroy } as unknown as Chart;
    (component as any).tipoChart = { destroy } as unknown as Chart;
    (component as any).vendasChart = { destroy } as unknown as Chart;

    component.ngOnDestroy();

    expect(destroy).toHaveBeenCalledTimes(3);
  });
});
