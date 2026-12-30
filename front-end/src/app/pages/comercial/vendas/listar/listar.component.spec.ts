import { TestBed, fakeAsync, tick } from '@angular/core/testing';
import { Router, ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { NEVER, of } from 'rxjs';
import { AtualizacoesService } from '@services/atualizacoes.service';
import { ComercialService } from '@services/comercial.service';
import { ListarComponent } from './listar.component';

describe('Vendas do dia', () => {
  it('ignora filtros antigos e reinicia a paginação à meia-noite de São Paulo', fakeAsync(() => {
    const listarVendas = jasmine.createSpy().and.returnValue(of({ lista: [], total: 21 }));
    const queryParamMap = convertToParamMap({ inicio: '2025-01-01', pesquisa: 'abc', page: '2' });
    TestBed.configureTestingModule({
      imports: [ListarComponent],
      providers: [
        provideRouter([]),
        { provide: Router, useValue: { navigate: jasmine.createSpy() } },
        { provide: ActivatedRoute, useValue: { snapshot: { queryParamMap } } },
        { provide: AtualizacoesService, useValue: { equipe: NEVER } },
        { provide: ComercialService, useValue: { listarVendas } }
      ]
    });
    const fixture = TestBed.createComponent(ListarComponent);
    const calendario = fixture.componentInstance['calendario'];
    const formatar = calendario.format;
    let agora = new Date('2026-12-28T02:59:55Z');
    Object.defineProperty(calendario, 'format', { value: () => formatar(agora) });
    fixture.componentInstance['dia'] = formatar(agora);
    fixture.detectChanges();
    expect(listarVendas.calls.mostRecent().args.slice(0, 5)).toEqual([2, 10, '', '2026-12-27', '2026-12-27']);
    expect(fixture.nativeElement.querySelector('.search-bar')).toBeNull();
    agora = new Date('2026-12-28T03:00:25Z');
    tick(30000);
    expect(listarVendas.calls.mostRecent().args.slice(0, 5)).toEqual([1, 10, '', '2026-12-28', '2026-12-28']);
    fixture.destroy();
  }));
});

it('abre a venda pelo código e cliente e oferece lápis somente para vendas editáveis', () => {
  const lista = ['FINALIZADA', 'CANCELADA'].map((status, i) => ({
    id: i + 1, cliente_nome: 'Cliente', status, itens: [], total_geral: 10
  }));
  TestBed.configureTestingModule({imports: [ListarComponent], providers: [
    provideRouter([]),
    {provide: AtualizacoesService, useValue: {equipe: NEVER}},
    {provide: ComercialService, useValue: {listarVendas: () => of({lista, total: 2})}}
  ]});
  const fixture = TestBed.createComponent(ListarComponent);
  const navegar = spyOn(TestBed.inject(Router), 'navigate').and.resolveTo(true);
  fixture.detectChanges();
  const tabela = fixture.nativeElement as HTMLElement;
  expect(tabela.querySelectorAll('a[href="/comercial/vendas/detalhes/1"]').length).toBe(2);
  expect(tabela.querySelectorAll('a[href="/comercial/vendas/detalhes/2"]').length).toBe(2);
  expect(tabela.querySelectorAll('.actions-col button').length).toBe(1);
  tabela.querySelector<HTMLElement>('.actions-col .fa-pen')!.click();
  expect(navegar).toHaveBeenCalledWith(['/comercial/vendas/editar', 1]);
  fixture.destroy();
});
