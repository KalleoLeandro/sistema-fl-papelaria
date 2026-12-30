import { PreferenciaPaginacao } from '../../shared/preferencia-paginacao';
import { MatSelectModule } from '@angular/material/select';
import { CodigoInternoPipe } from '@utils/codigo';
import { CabecalhoOrdenavelComponent, OrdenacaoTabela } from '../../shared/ordenacao-tabela';
import { atualizacaoDaTela } from '@services/atualizacoes.service';
import { Component,OnInit,inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute,RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { CompraService } from '@services/compra.service';
import { ToastService } from '@services/toast.service';
import { Compra,CompraDetalhe } from '@models/compra';
import { getHttpErrorMessage } from '@utils/http-error.util';
@Component({selector:'app-compras',standalone:true,imports:[MatSelectModule, CodigoInternoPipe, CabecalhoOrdenavelComponent, CommonModule,FormsModule,RouterLink,MatButtonModule,MatFormFieldModule,MatInputModule],templateUrl:'./compras.component.html',styleUrl:'./compras.css'})
export class ComprasComponent implements OnInit {
  readonly ordenacaoTabela1 = new OrdenacaoTabela(() => { this.filtrar(); });

  ordenarTabela1(itens: typeof this.compras) {
    return this.ordenacaoTabela1.ordenar(itens, {
      status: item => this.situacao(item),
    });
  }

  readonly ordenacaoTabela2 = new OrdenacaoTabela();

  private readonly acompanhar = atualizacaoDaTela();
 private service=inject(CompraService);private route=inject(ActivatedRoute);private toast=inject(ToastService);
 id=Number(this.route.snapshot.paramMap.get('id'))||null;compras:Compra[]=[];detalhe:CompraDetalhe|null=null;page=1;
 readonly preferencia = new PreferenciaPaginacao('compras', 25);
 limit = this.preferencia.ler();
 total=0;pesquisa='';inicio='';fim='';carregando=false;erro=false;cancelando=false;motivo='';confirmando=false;private req=0;
 ngOnInit(){
    this.acompanhar(['compras'], () => this.carregar(), () => !this.confirmando && !this.cancelando && !this.carregando);
   this.carregar();}
 carregar(){const req=++this.req;this.carregando=true;this.erro=false;if(this.id){this.service.detalhe(this.id).subscribe({next:d=>{this.detalhe=d;this.carregando=false;},error:e=>this.falha(e)});}else{this.service.listar(this.page,this.limit,this.pesquisa,this.inicio,this.fim, ...this.ordenacaoTabela1.parametros).subscribe({next:r=>{if(req!==this.req)return;this.compras=r.lista;this.total=r.total;this.carregando=false;},error:e=>{if(req===this.req)this.falha(e);}});}}
 filtrar(){this.page=1;this.carregar();}
 pagina(p:number){if(p<1||p>Math.ceil(this.total/this.limit))return;this.page=p;this.carregar();}
 cancelar(){if(this.confirmando||!this.id||!this.motivo.trim())return;this.confirmando=true;this.service.cancelar(this.id,this.motivo.trim()).subscribe({next:()=>{this.confirmando=false;this.cancelando=false;this.toast.success('Compra cancelada. Entrada de estoque e conta estornadas.');this.carregar();},error:e=>{this.confirmando=false;this.toast.error(getHttpErrorMessage(e,'Nao foi possivel cancelar a compra.'));}});}
 saldo(c:Compra){return Math.max(0,Number(c.total)-Number(c.valor_pago));}
 situacao(c:Compra){return c.status==='CANCELADA'?'Cancelada':this.saldo(c)===0?'Paga':Number(c.valor_pago)>0?'Parcial':'A pagar';}
 private falha(e:unknown){this.carregando=false;this.erro=true;this.toast.error(getHttpErrorMessage(e,'Erro ao consultar compras.'));}
}
