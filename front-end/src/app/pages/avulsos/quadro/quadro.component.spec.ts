import { MatDialog } from '@angular/material/dialog';
import { HttpErrorResponse } from '@angular/common/http';
import { Router, provideRouter } from '@angular/router';
import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { Avulso } from '@models/avulso';
import { AvulsoService } from '@services/avulso.service';
import { ToastService } from '@services/toast.service';
import { QuadroComponent } from './quadro.component';
describe('Cartão da OS', () => {
 it('abre a mesma OS nos dois links e oferece o bloqueio direto', () => {
  const os = {id: 2, titulo_chamado: 'Reparo', nome_cliente: 'Cliente', status_atendimento: 2};
  TestBed.configureTestingModule({providers: [provideRouter([]),
    {provide: AvulsoService, useValue: {buscarQuadro: () => of([os])}}]});
  const fixture = TestBed.createComponent(QuadroComponent);
  fixture.detectChanges();
  const card = fixture.nativeElement.querySelector('.os-card');
  const titulo = card.querySelector('.os-card-title');
  const cliente = card.querySelector('.os-card-company');
  expect(titulo.getAttribute('href')).toBe('/ordens-servico/detalhes/2');
  expect(cliente.href).toBe(titulo.href);
  expect(parseFloat(getComputedStyle(cliente).fontSize)).toBeLessThan(parseFloat(getComputedStyle(titulo).fontSize));
  expect(card.classList.contains('cdk-drag')).toBeTrue();
  expect(card.querySelector('.os-lock').title).toBe('Bloquear');
  card.querySelector('.os-lock').click();
  expect(fixture.componentInstance.ordemParaBloquear?.id).toBe(2);
 });
});
describe('Quadro de OS', () => {
 let component:QuadroComponent;
 let service:jasmine.SpyObj<AvulsoService>;
 const ordem={id:15,nome_cliente:'Cliente',status_atendimento:3,executores:'[]',total:100} as Avulso;
 beforeEach(()=>{
  service=jasmine.createSpyObj('AvulsoService',['buscarQuadro','moverNoQuadro','buscarPorId','concluirChamadoSemCobranca']);
  service.buscarQuadro.and.returnValue(of([ordem]));service.buscarPorId.and.returnValue(of(ordem));service.moverNoQuadro.and.returnValue(of(undefined));
  TestBed.configureTestingModule({providers:[{provide:Router,useValue:{navigate:jasmine.createSpy()}},{provide:AvulsoService,useValue:service},{provide:ToastService,useValue:jasmine.createSpyObj('ToastService',['error','success'])}]});
  component=TestBed.runInInjectionContext(()=>new QuadroComponent());component.perfil='ADMIN';component.ngOnInit();
 });
 it('mostra o motivo do bloqueio ao avançar a OS', () => {
  const message = 'Aprove ou reprove o orçamento da OS antes de avançar.';
  service.moverNoQuadro.and.returnValue(throwError(() => new HttpErrorResponse({status: 409, error: {message}})));
  component.mover({...ordem, status_atendimento: 1}, 5);
  expect(TestBed.inject(ToastService).error).toHaveBeenCalledWith(message);
  expect(component.salvando).toBeFalse();
 });
 it('mantém o aviso genérico para falhas do servidor', () => {
  service.moverNoQuadro.and.returnValue(throwError(() => new HttpErrorResponse({status: 500, error: {message: 'Erro interno'}})));
  component.mover({...ordem, status_atendimento: 1}, 5);
  expect(TestBed.inject(ToastService).error).toHaveBeenCalledWith('Não foi possível alterar o status da OS. Tente novamente.');
 });
 it('finalizar apenas muda o status, sem cobrar',()=>{
  component.mover({...ordem,status_atendimento:2},3);
  expect(service.moverNoQuadro).toHaveBeenCalledWith(15,3,'');expect(TestBed.inject(Router).navigate).not.toHaveBeenCalled();
 });
 it('só abre o PDV do chamado se houver cobrança', () => {
  service.buscarPorId.and.returnValue(of({...ordem,id_chamado:9}));
  service.concluirChamadoSemCobranca.and.returnValues(of(true),of(false));
  component.mover(ordem,6);
  expect(TestBed.inject(Router).navigate).not.toHaveBeenCalled();
  component.mover(ordem,6);
  expect(TestBed.inject(Router).navigate).toHaveBeenCalledTimes(1);
 });
 it('encaminha para venda ao tentar concluir uma OS finalizada',()=>{
  component.mover(ordem,6);expect(TestBed.inject(Router).navigate).toHaveBeenCalledWith(['/comercial/pdv'],{queryParams:{origemTipo:'AVULSO',origemId:15}});expect(service.moverNoQuadro).not.toHaveBeenCalled();
 });
 it('retoma a OS cancelada para concluir somente depois de confirmar e finalizar', () => {
  const abrir = spyOn(TestBed.inject(MatDialog), 'open').and.returnValue({afterClosed: () => of(false)} as any);
  component.mover({...ordem,status_atendimento:4},6);
  expect(service.moverNoQuadro).not.toHaveBeenCalled();
  abrir.and.returnValue({afterClosed: () => of(true)} as any);
  component.mover({...ordem,status_atendimento:4},6);
  expect(service.moverNoQuadro).toHaveBeenCalledWith(15,3,'');
  expect(TestBed.inject(Router).navigate).toHaveBeenCalled();
 });
 it('impede pular finalizado e nao abre o modal',()=>{
  for(const status of [1,2,5])component.mover({...ordem,status_atendimento:status},6);
  expect(service.buscarPorId).not.toHaveBeenCalled();expect(TestBed.inject(Router).navigate).not.toHaveBeenCalled();expect(service.moverNoQuadro).not.toHaveBeenCalled();
 });
 it('USER pode finalizar e cancelar, mas nao concluir',()=>{
  component.perfil='USER';expect(component.podeMoverPara(6)).toBeFalse();
  component.mover(ordem,6);expect(service.buscarPorId).not.toHaveBeenCalled();
  component.mover({...ordem,status_atendimento:2},3);expect(service.moverNoQuadro).toHaveBeenCalledWith(15,3,'');
  component.mover(ordem,4);component.motivo='Desistencia';component.confirmar();expect(service.moverNoQuadro).toHaveBeenCalledWith(15,4,'Desistencia');
 });
 it('status alterado por outra pessoa impede abrir recebimento',()=>{
  service.buscarPorId.and.returnValue(of({...ordem,status_atendimento:2}));component.mover(ordem,6);expect(TestBed.inject(Router).navigate).not.toHaveBeenCalled();
 });
 it('classifica o prazo em horas e mantem ordens encerradas ou sem prazo neutras', () => {
  const agora = '2026-11-24T10:00:00';
  const aberta = { ...ordem, status_atendimento: 2 };
  expect(component.faixaPrazo({ ...aberta, prazo_previsto: '2026-11-26T10:00:01' }, agora)).toBe('verde');
  expect(component.faixaPrazo({ ...aberta, prazo_previsto: '2026-11-26T10:00:00' }, agora)).toBe('amarelo');
  expect(component.faixaPrazo({ ...aberta, prazo_previsto: '2026-11-25T10:00:00' }, agora)).toBe('amarelo');
  expect(component.faixaPrazo({ ...aberta, prazo_previsto: '2026-11-25T09:59:59' }, agora)).toBe('vermelho');
  expect(component.faixaPrazo({ ...aberta, prazo_previsto: '2026-11-23T10:00:00' }, agora)).toBe('vermelho');
  expect(component.faixaPrazo({ ...aberta, prazo_previsto: null }, agora)).toBeNull();
  expect(component.faixaPrazo({ ...ordem, prazo_previsto: '2026-11-23T10:00:00' }, agora)).toBeNull();
 });
});
