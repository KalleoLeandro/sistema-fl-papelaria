import { Observable } from 'rxjs';
import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from 'environments/environment';
import { FinanceiroContas,FinanceiroTitulo,FinanceiroBaixa,FinanceiroDetalhe,FinanceiroFluxo,FinanceiroDre } from '@models/financeiro';
export interface CategoriaFinanceira {codigo:string; nome:string; grupo?:string|null}

@Injectable({providedIn:'root'})
export class FinanceiroService {
 private http=inject(HttpClient);private url=environment.apiUrl+'/financeiro';
 contas(tipo:string,inicio:string,fim:string,pesquisa='',situacao='',page=1,limit=25, ordem = ''){return this.http.get<FinanceiroContas>(this.url+'/contas',{withCredentials:true,params:{...(ordem ? { ordem } : {}), tipo,inicio,fim,pesquisa,situacao,page,limit}});}
 criarCategoria(tipo:string,nome:string,grupo:string){
  return this.http.post<CategoriaFinanceira>(this.url+'/categorias',{tipo,nome,grupo},{withCredentials:true});
 }
 categorias(){return this.http.get<Record<string,CategoriaFinanceira[]>>(this.url+'/categorias',{withCredentials:true});}
 detalhe(origem:string,id:number){return this.http.get<FinanceiroDetalhe>(this.url+'/contas/'+origem+'/'+id,{withCredentials:true});}
 salvar(r:FinanceiroTitulo,id?:number):Observable<number|void>{return id?this.http.put<void>(this.url+'/contas/'+id,r,{withCredentials:true}):this.http.post<number>(this.url+'/contas',r,{withCredentials:true});}
 baixar(origem:string,id:number,r:FinanceiroBaixa){return this.http.post<void>(this.url+'/contas/'+origem+'/'+id+'/baixar',r,{withCredentials:true});}
 vencimento(origem:string,id:number,vencimento:string){return this.http.put<void>(this.url+'/contas/'+origem+'/'+id+'/vencimento',{vencimento},{withCredentials:true});}
 cancelar(id:number){return this.http.post<void>(this.url+'/contas/'+id+'/cancelar',{},{withCredentials:true});}
 estornar(id:number,motivo:string){return this.http.post<void>(this.url+'/baixas/'+id+'/estornar',{motivo},{withCredentials:true});}
 fluxo(inicio:string,fim:string,page=1,limit=25, ordem = ''){return this.http.get<FinanceiroFluxo>(this.url+'/fluxo-caixa',{withCredentials:true,params:{...(ordem ? { ordem } : {}), inicio,fim,page,limit}});}
 dre(inicio:string,fim:string){return this.http.get<FinanceiroDre>(this.url+'/dre',{withCredentials:true,params:{inicio,fim}});}
}
