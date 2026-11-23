import { Router } from '@angular/router';
import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { Avulso } from '@models/avulso';
import { AvulsoService } from '@services/avulso.service';
import { ToastService } from '@services/toast.service';
import { QuadroComponent } from './quadro.component';
describe('Quadro de OS', () => {
 let component:QuadroComponent;
 let service:jasmine.SpyObj<AvulsoService>;
 const ordem={id:15,nome_cliente:'Cliente',status_atendimento:3,executores:'[]',total:100} as Avulso;
 beforeEach(()=>{
  service=jasmine.createSpyObj('AvulsoService',['buscarQuadro','moverNoQuadro','buscarPorId']);
  service.buscarQuadro.and.returnValue(of([ordem]));service.buscarPorId.and.returnValue(of(ordem));service.moverNoQuadro.and.returnValue(of(undefined));
  TestBed.configureTestingModule({providers:[{provide:Router,useValue:{navigate:jasmine.createSpy()}},{provide:AvulsoService,useValue:service},{provide:ToastService,useValue:jasmine.createSpyObj('ToastService',['error','success'])}]});
  component=TestBed.runInInjectionContext(()=>new QuadroComponent());component.perfil='ADMIN';component.ngOnInit();
 });
 it('finalizar apenas muda o status, sem cobrar',()=>{
  component.mover({...ordem,status_atendimento:2},3);
  expect(service.moverNoQuadro).toHaveBeenCalledWith(15,3,'');expect(TestBed.inject(Router).navigate).not.toHaveBeenCalled();
 });
 it('encaminha para venda ao tentar concluir uma OS finalizada',()=>{
  component.mover(ordem,6);expect(TestBed.inject(Router).navigate).toHaveBeenCalledWith(['/comercial/pdv'],{queryParams:{origemTipo:'AVULSO',origemId:15}});expect(service.moverNoQuadro).not.toHaveBeenCalled();
 });
 it('impede pular finalizado e nao abre o modal',()=>{
  for(const status of [1,2,4,5])component.mover({...ordem,status_atendimento:status},6);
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
 it('indica atraso de entrega somente para OS aberta, sem bloqueio e com prazo vencido', () => {
  const vencida = { ...ordem, status_atendimento: 2, prazo_previsto: '2020-01-01T10:00:00' };
  for (const status of [1, 2, 5]) {
   expect(component.entregaAtrasada({ ...vencida, status_atendimento: status })).toBeTrue();
  }
  for (const status of [3, 4, 6]) {
   expect(component.entregaAtrasada({ ...vencida, status_atendimento: status })).toBeFalse();
  }
  expect(component.entregaAtrasada({ ...vencida, motivo_bloqueio: 'Aguardando material' })).toBeFalse();
  expect(component.entregaAtrasada({ ...vencida, prazo_previsto: null })).toBeFalse();
  expect(component.entregaAtrasada({ ...vencida, prazo_previsto: '2099-01-01T10:00:00' })).toBeFalse();
 });
});
