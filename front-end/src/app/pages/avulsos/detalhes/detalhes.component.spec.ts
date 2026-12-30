import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter,Router } from '@angular/router';

import { DetalhesComponent } from './detalhes.component';

describe('DetalhesComponent', () => {
  let component: DetalhesComponent;
  let fixture: ComponentFixture<DetalhesComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [DetalhesComponent],
      providers: [provideHttpClient(), provideRouter([])]
    })
    .compileComponents();

    fixture = TestBed.createComponent(DetalhesComponent);
    component = fixture.componentInstance;
    spyOn(TestBed.inject(Router),'navigate').and.resolveTo(true);
    fixture.detectChanges();
  });

  it('nao abre modal de pagamento sem tentativa de concluir', () => {
    const elemento = fixture.nativeElement as HTMLElement;
    expect(elemento.textContent).not.toContain('Mudar Status');
    expect(elemento.textContent).not.toContain('Salvar Status');
    expect(elemento.querySelector('#modalMotivoCancelamento')).toBeNull();
    expect(elemento.querySelector('#modalCobrancaFinalizacao')).toBeNull();
    expect(elemento.querySelector('.details-actions select')).toBeNull();
  });

  it('bloqueia o laudo sem venda finalizada e mantém a entrada disponível', () => {
    component.avulso = {id: 15, status_atendimento: 6, data_entrada: '2026-12-29T10:00:00'} as any;
    const exportar = spyOn(component['pdfExportService'], 'exportarComercial').and.resolveTo();
    spyOn(component['toastService'], 'warning');
    for (const venda of [null, {id: 1, status: 'RASCUNHO'}, {id: 1, status: 'CANCELADA'}, {status: 'FINALIZADA'}]) {
      component.vendaVinculada = venda as any;
      component.exportarPdf('saida');
    }
    expect(exportar).not.toHaveBeenCalled();
    component.exportarPdf('entrada');
    expect(exportar).toHaveBeenCalled();
  });

  it('libera OS gratuita finalizada ou concluída sem importar itens de preparação', () => {
    const exportar = spyOn(component['pdfExportService'], 'exportarComercial').and.resolveTo();
    component.avulso = {id: 15, status_atendimento: 2, total: 0, data_entrada: '2026-12-29T10:00:00'} as any;
    expect(component.podeImprimirLaudo).toBeFalse();
    component.avulso!.status_atendimento = 3;
    expect(component.podeImprimirLaudo).toBeTrue();
    component.vendaVinculada = {status: 'RASCUNHO', total_geral: 50} as any;
    expect(component.podeImprimirLaudo).toBeFalse();
    component.avulso!.status_atendimento = 6;
    component.vendaVinculada = {status: 'FINALIZADA', total_geral: 0, itens: [{descricao: 'Rascunho'}]} as any;
    component.exportarPdf('saida');
    const pdf = exportar.calls.mostRecent().args[1];
    expect(pdf.itens).toEqual([]);
    expect(pdf.total).toBe(0);
  });

  it('imprime apenas os valores e itens da venda finalizada', () => {
    component.avulso = {id: 15, data_entrada: '2026-12-29T10:00:00', total: 900, valor_deslocamento: 30} as any;
    const itens = [{descricao: 'Serviço vendido', quantidade: 1, valor_unitario: 80}];
    component.vendaVinculada = {id: 8, status: 'FINALIZADA', itens, total_geral: 75, total_desconto: 5} as any;
    const exportar = spyOn(component['pdfExportService'], 'exportarComercial').and.resolveTo();
    component.exportarPdf('saida');
    const pdf = exportar.calls.mostRecent().args[1];
    expect(pdf.itens).toEqual(itens);
    expect(pdf.total).toBe(75);
    expect(pdf.desconto).toBe(5);
    expect(pdf.ordem?.deslocamento).toBeUndefined();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
  it('abre venda apenas ao tentar Concluido a partir de Finalizado', () => {
    component.avulso = {id:15,status_atendimento:3,total:100} as any;
    component.perfil='ADMIN'; component.mudarStatus(6);
    expect(TestBed.inject(Router).navigate).toHaveBeenCalled();
    expect(component.avulso!.status_atendimento).toBe(3);
  });
  it('nao permite pular Finalizado nem permite USER concluir', () => {
    component.avulso = {id:15,status_atendimento:2,total:100} as any;
    component.perfil='ADMIN';component.mudarStatus(6);expect(TestBed.inject(Router).navigate).not.toHaveBeenCalled();
    component.avulso!.status_atendimento=3;component.perfil='USER';component.mudarStatus(6);expect(TestBed.inject(Router).navigate).not.toHaveBeenCalled();
  });
});
