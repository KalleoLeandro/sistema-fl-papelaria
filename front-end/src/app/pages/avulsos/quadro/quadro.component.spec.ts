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
  TestBed.configureTestingModule({providers:[{provide:AvulsoService,useValue:service},{provide:ToastService,useValue:jasmine.createSpyObj('ToastService',['error','success'])}]});
  component=TestBed.runInInjectionContext(()=>new QuadroComponent());component.perfil='ADMIN';component.ngOnInit();
 });
 it('finalizar apenas muda o status, sem cobrar',()=>{
  component.mover({...ordem,status_atendimento:2},3);
  expect(service.moverNoQuadro).toHaveBeenCalledWith(15,3,'');expect(component.cobranca).toBeNull();
 });
 it('so abre recebimento ao concluir uma OS finalizada',()=>{
  component.mover(ordem,6);expect(component.cobranca).toEqual(ordem);expect(service.moverNoQuadro).not.toHaveBeenCalled();
 });
 it('cancelar recebimento mantem a OS finalizada sem alterar pagamentos',()=>{
  component.mover(ordem,6);component.cancelarRecebimento();
  expect(component.cobranca).toBeNull();expect(component.ordens[0].status_atendimento).toBe(3);expect(service.moverNoQuadro).not.toHaveBeenCalled();
 });
 it('confirmacao de recebimento atualiza o quadro sem enviar outra mudanca de status',()=>{
  component.mover(ordem,6);component.conclusaoConfirmada();expect(service.moverNoQuadro).not.toHaveBeenCalled();expect(component.cobranca).toBeNull();
 });
 it('impede pular finalizado e nao abre o modal',()=>{
  for(const status of [1,2,4,5])component.mover({...ordem,status_atendimento:status},6);
  expect(service.buscarPorId).not.toHaveBeenCalled();expect(component.cobranca).toBeNull();expect(service.moverNoQuadro).not.toHaveBeenCalled();
 });
 it('USER pode finalizar e cancelar, mas nao concluir',()=>{
  component.perfil='USER';expect(component.podeMoverPara(6)).toBeFalse();
  component.mover(ordem,6);expect(service.buscarPorId).not.toHaveBeenCalled();
  component.mover({...ordem,status_atendimento:2},3);expect(service.moverNoQuadro).toHaveBeenCalledWith(15,3,'');
  component.mover(ordem,4);component.motivo='Desistencia';component.confirmar();expect(service.moverNoQuadro).toHaveBeenCalledWith(15,4,'Desistencia');
 });
 it('status alterado por outra pessoa impede abrir recebimento',()=>{
  service.buscarPorId.and.returnValue(of({...ordem,status_atendimento:2}));component.mover(ordem,6);expect(component.cobranca).toBeNull();
 });
});
