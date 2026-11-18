import { Component,Input,OnInit,OnDestroy,OnChanges,SimpleChanges,inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MatAutocompleteModule } from '@angular/material/autocomplete';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { CurrencyMaskModule } from 'ng2-currency-mask';
import { Subject,Subscription,of,timer,switchMap,catchError } from 'rxjs';
import { CompraService } from '@services/compra.service';
import { CompraItem,totalItemCompra } from '@models/compra';
import { Produto } from '@models/produto';
@Component({selector:'app-compra-item',standalone:true,imports:[CommonModule,FormsModule,MatAutocompleteModule,MatFormFieldModule,MatInputModule,MatButtonModule,CurrencyMaskModule],templateUrl:'./compra-item.component.html',styleUrl:'./compras.css'})
export class CompraItemComponent implements OnInit,OnDestroy,OnChanges {
 @Input({required:true}) item!:CompraItem;@Input() bloqueado=false;

 private service=inject(CompraService);private busca=new Subject<{campo:'codigo'|'nome';termo:string}>();private sub?:Subscription;
 resultados:Produto[]=[];campo:'codigo'|'nome'='codigo';pesquisando=false;erroBusca=false;
 money={prefix:'R$ ',thousands:'.',decimal:',',align:'left' as const,allowNegative:false};
 mostrarCodigo=(p:Produto|string)=>typeof p==='string'?p:p?.codigo||'';
 mostrarNome=(p:Produto|string)=>typeof p==='string'?p:p?.nome||'';
 ngOnInit(){this.sub=this.busca.pipe(switchMap(q=>timer(250).pipe(switchMap(()=>{this.campo=q.campo;if(!q.termo.trim()){this.pesquisando=false;return of([]);}this.pesquisando=true;this.erroBusca=false;return this.service.produtos(q.campo,q.termo).pipe(catchError(()=>{this.erroBusca=true;return of([]);}));})))).subscribe(r=>{this.resultados=r;this.pesquisando=false;});}
 ngOnChanges(changes:SimpleChanges){if(changes['item']&&!changes['item'].firstChange){this.busca.next({campo:'codigo',termo:''});this.resultados=[];this.pesquisando=false;this.erroBusca=false;}}
 ngOnDestroy(){this.sub?.unsubscribe();}
 digitar(campo:'codigo'|'nome',valor:unknown){if(this.bloqueado||typeof valor!=='string')return;this.item[campo]=valor;this.item.id_produto=undefined;this.resultados=[];this.campo=campo;this.busca.next({campo,termo:valor});}
 selecionar(p:Produto){if(this.bloqueado)return;this.busca.next({campo:this.campo,termo:''});Object.assign(this.item,{id_produto:p.id,codigo:p.codigo||'',nome:p.nome,descricao:p.descricao||'',unidade_medida:p.unidade_medida,valor_unitario:p.valor_custo,valor_venda:p.valor_venda,estoque_minimo:p.estoque_minimo});this.resultados=[];}
 get total(){return totalItemCompra(this.item);}
}
