import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { Component } from '@angular/core';
import { RouterTestingHarness } from '@angular/router/testing';
import { of } from 'rxjs';
import { AgendamentoService } from '@services/agendamento.service';
import { DashboardService } from '@services/dashboard.service';

import { AgendaComponent } from './agenda.component';
import { CadastrarComponent } from './cadastrar/cadastrar.component';
import { DetalhesComponent } from './detalhes/detalhes.component';

@Component({ template: '' })
class DestinoTesteAgenda {}

describe('AgendaComponent', () => {
  let component: AgendaComponent;
  let fixture: ComponentFixture<AgendaComponent>;
  let dashboardServiceSpy: jasmine.SpyObj<DashboardService>;

  beforeEach(async () => {
    dashboardServiceSpy = jasmine.createSpyObj<DashboardService>('DashboardService', ['retornarAgendaEventos']);
    dashboardServiceSpy.retornarAgendaEventos.and.returnValue(of([]));

    await TestBed.configureTestingModule({
      imports: [AgendaComponent],
      providers: [
        provideRouter([]),
        { provide: AgendamentoService, useValue: { statusGoogle: () => of({ fonte: 'LOCAL' }) } },
        { provide: DashboardService, useValue: dashboardServiceSpy }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(AgendaComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('shows authorization only for initial setup and permission failures', () => {
    Object.defineProperty(component, 'podeAutorizarGoogle', { value: true });
    component.google = {
      configurado: true,
      conectado: false,
      requer_autorizacao: false,
      fonte: 'LOCAL',
      ultima_sincronizacao: '',
      pendencias: 0
    };

    const buttons = () => {
      fixture.detectChanges();
      return Array.from((fixture.nativeElement as HTMLElement).querySelectorAll('button'))
        .map(button => button.textContent?.trim());
    };

    expect(buttons()).toContain('Conectar Google Calendar');
    component.google = { ...component.google, conectado: true };
    expect(buttons()).not.toContain('Reconectar Google Calendar');
    component.google = { ...component.google, requer_autorizacao: true };
    expect(buttons()).toContain('Reconectar Google Calendar');
    component.google = { ...component.google, requer_autorizacao: false, fonte: 'GOOGLE' };
    expect(buttons()).not.toContain('Reconectar Google Calendar');
    expect((fixture.nativeElement as HTMLElement).textContent).not.toContain('Usando a agenda local');
  });

  it('shows appointments and service orders in the calendar and list', () => {
    const tipos = ['AGENDAMENTO', 'ATENDIMENTO', 'ORDEM_SERVICO', 'MANUTENCAO', 'FINALIZACAO_CONTRATO'];
    dashboardServiceSpy.retornarAgendaEventos.and.returnValue(of(tipos.map((tipo, i) => ({
      tipo, referenciaId: i + 1, empresaId: null, titulo: tipo, subtitulo: '',
      dataEvento: '2026-11-23T10:00:00', concluido: false, corGoogle: '3'
    }))));

    component.carregarAgenda();
    fixture.detectChanges();

    const items = (fixture.nativeElement as HTMLElement).querySelectorAll('.contract-name');
    expect(Array.from(items, item => item.textContent?.trim())).toEqual(['AGENDAMENTO', 'ORDEM_SERVICO']);
    expect(items[0].querySelector('.cor-evento')?.getAttribute('aria-label')).toBe('Uva');
    expect(component.calendarioOptions.events).toEqual([jasmine.objectContaining({
      title: 'AGENDAMENTO', backgroundColor: '#8e24aa', borderColor: '#8e24aa'
    }), jasmine.objectContaining({ title: 'ORDEM_SERVICO' })]);
  });
});

describe('Voltar dos agendamentos', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([
          { path: 'agenda', component: DestinoTesteAgenda },
          { path: 'agenda/cadastrar', component: CadastrarComponent },
          { path: 'agenda/cadastrar/:id', component: CadastrarComponent },
          { path: 'agenda/detalhes/:id', component: DetalhesComponent }
        ]),
        { provide: AgendamentoService, useValue: { tiposTarefa: [], buscarPorId: () => of({ id: 1 }) } }
      ]
    });
  });

  for (const caminho of ['/agenda/cadastrar', '/agenda/cadastrar/1', '/agenda/detalhes/1']) {
    it(`volta para a agenda a partir de ${caminho}`, async () => {
      const harness = await RouterTestingHarness.create(caminho);
      const link = harness.routeNativeElement!.querySelector<HTMLAnchorElement>('a[routerLink="/agenda"]')!;
      expect(link.getAttribute('href')).toBe('/agenda');
      link.click();
      await harness.fixture.whenStable();
      expect(TestBed.inject(Router).url).toBe('/agenda');
    });
  }
});
