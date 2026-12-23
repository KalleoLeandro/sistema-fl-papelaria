import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap } from '@angular/router';
import { of } from 'rxjs';
import { NavigationHistoryService } from '@services/navigation-history.service';
import { ServicoComercialService } from '@services/servico-comercial.service';
import { ToastService } from '@services/toast.service';
import { CadastrarComponent } from './cadastrar.component';

describe('Código do serviço', () => {
  function abrir(codigo?: string) {
    const api = {
      buscarPorCodigo: jasmine.createSpy().and.returnValue(of({
        codigo, nome: 'Cópia', descricao: '', valor_padrao: 2, ativo: true
      })),
      cadastrar: jasmine.createSpy().and.returnValue(of(null)),
      atualizar: jasmine.createSpy().and.returnValue(of(null))
    };
    TestBed.configureTestingModule({ providers: [
      { provide: ActivatedRoute, useValue: { snapshot: { paramMap: convertToParamMap(codigo ? { codigo } : {}) } } },
      { provide: Router, useValue: { navigate: jasmine.createSpy() } },
      { provide: NavigationHistoryService, useValue: {} },
      { provide: ToastService, useValue: { success: jasmine.createSpy() } },
      { provide: ServicoComercialService, useValue: api }
    ] });
    const tela = TestBed.runInInjectionContext(() => new CadastrarComponent());
    tela.ngOnInit();
    return { tela, api };
  }

  it('deixa o banco gerar o código no cadastro', () => {
    const { tela, api } = abrir();
    tela.form.nome = 'Impressão';
    tela.salvar();
    const payload = api.cadastrar.calls.mostRecent().args[0];
    expect(payload.codigo).toBeUndefined();
    expect(payload.id).toBeUndefined();
  });

  it('edita usando somente o código da rota', () => {
    const { tela, api } = abrir('000452');
    expect(api.buscarPorCodigo).toHaveBeenCalledWith(452);
    tela.form.valor_padrao = 5;
    tela.salvar();
    const payload = api.atualizar.calls.mostRecent().args[0];
    expect(payload.codigo).toBe(452);
    expect(payload.valor_padrao).toBe(5);
    expect(payload.id).toBeUndefined();
  });
});
