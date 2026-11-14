import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { CommonModule } from '@angular/common';
import { Component, Input, Output, EventEmitter, OnChanges, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CurrencyMaskModule } from 'ng2-currency-mask';
import { Avulso } from '@models/avulso';
import { AvulsoService } from '@services/avulso.service';
import { ToastService } from '@services/toast.service';
import { getHttpErrorMessage } from '@utils/http-error.util';
interface PagamentoEdicao { forma_pagamento: string; valor_informado: number; data_pagamento?: string; }
@Component({selector:'app-cobranca-ordem',standalone:true,imports:[CommonModule,FormsModule,CurrencyMaskModule,MatFormFieldModule,MatInputModule],templateUrl:'./cobranca.component.html',
 styleUrl:'./cobranca.component.css', styles:[`.cobranca-overlay{position:fixed;inset:0;background:#0f172a70;z-index:1100;display:grid;place-items:center;padding:20px}.cobranca-dialog{background:white;border-radius:12px;width:min(100%,800px);max-height:90vh;overflow:auto}.modal-header,.modal-body,.modal-footer{padding:20px}`]})
export class CobrancaComponent implements OnChanges {
 @Input({required:true}) avulso!: Avulso;
 @Output() confirmado = new EventEmitter<void>();
 @Output() fechar = new EventEmitter<void>();
 private service=inject(AvulsoService);
 private toast=inject(ToastService);
 salvando=false;
 descontoFinanceiro=0;
 observacoes='';
 readonly moneyMaskOptions={prefix:'R$ ',thousands:'.',decimal:',',align:'left' as const,allowNegative:false};
 pagamentosEdicao:PagamentoEdicao[]=[];
 readonly formasPagamentoDisponiveis=['PIX','BOLETO','CARTAO_CREDITO','CARTAO_DEBITO','DINHEIRO'];
 ngOnChanges():void {
  this.descontoFinanceiro=Number(this.avulso.desconto_recebimento || 0);
  this.observacoes=this.avulso.observacoes_recebimento || '';
  this.pagamentosEdicao=this.formasPagamentoDisponiveis.map(forma=>({forma_pagamento:forma,valor_informado:0}));
  for(const p of this.avulso.pagamentos || []) {
   const forma=p.forma_pagamento==='CARTAO' ? 'CARTAO_CREDITO' : p.forma_pagamento;
   const row=this.pagamentosEdicao.find(item=>item.forma_pagamento===forma);
   if(row)row.valor_informado+=Number(p.valor_pago || 0)+Number(p.troco || 0);
  }
  if(!(this.avulso.pagamentos || []).length)this.pagamentosEdicao[0].valor_informado=this.totalAvulso;

 }
 get totalAvulso():number { return Math.max(0,Math.round((Number(this.avulso?.total || 0)-Number(this.descontoFinanceiro || 0))*100)/100); }
 get totalPagoInformado():number { return this.pagamentosEdicao.reduce((sum,p)=>sum+Math.round(Number(p.valor_informado || 0)*100),0)/100; }
 get trocoPagamento():number { return Math.max(Math.round((this.totalPagoInformado-this.totalAvulso)*100),0)/100; }
 get saldoPagamento():number { return Math.max(Math.round((this.totalAvulso-this.totalPagoInformado)*100),0)/100; }
 cancelar():void { if(!this.salvando) this.fechar.emit(); }
 confirmarRecebimento():void {
  if(this.salvando || !this.avulso) return;
  if(!Number.isFinite(Number(this.descontoFinanceiro)) || this.descontoFinanceiro<0 || this.descontoFinanceiro>Number(this.avulso.total)) {
   this.toast.warning('O desconto deve estar entre zero e o total da OS.');return;
  }
  if(this.pagamentosEdicao.some(p=>!this.formasPagamentoDisponiveis.includes(p.forma_pagamento)||!Number.isFinite(Number(p.valor_informado))||Number(p.valor_informado)<0)) {
   this.toast.warning('Informe formas e valores de pagamento validos.');return;
  }
  if(this.saldoPagamento>0) {this.toast.warning('Os pagamentos ainda nao cobrem o total da OS.');return;}
  const dinheiro=this.pagamentosEdicao.filter(p=>p.forma_pagamento==='DINHEIRO').reduce((sum,p)=>sum+Math.round(Number(p.valor_informado)*100),0);
  if(Math.round(this.trocoPagamento*100)>dinheiro) {this.toast.warning('O troco deve sair exclusivamente do dinheiro recebido.');return;}
  this.salvando=true;
  this.service.concluir(this.avulso.id,Number(this.avulso.total),this.pagamentosEdicao.filter(p=>Number(p.valor_informado)>0).map(p=>({
   forma_pagamento:p.forma_pagamento,valor_pago:Number(p.valor_informado),data_pagamento:p.data_pagamento
  })), Number(this.descontoFinanceiro || 0), this.observacoes).subscribe({
   next:()=>{this.salvando=false;this.confirmado.emit();},
   error:erro=>{this.salvando=false;this.toast.error(getHttpErrorMessage(erro,'Nao foi possivel confirmar o pagamento. Confira a OS antes de tentar novamente.'));}
  });
 }
 formaPagamentoLabel(forma:string):string {return ({PIX:'PIX',BOLETO:'Boleto',CARTAO_CREDITO:'Cartao de credito',CARTAO_DEBITO:'Cartao de debito',DINHEIRO:'Dinheiro'} as Record<string,string>)[forma] || forma;}
}
