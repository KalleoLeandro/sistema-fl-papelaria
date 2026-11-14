import { TestBed } from '@angular/core/testing';
import { ActivatedRoute,provideRouter } from '@angular/router';
import { Subject } from 'rxjs';
import { ContasFinanceiroComponent } from './contas.component';
import { FinanceiroService } from '@services/financeiro.service';
import { FornecedorService } from '@services/fornecedor.service';
import { ToastService } from '@services/toast.service';
describe('ContasFinanceiroComponent',()=>{
 let component:ContasFinanceiroComponent;let service:any;let toast:any;
 beforeEach(()=>{
  service=jasmine.createSpyObj('FinanceiroService',['contas','baixar','estornar']);toast=jasmine.createSpyObj('ToastService',['warning','success','error']);
  TestBed.configureTestingModule({providers:[provideRouter([]),{provide:ActivatedRoute,useValue:{snapshot:{data:{tipo:'PAGAR'}}}},{provide:FinanceiroService,useValue:service},{provide:FornecedorService,useValue:{}},{provide:ToastService,useValue:toast}]});
  component=TestBed.runInInjectionContext(()=>new ContasFinanceiroComponent());
 });
 it('ignora respostas antigas ao trocar filtros',()=>{const antiga=new Subject<any>(),nova=new Subject<any>();service.contas.and.returnValues(antiga,nova);component.carregar();component.carregar();nova.next({...component.dados,total:2});antiga.next({...component.dados,total:10});expect(component.dados.total).toBe(2);});
 it('impede baixa acima do saldo e valores invalidos',()=>{component.selecionada={saldo:10,origem_tipo:'MANUAL',origem_id:1} as any;for(const valor of [0,-1,10.01,NaN]){component.valorBaixa=valor;component.baixar();}expect(service.baixar).not.toHaveBeenCalled();expect(toast.warning).toHaveBeenCalledTimes(4);});
 it('evita baixa duplicada enquanto a primeira esta em andamento',()=>{service.baixar.and.returnValue(new Subject<void>());component.selecionada={saldo:10,origem_tipo:'MANUAL',origem_id:1} as any;component.valorBaixa=5;component.baixar();component.baixar();expect(service.baixar).toHaveBeenCalledTimes(1);});
 it('preserva o modal quando a baixa falha',()=>{const resposta=new Subject<void>();service.baixar.and.returnValue(resposta);component.selecionada={saldo:10,origem_tipo:'MANUAL',origem_id:1} as any;component.modal='baixa';component.valorBaixa=5;component.baixar();resposta.error(new Error('Falha'));expect(component.modal).toBe('baixa');expect(component.processando).toBeFalse();expect(toast.error).toHaveBeenCalled();});
 it('exige motivo para estorno',()=>{component.motivoEstorno=' ';component.estornar();expect(service.estornar).not.toHaveBeenCalled();});
});
