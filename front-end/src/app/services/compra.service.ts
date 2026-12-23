import { inject,Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '@environments/environment';
import { Produto } from '@models/produto';
import { Compra,CompraDetalhe,CompraPayload } from '@models/compra';
@Injectable({providedIn:'root'})
export class CompraService {
 private http=inject(HttpClient);private url=environment.apiUrl+'/compras';
 listar(page:number,limit:number,pesquisa:string,inicio='',fim='', ordem = ''){return this.http.get<{lista:Compra[];total:number}>(this.url,{withCredentials:true,params:{...(ordem ? { ordem } : {}), page,limit,pesquisa,...(inicio ? {inicio} : {}),...(fim ? {fim} : {})}});}
 detalhe(id:number){return this.http.get<CompraDetalhe>(this.url+'/'+id,{withCredentials:true});}
 produtos(campo:'codigo'|'nome',pesquisa:string){return this.http.get<Produto[]>(this.url+'/produtos',{withCredentials:true,params:{campo,pesquisa}});}
 registrar(compra:CompraPayload){return this.http.post<number>(this.url,compra,{withCredentials:true});}
 cancelar(id:number,motivo:string){return this.http.post<void>(this.url+'/'+id+'/cancelar',{motivo},{withCredentials:true});}
}
