import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { ComercialService } from '@services/comercial.service';
import { HistoricoComponent } from './historico.component';

it('consulta a data do caixa e mostra horário, cliente, total e link da venda', () => {
  const dia = '2026-12-19';
  const historicoCaixa = jasmine.createSpy().and.returnValue(of({
    dia, total: 75, vendas: [{id: 12, codigo: 'VEN-12', horario: dia + 'T16:45:12', cliente: 'Ana', valor: 75, pagamento: 'PIX'}]
  }));
  TestBed.configureTestingModule({ imports: [HistoricoComponent], providers: [
    provideRouter([]), {provide: ComercialService, useValue: { historicoCaixa }},
    {provide: ActivatedRoute, useValue: {queryParamMap: of(convertToParamMap({dia}))}}
  ] });
  const fixture = TestBed.createComponent(HistoricoComponent);
  fixture.detectChanges();
  expect(historicoCaixa).toHaveBeenCalledWith(dia);
  const el = fixture.nativeElement;
  expect(el.textContent).toContain('16:45:12');
  expect(el.textContent).toContain('Ana');
  expect(el.querySelector('.ms-auto strong').textContent).toContain('75');
  expect(el.querySelector('tbody a').getAttribute('href')).toContain('/comercial/vendas/detalhes/12');
});
