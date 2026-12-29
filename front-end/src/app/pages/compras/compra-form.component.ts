import { CategoriaFinanceiraComponent } from '@components/categoria-financeira.component';
import { cestValido, complementoProduto, descricaoProduto } from '@models/detalhes-produto';
import { normalizarCodigos } from '@components/codigos-produto.component';
import { CabecalhoOrdenavelComponent, OrdenacaoTabela } from '../../shared/ordenacao-tabela';
import { Component,ViewChild,OnInit,OnDestroy,inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router,RouterLink } from '@angular/router';
import { MatAutocompleteModule } from '@angular/material/autocomplete';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatSelectModule } from '@angular/material/select';
import { CurrencyMaskModule } from 'ng2-currency-mask';
import { Subject,Subscription,of,switchMap,timer,catchError } from 'rxjs';
import { CompraItemComponent } from './compra-item.component';
import { CompraService } from '@services/compra.service';
import { FornecedorService } from '@services/fornecedor.service';
import { ToastService } from '@services/toast.service';
import { getHttpErrorMessage } from '@utils/http-error.util';
import { CompraItem,CompraPayload,chaveCompra,itemCompra,totalItemCompra } from '@models/compra';
import { Fornecedor } from '@models/fornecedor';
import { periodoFinanceiro } from '@models/financeiro';
@Component({selector:'app-compra-form',standalone:true,imports:[CategoriaFinanceiraComponent,CabecalhoOrdenavelComponent, CommonModule,FormsModule,RouterLink,MatAutocompleteModule,MatFormFieldModule,MatInputModule,MatButtonModule,MatCheckboxModule,MatSelectModule,CurrencyMaskModule,CompraItemComponent],templateUrl:'./compra-form.component.html',styleUrls:['./compras.css','./compra-form.component.css']})
export class CompraFormComponent implements OnInit,OnDestroy {
  readonly ordenacaoTabela1 = new OrdenacaoTabela();

  ordenarTabela1(itens: typeof this.form.itens) {
    return this.ordenacaoTabela1.ordenar(itens, {
      total: item => this.totalItem(item),
    });
  }


 private service=inject(CompraService);private fornecedor=inject(FornecedorService);private router=inject(Router);private toast=inject(ToastService);
 hoje=periodoFinanceiro().hoje;salvando=false;fornecedorTexto='';fornecedores:Fornecedor[]=[];erroFornecedor=false;private busca=new Subject<string>();private sub?:Subscription;
 form:CompraPayload={id_fornecedor:null,data_compra:this.hoje,vencimento:this.hoje,numero_documento:'',chave_operacao:chaveCompra(),desconto:0,frete:0,outras_despesas:0,observacoes:'',ja_pago:false,data_pagamento:this.hoje,forma_pagamento:'PIX',itens:[]};
 novoItem:CompraItem=itemCompra();indiceEdicao:number|null=null;
 totalItem=totalItemCompra;
 formas=['PIX','BOLETO','CARTAO_CREDITO','CARTAO_DEBITO','DINHEIRO','TRANSFERENCIA'];money={prefix:'R$ ',thousands:'.',decimal:',',align:'left' as const,allowNegative:false};
 mostrarFornecedor=(f:Fornecedor|string)=>typeof f==='string'?f:(f?.nome_fantasia||f?.razao_social||'');
 ngOnInit(){this.form.origem='MANUAL';this.sub=this.busca.pipe(switchMap(termo=>timer(250).pipe(switchMap(()=>{this.erroFornecedor=false;return this.fornecedor.listar(1,15,termo).pipe(catchError(()=>{this.erroFornecedor=true;return of({lista:[],total:0});}));})))).subscribe(r=>this.fornecedores=r.lista);this.busca.next('');}
 ngOnDestroy(){this.sub?.unsubscribe();}
 digitarFornecedor(valor:unknown){if(typeof valor!=='string')return;this.fornecedorTexto=valor;this.form.id_fornecedor=null;this.fornecedores=[];this.busca.next(valor);}
 selecionarFornecedor(f:Fornecedor){this.form.id_fornecedor=f.id!;this.fornecedorTexto=f.nome_fantasia||f.razao_social;}
 @ViewChild(CategoriaFinanceiraComponent) editorCategoria?:CategoriaFinanceiraComponent;
 @ViewChild(CompraItemComponent) editor?: CompraItemComponent;
 modeloClone: string | null = null;

 private assinatura(item: CompraItem): string {
   return JSON.stringify([
     item.nome.trim(), item.unidade_medida.trim(), item.ncm?.trim() || '',
     Number(item.quantidade), Number(item.valor_unitario), Number(item.valor_venda), Number(item.estoque_minimo),
     descricaoProduto(item.detalhes, item.descricao), item.codigo.trim(), normalizarCodigos(item.codigosAdicionais)
   ]);
 }

 adicionar(clonar = false){
  if (clonar && (this.indiceEdicao !== null || this.form.itens.length >= 199)) return;
  if(this.salvando || this.editor?.pendente)return;
  if(this.editor?.editorCodigos?.pendente){this.toast.warning('Adicione ou apague o código de barras digitado.');return;}
  if(this.editor?.detalhes?.pendente){this.toast.warning('Selecione uma opção cadastrada ou cancele a edição de categoria, marca ou fornecedor.');return;}
  const item={...this.novoItem,codigosAdicionais:normalizarCodigos(this.novoItem.codigosAdicionais)};
  if(!cestValido(item.detalhes)){this.toast.warning('Informe o CEST com 6 ou 7 dígitos ou deixe em branco.');return;}
  if(item.ncm && !/^[0-9]{8}$/.test(item.ncm)){this.toast.warning('Informe os oito dígitos do NCM ou deixe em branco.');return;}
  if(item.codigosAdicionais.some(c=>c.length>40)){this.toast.warning('Use até 40 caracteres por código.');return;}
  if(!item.nome.trim()||!item.unidade_medida.trim()||!Number.isFinite(Number(item.quantidade))||Number(item.quantidade)<=0||!Number.isFinite(Number(item.valor_unitario))||Number(item.valor_unitario)<0){this.toast.warning('Confira o nome, a unidade, a quantidade e o custo do produto.');return;}
  if (this.modeloClone && !item.id_produto && this.assinatura(item) === this.modeloClone) {
    this.toast.warning('Altere pelo menos um dado do produto antes de adicionar a cópia.');
    return;
  }
  if(this.indiceEdicao===null){if(this.form.itens.length>=200)return;this.form.itens.push({...item});}
  else this.form.itens[this.indiceEdicao]={...item};
  if (!clonar) {
    this.limparItem();
    return;
  }
  const detalhes = {...(item.id_produto ? this.editor?.produtoSelecionado?.detalhes : item.detalhes)};
  this.novoItem = {
    ...item, id_produto: undefined, codigo: '', codigosAdicionais: [], detalhes,
    descricao: item.id_produto ? complementoProduto(detalhes, item.descricao || '') : item.descricao
  };
  this.modeloClone = this.assinatura(this.novoItem);
  setTimeout(() => this.editor?.nomeProduto?.nativeElement.select());
 }
 editar(indice:number){if(this.salvando)return;this.modeloClone=null;this.indiceEdicao=indice;this.novoItem={...this.form.itens[indice]};}
 limparItem(){if(this.salvando)return;this.modeloClone=null;this.indiceEdicao=null;this.novoItem=itemCompra();}
 remover(indice:number){if(this.salvando)return;this.form.itens.splice(indice,1);if(this.indiceEdicao===indice)this.limparItem();else if(this.indiceEdicao!==null&&this.indiceEdicao>indice)this.indiceEdicao--;}
 get subtotal(){return Math.round(this.form.itens.reduce((s,i)=>s+totalItemCompra(i),0)*100)/100;}
 get total(){return Math.round((this.subtotal-Number(this.form.desconto)+Number(this.form.frete)+Number(this.form.outras_despesas))*100)/100;}
 salvar(){
  if(this.editorCategoria?.aberto)return;
  if(this.editor?.editorCodigos?.pendente){this.toast.warning('Adicione ou apague o código de barras digitado.');return;}
  if(this.salvando)return;
  if(normalizarCodigos(this.novoItem.codigosAdicionais).length||this.novoItem.nome.trim()||this.novoItem.codigo.trim()){this.toast.warning('Adicione o produto em preenchimento a lista ou limpe os campos antes de confirmar.');return;}
  if(!this.form.data_compra||!this.form.vencimento||this.form.itens.length===0){this.toast.warning('Informe as datas e pelo menos um item.');return;}
  if(this.form.itens.some(i=>!i.nome.trim()||!i.unidade_medida.trim()||!Number.isFinite(Number(i.quantidade))||Number(i.quantidade)<=0||!Number.isFinite(Number(i.valor_unitario))||Number(i.valor_unitario)<0)||this.total<=0||this.form.desconto>this.subtotal){this.toast.warning('Confira os produtos, quantidades, valores e desconto.');return;}
  if(this.form.ja_pago&&(!this.form.data_pagamento||!this.form.forma_pagamento||this.form.data_pagamento>this.hoje)){this.toast.warning('Informe a data e a forma do pagamento.');return;}
  if(this.fornecedorTexto.trim()&&!this.form.id_fornecedor){this.toast.warning('Selecione o fornecedor encontrado ou limpe o campo para registrar sem fornecedor.');return;}
  this.salvando=true;const payload=JSON.parse(JSON.stringify(this.form)) as CompraPayload;if(!payload.ja_pago){payload.data_pagamento=null;payload.forma_pagamento=null;}
  this.service.registrar(payload).subscribe({next:id=>{this.toast.success('Compra confirmada. Estoque e financeiro atualizados.');this.router.navigate(['/compras/detalhes',id]);},error:e=>{this.salvando=false;this.toast.error(getHttpErrorMessage(e,'Nao foi possivel confirmar a compra.'));}});
 }
}
