import { PreferenciaPaginacao } from '../../../shared/preferencia-paginacao';
import { CabecalhoOrdenavelComponent, OrdenacaoTabela } from '../../../shared/ordenacao-tabela';
import { atualizacaoDaTela } from '@services/atualizacoes.service';
import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, ActivatedRoute, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatInputModule } from '@angular/material/input';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
import { Fornecedor, ListaFornecedores } from '@models/fornecedor';
import { FornecedorService } from '@services/fornecedor.service';
import { ToastService } from '@services/toast.service';
import { getHttpErrorMessage } from '@utils/http-error.util';
@Component({selector:'app-listar-fornecedores',standalone:true,
 imports:[CabecalhoOrdenavelComponent,CommonModule,FormsModule,RouterLink,MatButtonModule,MatInputModule,MatFormFieldModule,MatSelectModule],
 templateUrl:'./listar-fornecedores.component.html',styleUrl:'./listar-fornecedores.component.css'})
export class ListarFornecedoresComponent implements OnInit {
  readonly ordenacao = new OrdenacaoTabela(() => { this.pesquisar(); });
  private readonly acompanhar = atualizacaoDaTela();
 private service = inject(FornecedorService);
 private toast = inject(ToastService);
 private route = inject(ActivatedRoute);
 private router = inject(Router);
 podeCadastrar = ['ADMIN','DEV','COMERCIAL','USER'].includes(sessionStorage.getItem('perfil') || 'USER');
 pagina: ListaFornecedores = {lista:[],total:0};
 page = Math.max(1, Number(this.route.snapshot.queryParamMap.get('page')) || 1);
 readonly preferencia = new PreferenciaPaginacao('fornecedores', 25);
 limit = this.preferencia.ler(this.route.snapshot.queryParamMap.get('limit'));

 pesquisa = this.route.snapshot.queryParamMap.get('pesquisa') || '';
 carregando = false;
 erro = false;
 private requisicao = 0;
 ngOnInit():void {
    this.acompanhar(['fornecedores'], () => this.carregar(), () => !this.carregando);
    this.carregar(); }
 get totalPages():number { return Math.ceil(this.pagina.total / this.limit); }
 get paginas():number[] { const inicio = Math.max(1, Math.min(this.page - 1, this.totalPages - 2)); return Array.from({length:Math.max(0,Math.min(3,this.totalPages))},(_,i)=>inicio+i); }
 carregar():void {
  this.carregando=true; this.erro=false;
  const requisicao=++this.requisicao;
  this.service.listar(this.page,this.limit,this.pesquisa, ...this.ordenacao.parametros).subscribe({
   next: dados => { if(requisicao!==this.requisicao)return; this.pagina=dados; this.carregando=false; },
   error: erro => { if(requisicao!==this.requisicao)return; this.carregando=false; this.erro=true; this.toast.error(getHttpErrorMessage(erro,'Erro ao listar fornecedores.')); }
  });
 }
 pesquisar():void { this.page=1; this.navegar(); }
 irPara(page:number):void { if(page<1 || page>this.totalPages)return; this.page=page;this.navegar(); }
 private navegar():void {
  this.router.navigate([],{relativeTo:this.route,queryParams:{page:this.page,limit:this.limit,pesquisa:this.pesquisa || null},replaceUrl:true});
  this.carregar();
 }
 fornecedoresOrdenados(): readonly Fornecedor[] {
   return this.ordenacao.ordenar(this.pagina.lista, {
     nome_fantasia: fornecedor => fornecedor.nome_fantasia || fornecedor.razao_social,
   });
 }
 documento(f:Fornecedor):string {
  const d=f.documento;
  if(!d)return 'Não informado';
  return f.tipo_pessoa==='j' ? d.replace(/^(.{2})(.{3})(.{3})(.{4})(.{2})$/,'$1.$2.$3/$4-$5') : d.replace(/^(\d{3})(\d{3})(\d{3})(\d{2})$/,'$1.$2.$3-$4');
 }
}
