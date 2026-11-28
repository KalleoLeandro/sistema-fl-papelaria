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

  it('opens the selected date and expands a crowded day in the monthly view', () => {
    dashboardServiceSpy.retornarAgendaEventos.and.returnValue(of(Array.from({ length: 8 }, (_, i) => ({
      tipo: 'AGENDAMENTO', referenciaId: i + 1, empresaId: null, titulo: 'Compromisso ' + i,
      subtitulo: '', dataEvento: '2026-11-23', concluido: false, diaInteiro: true
    }))));
    component.carregarAgenda();
    fixture.detectChanges();

    const pagina: HTMLElement = fixture.nativeElement;
    const data = pagina.querySelector<HTMLInputElement>('input[type=date]')!;
    data.value = '2026-11-23';
    data.dispatchEvent(new Event('change'));
    fixture.detectChanges();

    const dia = pagina.querySelector('[data-date="2026-11-23"].fc-daygrid-day')!;
    const visiveis = Array.from(dia.querySelectorAll('.fc-event'))
      .filter(evento => getComputedStyle(evento).visibility !== 'hidden')
      .map(evento => evento.getBoundingClientRect())
      .sort((a, b) => a.top - b.top);
    expect(visiveis.length).toBe(8);
    expect(visiveis.every((evento, i) => i === 0 || evento.top >= visiveis[i - 1].bottom)).toBeTrue();
    expect(dia.querySelector('.fc-more-link')).toBeNull();
    pagina.querySelector<HTMLButtonElement>('.fc-timeGridDay-button')!.click();
    fixture.detectChanges();
    expect(pagina.querySelector('.fc-timeGridDay-view')).not.toBeNull();
    expect(pagina.querySelector('.fc-popover')).toBeNull();
    expect(pagina.querySelectorAll('.fc-timeGridDay-view .fc-event').length).toBe(8);

    pagina.querySelector<HTMLButtonElement>('.fc-timeGridWeek-button')!.click();
    fixture.detectChanges();
    expect(pagina.querySelector('.fc-timeGridWeek-view')).not.toBeNull();
  });

  it('counts events spanning the selected date and keeps their monthly bars clear of each other', () => {
    const intervalos = [
      ['2026-11-19', '2026-11-26'],
      ['2026-11-20', '2026-11-24'],
      ['2026-11-21', '2026-11-25'],
      ['2026-11-22', '2026-11-27'],
      ['2026-11-23', '2026-11-25'],
      ['2026-11-23T08:30:00', '2026-11-23T09:30:00'],
      ['2026-11-20', '2026-11-23']
    ];
    dashboardServiceSpy.retornarAgendaEventos.and.returnValue(of(intervalos.map(([inicio, fim], i) => ({
      tipo: i === 5 ? 'AGENDAMENTO' : 'ORDEM_SERVICO', referenciaId: i + 1,
      titulo: 'Evento com titulo longo ' + i, subtitulo: '',
      dataEvento: inicio, dataFim: fim, concluido: false, diaInteiro: i !== 5
    }))));
    component.carregarAgenda();
    fixture.detectChanges();

    const pagina: HTMLElement = fixture.nativeElement;
    pagina.style.width = '580px';
    const data = pagina.querySelector<HTMLInputElement>('input[type=date]')!;
    data.value = '2026-11-23';
    data.dispatchEvent(new Event('change'));
    fixture.detectChanges();

    const dia = pagina.querySelector('[data-date="2026-11-23"].fc-daygrid-day')!;
    const celula = dia.getBoundingClientRect();
    const meio = (celula.left + celula.right) / 2;
    const faixas = Array.from(pagina.querySelectorAll('.fc-dayGridMonth-view .fc-event'))
      .filter(evento => getComputedStyle(evento).visibility !== 'hidden')
      .map(evento => evento.getBoundingClientRect())
      .filter(evento => evento.left <= meio && meio < evento.right
        && evento.top >= celula.top && evento.bottom <= celula.bottom)
      .sort((a, b) => a.top - b.top);

    expect(faixas.length).toBe(6);
    const tooltips = Array.from(pagina.querySelectorAll<HTMLElement>('.fc-dayGridMonth-view .fc-event'))
      .map(evento => evento.title);
    expect(tooltips).toContain(jasmine.stringMatching(/19\/11\/2026[\s\S]*25\/11\/2026/));
    expect(tooltips).toContain(jasmine.stringMatching(/23\/11\/2026[\s\S]*08:30[\s\S]*09:30/));
    expect(faixas.every((faixa, i) => i === 0 || faixa.top >= faixas[i - 1].bottom)).toBeTrue();
    expect(dia.querySelector('.fc-more-link')).toBeNull();
    pagina.querySelector<HTMLButtonElement>('.fc-timeGridDay-button')!.click();
    fixture.detectChanges();
    expect(pagina.querySelectorAll('.fc-timeGridDay-view .fc-event').length).toBe(6);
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
        { provide: AgendamentoService, useValue: {
          listarTipos: () => of(['Coleta']),
          adicionarTipo: (nome: string) => of({ nome }),
          editarTipo: (_anterior: string, nome: string) => of({ nome }),
          buscarPorId: () => of({ id: 1, tipo_tarefa: 'Coleta' })
        } }
      ]
    });
  });

  it('adiciona e edita um tipo de agendamento', async () => {
    const harness = await RouterTestingHarness.create();
    const cadastro = await harness.navigateByUrl('/agenda/cadastrar/1', CadastrarComponent);
    cadastro.mostrandoCampoTipo = true;
    cadastro.novoTipo.setValue('  Vistoria  ');
    cadastro.salvarTipo();

    expect(cadastro.tiposTarefa).toContain('Vistoria');
    expect(cadastro.cadastroForm.controls.tipoTarefa.value).toBe('Vistoria');
    expect(cadastro.mostrandoCampoTipo).toBeFalse();

    cadastro.cadastroForm.controls.tipoTarefa.setValue('Coleta');
    cadastro.abrirEdicaoTipo();
    expect(cadastro.novoTipo.value).toBe('Coleta');
    cadastro.novoTipo.setValue('Coleta programada');
    cadastro.salvarTipo();

    expect(cadastro.tiposTarefa).not.toContain('Coleta');
    expect(cadastro.cadastroForm.controls.tipoTarefa.value).toBe('Coleta programada');
    expect(cadastro.tipoCarregado).toBe('Coleta programada');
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
