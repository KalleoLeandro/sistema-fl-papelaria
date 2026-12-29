import { provideRouter } from '@angular/router';
import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { ComercialService } from '@services/comercial.service';
import { ToastService } from '@services/toast.service';
import { ListarComponent } from './listar.component';

describe('Conferencia do caixa', () => {
  let service: jasmine.SpyObj<ComercialService>;
  let toast: jasmine.SpyObj<ToastService>;
  beforeEach(async () => {
    service = jasmine.createSpyObj('ComercialService', ['buscarResumoCaixaDia', 'fecharCaixa', 'conferirPendente', 'reabrirCaixa']);
    toast = jasmine.createSpyObj('ToastService', ['error', 'success']);
    service.buscarResumoCaixaDia.and.returnValue(of({ data_referencia: '2026-10-26', fechamentos: [], resumo: [
      { forma_pagamento: 'DINHEIRO', valor_total: 80, valor_recebido: 80, valor_entregue: 100, valor_troco: 20 },
      { forma_pagamento: 'PIX', valor_total: 20, valor_recebido: 20, valor_entregue: 20, valor_troco: 0 }
    ] }));
    await TestBed.configureTestingModule({ imports: [ListarComponent], providers: [provideRouter([]),
      { provide: ComercialService, useValue: service }, { provide: ToastService, useValue: toast }
    ] }).compileComponents();
  });

  it('exibe entregue, troco e liquido por forma sem gerar quebra com valores corretos', () => {
    const fixture = TestBed.createComponent(ListarComponent);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    component.abrirModalFechamento();
    fixture.detectChanges();
    const table = fixture.nativeElement.querySelector('.conferencia-formas');
    expect(table.textContent).toContain('Dinheiro');
    expect(table.textContent).toContain('Troco devolvido');
    expect(table.textContent).toContain('100.00');
    expect(table.textContent).toContain('80.00');
    expect(component.valorEsperadoFechamento).toBe(100);
    component.valorConferido = 100;
    expect(component.quebraCaixa()).toBe(0);
    component.valorConferido = 120;
    expect(component.quebraCaixa()).toBe(20);
  });

  it('confere o pendente sem alterar o caixa atual', () => {
    const fixture = TestBed.createComponent(ListarComponent);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    service.conferirPendente.and.returnValue(of([{ forma_pagamento: 'PIX', valor_total: 32, valor_recebido: 32 }]));
    component.abrirModalFechamento('2026-10-25');
    expect(component.valorEsperadoFechamento).toBe(32);
    expect(component.dataReferenciaFechamento).toBe('2026-10-25');
    expect(component.totalRecebidoCaixaDia()).toBe(100);
  });

  it('mostra o detalhamento do fechamento historico sem usar os valores do dia', () => {
    const fixture = TestBed.createComponent(ListarComponent);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    component.editarFechamento({ id: 1, data_referencia: '2026-10-25', fechado_em: null, valor_total: 50,
      itens: [{ forma_pagamento: 'DINHEIRO', valor_total: 50, valor_recebido: 50, valor_entregue: 100, valor_troco: 50 }] });
    expect(component.resumoFechamento().find(r => r.forma_pagamento === 'DINHEIRO')?.valor_troco).toBe(50);
    expect(component.valorEsperadoFechamento).toBe(50);
    component.valorConferido = NaN;
    component.confirmarFechamento();
    expect(service.fecharCaixa).not.toHaveBeenCalled();
  });

  it('usa fundos escuros e texto claro nos totais e no histórico', () => {
    const raiz = document.documentElement;
    const tema = raiz.getAttribute('data-tema');
    try {
      raiz.setAttribute('data-tema', 'escuro');
      const fixture = TestBed.createComponent(ListarComponent);
      fixture.detectChanges();
      fixture.componentInstance.caixasFechados.set([{ id: 1, data_referencia: '2026-10-25',
        fechado_em: null, valor_total: 78, valor_quebra: 0, itens: [] }]);
      fixture.detectChanges();
      const estilo = (seletor: string) => getComputedStyle(fixture.nativeElement.querySelector(seletor));
      expect(estilo('.destaque').backgroundImage).not.toContain('255, 249, 236');
      for (const seletor of ['.card-top h3', '.caixa-total strong', '.historico-values strong']) {
        expect(estilo(seletor).color).withContext(seletor).toBe('rgb(237, 245, 255)');
      }
      expect(estilo('.sem-quebra').backgroundColor).toBe('rgb(16, 59, 53)');
      expect(estilo('.sem-quebra').color).toBe('rgb(167, 243, 208)');
    } finally {
      if (tema === null) raiz.removeAttribute('data-tema');
      else raiz.setAttribute('data-tema', tema);
    }
  });
});
