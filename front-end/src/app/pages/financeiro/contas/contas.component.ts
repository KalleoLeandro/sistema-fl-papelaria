import { PreferenciaPaginacao } from '../../../shared/preferencia-paginacao';
import { ViewChild } from '@angular/core';
import { CategoriaFinanceiraComponent } from '@components/categoria-financeira.component';
import { CabecalhoOrdenavelComponent, OrdenacaoTabela } from '../../../shared/ordenacao-tabela';
import { atualizacaoDaTela } from '@services/atualizacoes.service';
import { CommonModule } from '@angular/common';
import { Component,OnInit,inject } from '@angular/core';
import { FormsModule,ReactiveFormsModule,FormBuilder,Validators } from '@angular/forms';
import { ActivatedRoute,Router,RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { CurrencyMaskModule } from 'ng2-currency-mask';
import { FinanceiroConta,FinanceiroContas,FinanceiroDetalhe,FinanceiroTitulo,periodoFinanceiro,linkFinanceiro } from '@models/financeiro';
import { FinanceiroService } from '@services/financeiro.service';
import { FornecedorService } from '@services/fornecedor.service';
import { Fornecedor } from '@models/fornecedor';
import { ToastService } from '@services/toast.service';
import { getHttpErrorMessage } from '@utils/http-error.util';
@Component({selector:'app-financeiro-contas',standalone:true,imports:[CategoriaFinanceiraComponent,CabecalhoOrdenavelComponent, CommonModule,FormsModule,ReactiveFormsModule,RouterLink,MatButtonModule,MatFormFieldModule,MatInputModule,MatSelectModule,CurrencyMaskModule],templateUrl:'./contas.component.html',styleUrl:'../financeiro.css'})
export class ContasFinanceiroComponent implements OnInit {
 @ViewChild(CategoriaFinanceiraComponent) editorCategoria?:CategoriaFinanceiraComponent;
  readonly ordenacaoTabela1 = new OrdenacaoTabela(() => { this.filtrar(); });

  ordenarTabela1(itens: typeof this.dados.lista) {
    return this.ordenacaoTabela1.ordenar(itens, {
      situacao: item => this.status(item),
    });
  }

  readonly ordenacaoTabela2 = new OrdenacaoTabela();

  ordenarRecebimentos(itens: NonNullable<typeof this.detalhe>['pagamentos']) {
    return this.ordenacaoTabela2.ordenar(itens, {
      data: item => item.data_movimento,
      situacao: item => item.legado ? 'Legado' : 'Confirmado',
    });
  }


  ordenarTabela2(itens: NonNullable<NonNullable<typeof this.detalhe>['historico_baixas']>) {
    return this.ordenacaoTabela2.ordenar(itens, {
      data: item => item.data_pagamento,
      situacao: item => item.estornado ? 'Estornado' : 'Confirmado',
    });
  }


  private readonly acompanhar = atualizacaoDaTela();
 private service=inject(FinanceiroService);private fornecedor=inject(FornecedorService);private toast=inject(ToastService);private fb=inject(FormBuilder);private route=inject(ActivatedRoute);private router=inject(Router);
 tipo=this.route.snapshot.data['tipo'] as 'PAGAR'|'RECEBER';
 periodo=periodoFinanceiro();inicio=this.periodo.inicio;fim=this.periodo.fim;pesquisa=this.route.snapshot.queryParamMap?.get('pesquisa')||'';situacao='';page=1;
 readonly preferencia = new PreferenciaPaginacao('contas-' + this.tipo, 25);
 limit = this.preferencia.ler();

 dados:FinanceiroContas={lista:[],total:0,hoje:this.periodo.hoje,resumo:{total:0,vencidos:0,vencem_hoje:0,a_vencer:0,baixado:0}};
 categorias:Record<string,{codigo:string;nome:string}[]>={};fornecedores:Fornecedor[]=[];fornecedorPesquisa='';
 carregando=false;erro=false;processando=false;private requisicao=0;
 modal:'titulo'|'detalhe'|'baixa'|'vencimento'|'cancelar'|'estorno'|null=null;
 selecionada:FinanceiroConta|null=null;detalhe:FinanceiroDetalhe|null=null;idEdicao?:number;
 valorBaixa=0;dataBaixa=this.periodo.hoje;formaBaixa='PIX';observacoesBaixa='';novoVencimento='';motivoEstorno='';idEstorno=0;
 readonly formas=['PIX','BOLETO','CARTAO_CREDITO','CARTAO_DEBITO','DINHEIRO','TRANSFERENCIA'];
 readonly money={prefix:'R$ ',thousands:'.',decimal:',',align:'left' as const,allowNegative:false};
 form=this.fb.group({tipo:['',Validators.required],descricao:['',[Validators.required,Validators.maxLength(255)]],entidade_nome:['',[Validators.maxLength(120)]],id_fornecedor:[null as number|null],categoria:['',Validators.required],competencia:['',Validators.required],vencimento:['',Validators.required],valor:[0,[Validators.required,Validators.min(.01)]],observacoes:['',Validators.maxLength(2000)]});
 linkOrigem=linkFinanceiro;
 get titulo(){return this.tipo==='PAGAR'?'Contas a pagar':'Contas a receber';}
 get totalPages(){return Math.ceil(this.dados.total/this.limit);}
 get paginas(){const inicio=Math.max(1,Math.min(this.page-1,this.totalPages-2));return Array.from({length:Math.max(0,Math.min(3,this.totalPages))},(_,i)=>inicio+i);}
 ngOnInit(){
    const vencimento = this.route.snapshot.queryParamMap?.get('vencimento');
    if (vencimento && /^\d{4}-\d{2}-\d{2}$/.test(vencimento)) {
      this.inicio = vencimento;
      this.fim = vencimento;
    }
    this.acompanhar(['financeiro', 'compras', 'vendas', 'avulso'], () => this.carregar(), () => !this.processando && !this.modal && !this.carregando);
   this.carregar();this.service.categorias().subscribe({next:r=>this.categorias=r,error:e=>this.toast.error(getHttpErrorMessage(e,'Erro ao carregar categorias.'))});}
 carregar(){this.carregando=true;this.erro=false;const r=++this.requisicao;this.service.contas(this.tipo,this.inicio,this.fim,this.pesquisa,this.situacao,this.page,this.limit, ...this.ordenacaoTabela1.parametros).subscribe({next:d=>{if(r!==this.requisicao)return;this.dados=d;this.carregando=false;},error:e=>{if(r!==this.requisicao)return;this.carregando=false;this.erro=true;this.toast.error(getHttpErrorMessage(e,'Erro ao carregar contas.'));}});}
 filtrar(){this.page=1;this.carregar();}
 irPara(p:number){if(p<1||p>this.totalPages)return;this.page=p;this.carregar();}
 status(c:FinanceiroConta){return !c.cancelado&&c.saldo>0&&c.vencimento<this.dados.hoje?'VENCIDO':!c.cancelado&&c.saldo>0&&c.vencimento===this.dados.hoje?'VENCE HOJE':c.situacao;}
 nomeCategoria(codigo:string){return [...(this.categorias['PAGAR']||[]),...(this.categorias['RECEBER']||[])].find(c=>c.codigo===codigo)?.nome||({RECEITA_VENDAS:'Vendas de produtos e serviços',RECEITA_OS:'Ordens de serviço'} as Record<string,string>)[codigo]||codigo;}
 abrirNovo(){this.idEdicao=undefined;this.form.reset({tipo:this.tipo,descricao:'',entidade_nome:'',id_fornecedor:null,categoria:'',competencia:this.periodo.hoje,vencimento:this.periodo.hoje,valor:0,observacoes:''});this.modal='titulo';if(this.tipo==='PAGAR')this.buscarFornecedores();}
 buscarFornecedores(){this.fornecedor.listar(1,100,this.fornecedorPesquisa).subscribe({next:r=>this.fornecedores=r.lista,error:e=>this.toast.error(getHttpErrorMessage(e,'Erro ao consultar fornecedores.'))});}
 mostrar(c:FinanceiroConta){this.processando=true;this.service.detalhe(c.origem_tipo,c.origem_id).subscribe({next:r=>{this.detalhe=r;this.selecionada=r.conta;this.processando=false;this.modal='detalhe';},error:e=>{this.processando=false;this.toast.error(getHttpErrorMessage(e,'Erro ao consultar a conta.'));}});}
 editar(c:FinanceiroConta){this.processando=true;this.service.detalhe(c.origem_tipo,c.origem_id).subscribe({next:r=>{this.processando=false;this.idEdicao=c.origem_id;this.selecionada=r.conta;this.form.reset({tipo:c.tipo,descricao:c.descricao,entidade_nome:c.entidade_nome,id_fornecedor:c.id_fornecedor,categoria:c.categoria,competencia:c.competencia,vencimento:c.vencimento,valor:c.valor,observacoes:r.observacoes});this.modal='titulo';if(this.tipo==='PAGAR')this.buscarFornecedores();},error:e=>{this.processando=false;this.toast.error(getHttpErrorMessage(e,'Erro ao carregar a conta.'));}});}
 salvar(){if(this.processando || this.editorCategoria?.aberto)return;this.form.markAllAsTouched();if(this.form.invalid){this.toast.warning('Confira os campos obrigatorios e o valor.');return;}this.processando=true;const op=this.service.salvar(this.form.getRawValue() as FinanceiroTitulo,this.idEdicao);op.subscribe({next:()=>this.sucesso('Conta salva.'),error:e=>this.falha(e)});}
 abrirBaixa(c:FinanceiroConta){this.selecionada=c;this.valorBaixa=Number(c.saldo);this.dataBaixa=this.periodo.hoje;this.formaBaixa='PIX';this.observacoesBaixa='';this.modal='baixa';}
 baixar(){if(this.processando||!this.selecionada)return;if(!Number.isFinite(this.valorBaixa)||this.valorBaixa<=0||this.valorBaixa>this.selecionada.saldo){this.toast.warning('Confira o valor da baixa e o saldo disponivel.');return;}this.processando=true;this.service.baixar(this.selecionada.origem_tipo,this.selecionada.origem_id,{valor:this.valorBaixa,data_pagamento:this.dataBaixa,forma_pagamento:this.formaBaixa,observacoes:this.observacoesBaixa}).subscribe({next:()=>this.sucesso('Baixa registrada.'),error:e=>this.falha(e)});}
 abrirVencimento(c:FinanceiroConta){this.selecionada=c;this.novoVencimento=c.vencimento;this.modal='vencimento';}
 salvarVencimento(){if(this.processando||!this.selecionada||!this.novoVencimento)return;this.processando=true;this.service.vencimento(this.selecionada.origem_tipo,this.selecionada.origem_id,this.novoVencimento).subscribe({next:()=>this.sucesso('Vencimento atualizado.'),error:e=>this.falha(e)});}
 abrirCancelamento(c:FinanceiroConta){this.selecionada=c;this.modal='cancelar';}
 cancelar(){if(this.processando||!this.selecionada)return;this.processando=true;this.service.cancelar(this.selecionada.origem_id).subscribe({next:()=>this.sucesso('Conta cancelada.'),error:e=>this.falha(e)});}
 abrirEstorno(id:number){this.idEstorno=id;this.motivoEstorno='';this.modal='estorno';}
 estornar(){if(this.processando||!this.motivoEstorno.trim())return;this.processando=true;this.service.estornar(this.idEstorno,this.motivoEstorno).subscribe({next:()=>this.sucesso('Baixa estornada.'),error:e=>this.falha(e)});}
 fechar(){if(!this.processando)this.modal=null;}
 private sucesso(m:string){this.processando=false;this.modal=null;this.toast.success(m);this.carregar();}
 private falha(e:unknown){this.processando=false;this.toast.error(getHttpErrorMessage(e,'Nao foi possivel salvar a operacao.'));}
}
