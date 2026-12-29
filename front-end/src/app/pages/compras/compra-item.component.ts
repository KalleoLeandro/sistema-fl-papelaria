import { CodigoInternoPipe } from '@utils/codigo';
import { DetalhesProdutoComponent } from '@components/detalhes-produto.component';
import { CodigosProdutoComponent, normalizarCodigos } from '@components/codigos-produto.component';
import { Component,ElementRef,ViewChild,Input,OnInit,OnDestroy,OnChanges,SimpleChanges,inject } from '@angular/core';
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
@Component({selector:'app-compra-item',standalone:true,imports: [CodigoInternoPipe, DetalhesProdutoComponent, CodigosProdutoComponent, CommonModule,FormsModule,MatAutocompleteModule,MatFormFieldModule,MatInputModule,MatButtonModule,CurrencyMaskModule],templateUrl:'./compra-item.component.html',styleUrl:'./compras.css'})
export class CompraItemComponent implements OnInit,OnDestroy,OnChanges {
 @Input() fornecedorPrincipal = '';
 @Input({required:true}) item!:CompraItem;@Input() bloqueado=false;

 private service=inject(CompraService);private busca=new Subject<{campo:'codigo'|'nome';termo:string}>();private sub?:Subscription;
 resultados:Produto[]=[];campo:'codigo'|'nome'='codigo';pesquisando=false;erroBusca=false;
 money={prefix:'R$ ',thousands:'.',decimal:',',align:'left' as const,allowNegative:false};
 mostrarCodigo=(p:Produto|string)=>typeof p==='string'?p:p?.codigoEncontrado||p?.codigo||'';
 mostrarNome=(p:Produto|string)=>typeof p==='string'?p:p?.nome||'';
 @ViewChild(DetalhesProdutoComponent) detalhes?: DetalhesProdutoComponent;
 @ViewChild(CodigosProdutoComponent) editorCodigos?: CodigosProdutoComponent;
 @ViewChild('nomeProduto') nomeProduto?: ElementRef<HTMLInputElement>;
 modo: 'livre' | 'consultando' | 'escolher' | 'vincular' | 'novo' | 'erro' | 'ambiguo' = 'livre';

 produtoSelecionado?: Produto;

 get identidadeBloqueada() {
   return !!this.item.id_produto && !!normalizarCodigos(this.item.codigosAdicionais).length;
 }

 get pendente() {
   return !['livre', 'novo'].includes(this.modo);
 }

 ngOnInit() {
   this.sub = this.busca.pipe(switchMap(({campo, termo}) => {
     const texto = termo.trim();
     if (!texto) return of([]);
     return timer(250).pipe(switchMap(() => this.service.produtos(campo, texto)),
       catchError(() => {
         this.erroBusca = true;
         return of([]);
       }));
   })).subscribe(produtos => {
     this.pesquisando = false;
     this.resultados = produtos;
     if (this.modo !== 'consultando') return;
     if (this.erroBusca) {
       this.modo = 'erro';
       return;
     }
     const codigo = this.item.codigo.trim();
     const exatos = produtos.filter(p => (p.codigoEncontrado || p.codigo) === codigo);
     if (exatos.length === 1) this.selecionar(exatos[0]);
     else this.modo = exatos.length ? 'ambiguo' : 'escolher';
   });
 }

 ngOnChanges(changes: SimpleChanges) {
   if (changes['item']) {
     this.produtoSelecionado = undefined;
     this.editorCodigos?.limpar();
     this.resetarBusca();
   }
 }

 private resetarBusca() {
   this.modo = 'livre';
   this.erroBusca = false;
   this.busca.next({campo:'codigo', termo:''});
   this.resultados = [];
   this.pesquisando = false;
 }

 ngOnDestroy() { this.sub?.unsubscribe(); }

 digitar(campo: 'codigo'|'nome', valor: unknown) {
   if (this.bloqueado || typeof valor !== 'string') return;
   if (campo === 'nome' && this.modo === 'consultando') this.modo = 'livre';
   if (campo === 'codigo') {
     if (this.item.id_produto) this.item.nome = '';
     this.modo = valor.trim() ? 'consultando' : 'livre';
   }
   if (this.item.id_produto) Object.assign(this.item, { codigo: '', ncm: '', detalhes: undefined, descricao: '' });
   this.item[campo] = valor;
   this.produtoSelecionado = undefined;
   this.item.id_produto = undefined;
   this.resultados = [];
   this.campo = campo;
   this.erroBusca = false;
   if (this.modo === 'novo' && campo === 'nome') return;
   this.pesquisando = !!valor.trim();
   this.busca.next({campo, termo: valor});
 }

 escolher(modo: 'novo'|'vincular') {
   if (this.bloqueado) return;
   this.resetarBusca();
   this.modo = modo;
   this.item.codigo = this.item.codigo.trim();
   if (modo === 'vincular') this.item.nome = '';
   this.nomeProduto?.nativeElement.focus();
 }

 selecionar(p: Produto) {
   if (this.bloqueado) return;
   const vincular = this.modo === 'vincular';
   const lido = this.item.codigo.trim();
   if (vincular) {
     const extras = normalizarCodigos(this.item.codigosAdicionais);
     this.item.codigosAdicionais = [...new Set([...extras, lido])];
   }
   this.resetarBusca();
   this.produtoSelecionado = p;
   Object.assign(this.item, {
     id_produto: Number(p.codigo), ncm: p.ncm ?? '', codigo: p.codigoEncontrado || p.codigo || '', nome: p.nome,
     detalhes: undefined, descricao: p.descricao || '', unidade_medida: p.unidade_medida,
     valor_unitario: vincular ? this.item.valor_unitario : 0,
     valor_venda: p.valor_venda, estoque_minimo: p.estoque_minimo
   });
 }

 get total(){return totalItemCompra(this.item);}
}
