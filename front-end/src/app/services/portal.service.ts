import { inject,Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Imagem } from '@models/imagem';
import { environment } from '@environments/environment';
export interface OrcamentoPortal {
 id: number;
 codigo: string | null;
 status: string;
 validade_em: string | null;
 total_geral: number;
 itens: { id: number; descricao: string; quantidade: number; valor_unitario: number; valor_total: number }[];
}
export interface ChamadoPortal {orcamento?: OrcamentoPortal | null;id:number;id_os:number;solicitante:string;descricao:string;descricao_atual:string;aberto_em:string;status_atendimento:number;prioridade:'BAIXA'|'MEDIA'|'ALTA';tipo_atendimento:string;executores:string;data_inicio:string|null;data_fim:string|null;motivo_cancelamento:string|null;}
export interface ContextoPortal {id_empresa:number;nome_fantasia:string;nome:string;pode_abrir:boolean|number;}
@Injectable({providedIn:'root'})
export class PortalService {
 private http=inject(HttpClient);private url=environment.apiUrl+'/portal';
 contexto(){return this.http.get<ContextoPortal>(this.url+'/contexto',{withCredentials:true});}
 listar(page:number, ordem = '', limit = 25){return this.http.get<{lista:ChamadoPortal[];total:number}>(this.url+'/chamados',{withCredentials:true,params:{...(ordem ? { ordem } : {}), page,limit}});}
 buscar(id:number){return this.http.get<ChamadoPortal>(this.url+'/chamados/'+id,{withCredentials:true});}
 decidirOrcamento(chamado: number, orcamento: number, aprovado: boolean) {
  return this.http.put<ChamadoPortal>(this.url + '/chamados/' + chamado + '/orcamento/' + orcamento + '/decisao',
   { aprovado }, { withCredentials: true });
 }
 abrir(descricao:string,chave_abertura:string,titulo:string){return this.http.post<ChamadoPortal>(this.url+'/chamados',{descricao,chave_abertura,titulo},{withCredentials:true});}
 imagens(id:number){return this.http.get<Imagem[]>(this.url+'/chamados/'+id+'/imagens',{withCredentials:true});}
 enviarImagem(id:number,arquivo:File){const form=new FormData();form.append('arquivo',arquivo);return this.http.post<Imagem>(this.url+'/chamados/'+id+'/imagens',form,{withCredentials:true});}
 urlImagem(chamado:number,id:string){return this.url+'/chamados/'+chamado+'/imagens/'+id+'/conteudo';}
}
