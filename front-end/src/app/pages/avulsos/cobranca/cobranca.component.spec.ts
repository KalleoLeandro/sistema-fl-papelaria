import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { Avulso } from '@models/avulso';
import { AvulsoService } from '@services/avulso.service';
import { ToastService } from '@services/toast.service';
import { CobrancaComponent } from './cobranca.component';
describe('Recebimento ao concluir OS',()=>{
 let c:CobrancaComponent;let service:jasmine.SpyObj<AvulsoService>;
 beforeEach(()=>{
  service=jasmine.createSpyObj('AvulsoService',['concluir']);service.concluir.and.returnValue(of(undefined));
  TestBed.configureTestingModule({providers:[{provide:AvulsoService,useValue:service},{provide:ToastService,useValue:jasmine.createSpyObj('ToastService',['warning','error'])}]});
  c=TestBed.runInInjectionContext(()=>new CobrancaComponent());c.avulso={id:15,total:100,status_atendimento:3,pagamentos:[]} as unknown as Avulso;c.ngOnChanges();
 });
 it('registra dinheiro unico com troco no mesmo endpoint da conclusao',()=>{
  c.pagamentosEdicao=[{forma_pagamento:'DINHEIRO',valor_informado:120}];c.confirmarRecebimento();
  expect(c.trocoPagamento).toBe(20);expect(service.concluir).toHaveBeenCalledWith(15,100,[{forma_pagamento:'DINHEIRO',valor_pago:120,data_pagamento:undefined}],0,'');
 });
 it('aceita varias formas e calcula troco somente em dinheiro',()=>{
  c.pagamentosEdicao=[{forma_pagamento:'PIX',valor_informado:70},{forma_pagamento:'DINHEIRO',valor_informado:50}];c.confirmarRecebimento();
  expect(c.trocoPagamento).toBe(20);expect(service.concluir).toHaveBeenCalled();
 });
 it('bloqueia saldo insuficiente, valor negativo e troco sem dinheiro',()=>{
  for(const valor of [90,-10,120]){c.pagamentosEdicao=[{forma_pagamento:'PIX',valor_informado:valor}];c.confirmarRecebimento();}
  expect(service.concluir).not.toHaveBeenCalled();
 });
 it('cancelar nao envia pagamentos nem conclui',()=>{
  const fechar=spyOn(c.fechar,'emit');c.cancelar();expect(fechar).toHaveBeenCalled();expect(service.concluir).not.toHaveBeenCalled();
 });
 it('erro do servidor mantem modal aberto e permite corrigir',()=>{
  service.concluir.and.returnValue(throwError(()=>new Error('Falha')));const confirmar=spyOn(c.confirmado,'emit');
  c.confirmarRecebimento();expect(c.salvando).toBeFalse();expect(confirmar).not.toHaveBeenCalled();expect(c.pagamentosEdicao.length).toBe(5);
 });
 it('permite confirmar OS gratuita sem criar pagamento ficticio',()=>{
  c.avulso={...c.avulso,total:0};c.ngOnChanges();c.confirmarRecebimento();expect(service.concluir).toHaveBeenCalledWith(15,0,[],0,'');
 });
 it('desconto reduz o valor devido e e persistido com observacoes',()=>{
  c.descontoFinanceiro=10;c.observacoes='Observacao do pagamento';
  c.pagamentosEdicao=[{forma_pagamento:'PIX',valor_informado:90}];c.confirmarRecebimento();
  expect(c.totalAvulso).toBe(90);expect(c.saldoPagamento).toBe(0);
  expect(service.concluir).toHaveBeenCalledWith(15,100,[{forma_pagamento:'PIX',valor_pago:90,data_pagamento:undefined}],10,'Observacao do pagamento');
 });
 it('inicia os cinco campos fixos do formato de venda',()=>{
  expect(c.pagamentosEdicao.map(p=>p.forma_pagamento)).toEqual(['PIX','BOLETO','CARTAO_CREDITO','CARTAO_DEBITO','DINHEIRO']);
 });
 it('rejeita desconto superior ao total',()=>{
  c.descontoFinanceiro=101;c.confirmarRecebimento();expect(service.concluir).not.toHaveBeenCalled();
 });
});
