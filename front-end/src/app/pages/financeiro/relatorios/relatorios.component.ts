import { PreferenciaPaginacao } from '../../../shared/preferencia-paginacao';
import { MatSelectModule } from '@angular/material/select';
import { CabecalhoOrdenavelComponent, OrdenacaoTabela } from '../../../shared/ordenacao-tabela';
import { atualizacaoDaTela } from '@services/atualizacoes.service';
import { CommonModule } from '@angular/common';
import { Component,OnInit,inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute,RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { FinanceiroFluxo,FinanceiroDre,periodoFinanceiro,linkFinanceiro } from '@models/financeiro';
import { FinanceiroService } from '@services/financeiro.service';
import { ToastService } from '@services/toast.service';
import { getHttpErrorMessage } from '@utils/http-error.util';
@Component({selector:'app-financeiro-relatorios',standalone:true,imports:[MatSelectModule, CabecalhoOrdenavelComponent, CommonModule,FormsModule,RouterLink,MatButtonModule,MatFormFieldModule,MatInputModule],templateUrl:'./relatorios.component.html',styleUrl:'../financeiro.css'})
export class RelatoriosFinanceiroComponent implements OnInit {
  readonly ordenacaoTabela1 = new OrdenacaoTabela();
  readonly ordenacaoTabela2 = new OrdenacaoTabela(() => { this.filtrar(); });

  ordenarTabela2(itens: NonNullable<typeof this.fluxo>['movimentos']) {
    return this.ordenacaoTabela2.ordenar(itens, {
      valor: item => item.tipo === 'PAGAR' ? -item.valor : item.valor,
    });
  }

  readonly ordenacaoTabela3 = new OrdenacaoTabela();

  private readonly acompanhar = atualizacaoDaTela();
 private service=inject(FinanceiroService);private toast=inject(ToastService);private route=inject(ActivatedRoute);
 modo=this.route.snapshot.data['modo'] as 'fluxo'|'dre';periodo=periodoFinanceiro();inicio=this.periodo.inicio;fim=this.periodo.fim;
 carregando=false;erro=false;fluxo:FinanceiroFluxo|null=null;dre:FinanceiroDre|null=null;aba:'diario'|'movimentos'='diario';page=1;
 readonly preferencia = new PreferenciaPaginacao('relatorios', 25);
 limit = this.preferencia.ler();
 private requisicao=0;
 linkOrigem=linkFinanceiro;
 get titulo(){return this.modo==='dre'?'DRE gerencial':'Fluxo de caixa';}
 ngOnInit(){
    this.acompanhar(['financeiro', 'compras', 'vendas', 'avulso'], () => this.carregar(), () => !this.carregando);
   this.carregar();}
 filtrar(){this.page=1;this.carregar();}
 carregar(){this.carregando=true;this.erro=false;const req=++this.requisicao;
  if(this.modo==='dre')this.service.dre(this.inicio,this.fim).subscribe({next:d=>{if(req!==this.requisicao)return;this.dre=d;this.carregando=false;},error:e=>this.falha(e,req)});
  else this.service.fluxo(this.inicio,this.fim,this.page,this.limit, ...this.ordenacaoTabela2.parametros).subscribe({next:d=>{if(req!==this.requisicao)return;this.fluxo=d;this.carregando=false;},error:e=>this.falha(e,req)});
 }
 private falha(e:unknown,req:number){if(req!==this.requisicao)return;this.carregando=false;this.erro=true;this.toast.error(getHttpErrorMessage(e,'Erro ao carregar o relatorio.'));}
 irPara(p:number){if(p<1||!this.fluxo||p>Math.ceil(this.fluxo.total/this.limit))return;this.page=p;this.carregar();}
}
