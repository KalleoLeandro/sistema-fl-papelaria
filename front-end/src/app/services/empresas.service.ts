import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { FormGroup } from '@angular/forms';
import { Empresa } from '@models/empresa';
import { ListaEmpresaResponse } from '@models/listaEmpresaResponse';
import { Cliente } from '@models/cliente';
import { environment } from 'environments/environment';
import { Observable, catchError, throwError } from 'rxjs';
import { RelatorioPeriodoClientes } from '@models/relatorio-periodo-clientes';

export type SituacaoContrato = 'ativos' | 'encerrados' | 'ambos';

@Injectable({
  providedIn: 'root'
})
export class EmpresasService {
  private httpClient = inject(HttpClient);
  private url = `${environment.apiUrl}`;

  constructor() { }

  public cadastrarEmpresa(formulario: FormGroup<any>): Observable<any> {
    return this.httpClient.post<any>(`${this.url}/empresa/cadastrar`, formulario.getRawValue(), this.httpOptions).pipe(catchError(this.handleError));
  }

  public atualizarEmpresa(formulario: FormGroup<any>): Observable<any> {
    return this.httpClient.put<any>(`${this.url}/empresa/atualizar`, formulario.getRawValue(), this.httpOptions).pipe(catchError(this.handleError));
  }

  public buscarEmpresasPorPagina(page: number, limit: number, ordem = ''): Observable<any> {
    return this.httpClient.get<any>(`${this.url}/empresa/listar?page=${page}&limit=${limit}${ordem ? `&ordem=${encodeURIComponent(ordem)}` : ''}`, this.httpOptions).pipe(catchError(this.handleError));
  }

  public buscarEmpresasPorPaginaENome(page: number, limit: number, dadosPesquisa: string, ordem = ''): Observable<any> {
    return this.httpClient.get<any>(`${this.url}/empresa/listar-por-nome?page=${page}&limit=${limit}${ordem ? `&ordem=${encodeURIComponent(ordem)}` : ''}&nome=${encodeURIComponent(dadosPesquisa)}`, this.httpOptions).pipe(catchError(this.handleError));
  }

  public buscarPorId(id: number | null): Observable<Empresa> {
    return this.httpClient.get<Empresa>(`${this.url}/empresa/buscar-por-id/${id}`, this.httpOptions).pipe(catchError(this.handleError));
  }

  public buscarContratos(page: number, limit: number, situacao: SituacaoContrato, nome: string, ordem = ''): Observable<ListaEmpresaResponse> {
    return this.httpClient.get<ListaEmpresaResponse>(`${this.url}/empresa/contratos`, {
      ...this.httpOptions,
      params: { ...(ordem ? { ordem } : {}), page, limit, encerrados: situacao === 'encerrados', ambos: situacao === 'ambos', nome }
    }).pipe(catchError(this.handleError));
  }

  public cadastrarCliente(cliente: Partial<Cliente>): Observable<void> {
    return this.httpClient.post<void>(`${this.url}/clientes`, cliente, this.httpOptions).pipe(catchError(this.handleError));
  }

  public atualizarCliente(id: number, cliente: Partial<Cliente>): Observable<void> {
    return this.httpClient.put<void>(`${this.url}/clientes/${id}`, cliente, this.httpOptions).pipe(catchError(this.handleError));
  }

  public buscarClientePorId(id: number): Observable<Cliente> {
    return this.httpClient.get<Cliente>(`${this.url}/clientes/${id}`, this.httpOptions).pipe(catchError(this.handleError));
  }

  public excluirEmpresa(id: number | null): Observable<Empresa> {
    return this.httpClient.delete<any>(`${this.url}/empresa/excluir/${id}`, this.httpOptions).pipe(catchError(this.handleError));
  }

  public salvarDadosInfra(dadosInfra: string, id: number): Observable<any> {
    return this.httpClient.post<any>(`${this.url}/empresa/salvar-infra/${id}`, dadosInfra, this.httpOptions).pipe(catchError(this.handleError));
  }

  public buscarRelatorioPeriodoClientes(id: number, tipoPessoa: 'f' | 'j', dataInicial: string, dataFinal: string): Observable<RelatorioPeriodoClientes> {
    const params = { tipoPessoa, dataInicial, dataFinal };
    return this.httpClient.get<RelatorioPeriodoClientes>(`${this.url}/empresa/${id}/relatorio-periodo-clientes`, {
      ...this.httpOptions,
      params
    }).pipe(catchError(this.handleError));
  }

  private handleError(error: HttpErrorResponse) {
    return throwError(() => error);
  }

  private get httpOptions() {
    return {
      headers: new HttpHeaders({
        'Content-Type': 'application/json'
      }),
      withCredentials: true
    };
  }
}
