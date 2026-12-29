import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';

import { ListarClientesComponent } from './listar-clientes.component';
import { EmpresasService } from '@services/empresas.service';
import { LoginService } from '@services/login.service';
import { ToastService } from '@services/toast.service';

describe('ListarClientesComponent', () => {
  let component: ListarClientesComponent;
  let fixture: ComponentFixture<ListarClientesComponent>;
  let empresaService: jasmine.SpyObj<EmpresasService>;
  let loginService: jasmine.SpyObj<LoginService>;
  let toastService: jasmine.SpyObj<ToastService>;
  let router: Router;

  beforeEach(async () => {
    empresaService = jasmine.createSpyObj<EmpresasService>('EmpresasService', [
      'buscarEmpresasPorPagina',
      'buscarEmpresasPorPaginaENome',
      'excluirEmpresa'
    ]);
    loginService = jasmine.createSpyObj<LoginService>('LoginService', ['getPerfil']);
    toastService = jasmine.createSpyObj<ToastService>('ToastService', ['success', 'error']);

    loginService.getPerfil.and.returnValue(of({ role: 'ADMIN' } as any));
    empresaService.buscarEmpresasPorPagina.and.returnValue(of({ lista: [{ id: 1 }], total: 20 } as any));
    empresaService.buscarEmpresasPorPaginaENome.and.returnValue(of({ lista: [{ id: 2 }], total: 10 } as any));
    empresaService.excluirEmpresa.and.returnValue(of({} as any));

    await TestBed.configureTestingModule({
      imports: [ListarClientesComponent],
      providers: [
        provideRouter([]),
        { provide: EmpresasService, useValue: empresaService },
        { provide: LoginService, useValue: loginService },
        { provide: ToastService, useValue: toastService },
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: {
              queryParamMap: {
                get: (key: string) => key === 'page' ? '3' : '10'
              }
            }
          }
        }
      ]
    })
    .compileComponents();

    fixture = TestBed.createComponent(ListarClientesComponent);
    component = fixture.componentInstance;
    router = TestBed.inject(Router);
    spyOn(router, 'navigate').and.resolveTo(true);
    fixture.detectChanges();
  });

  it('ordena pelo código antes da paginação, inclusive na pesquisa', () => {
    const botao = fixture.nativeElement.querySelector('[ordenarPor="id"] button');
    expect(fixture.nativeElement.querySelector('.client-code').textContent.trim()).toBe('000001');
    botao.click();
    expect(empresaService.buscarEmpresasPorPagina).toHaveBeenCalledWith(1, 10, 'id');
    component.dadosPesquisa = 'Acme';
    botao.click();
    expect(empresaService.buscarEmpresasPorPaginaENome).toHaveBeenCalledWith(1, 10, 'Acme', '-id');
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('carrega uma pagina e limita o indice ao total disponivel', () => {
    expect(component.paginaAtual).toBe(2);
    expect(component.limit).toBe(10);
    expect(component.pagina().lista.length).toBe(1);
    expect(loginService.getPerfil).toHaveBeenCalled();
  });

  it('calcula derivacoes de navegacao', () => {
    component.paginaAtual = 3;
    component.totalPages = 5;

    expect(component.podeVoltar).toBeTrue();
    expect(component.podeAvancar).toBeTrue();
    expect(component.paginasVisiveis).toEqual([1, 2, 3, 4, 5]);
    expect(component.rotuloPagina(3)).toBe('3');
  });

  it('troca paginas e atualiza query params', () => {
    spyOn<any>(component, 'carregarPagina');
    spyOn<any>(component, 'rolarParaTopo');
    component.totalPages = 5;
    component.paginaAtual = 3;

    component.paginaAnterior();
    component.proximaPagina();
    component.irParaPagina(4);

    expect(router.navigate).toHaveBeenCalled();
    expect((component as any).carregarPagina).toHaveBeenCalledTimes(3);
    expect((component as any).rolarParaTopo).toHaveBeenCalledTimes(3);
  });

  it('evita pagina vazia final', () => {
    component.totalPages = 4;

    expect(component['ajustarPaginaAoTotal'](9)).toBe(4);
  });

  it('altera entre busca simples e por nome', () => {
    component.dadosPesquisa = undefined;
    component['buscarPagina'](1).subscribe();
    expect(empresaService.buscarEmpresasPorPagina).toHaveBeenCalledWith(1, component.limit);

    component.dadosPesquisa = 'Acme';
    component['buscarPagina'](1).subscribe();
    expect(empresaService.buscarEmpresasPorPaginaENome).toHaveBeenCalledWith(1, component.limit, 'Acme');
  });

  it('abre cadastro e edicao', () => {
    component.cadastrarNovo();
    component.alterarCliente(4);

    expect(router.navigate).toHaveBeenCalledWith(['/clientes/cadastrar']);
    expect(router.navigate).toHaveBeenCalledWith(['/clientes/cadastrar/4']);
  });

  it('exclui empresa com sucesso', () => {
    spyOn(component as any, 'carregarPagina');
    component.id = 9;

    component.excluirEmpresa();

    expect(toastService.success).toHaveBeenCalled();
    expect((component as any).carregarPagina).toHaveBeenCalledWith(component.paginaAtual);
  });

  it('trata erro ao excluir empresa', () => {
    empresaService.excluirEmpresa.and.returnValue(throwError(() => ({ error: { message: 'falhou' } })));
    component.id = 9;

    component.excluirEmpresa();

    expect(toastService.error).toHaveBeenCalledWith('falhou');
  });
});
