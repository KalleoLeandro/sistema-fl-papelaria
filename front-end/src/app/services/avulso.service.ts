import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { FormGroup } from '@angular/forms';
import { Avulso } from '@models/avulso';
import { environment } from 'environments/environment';
import { Observable, catchError, throwError } from 'rxjs';

@Injectable({
  providedIn: 'root'
})
export class AvulsoService {
  private httpClient = inject(HttpClient);
  public bloquear(id: number, motivo: string): Observable<void> {
    return this.httpClient.post<void>(`${this.url}/ordens-servico/${id}/bloqueios`, { motivo }, this.httpOptions);
  }

  public desbloquear(id: number): Observable<void> {
    return this.httpClient.put<void>(`${this.url}/ordens-servico/${id}/bloqueios/encerrar`, {}, this.httpOptions);
  }

  public historicoBloqueios(id: number): Observable<BloqueioOs[]> {
    return this.httpClient.get<BloqueioOs[]>(`${this.url}/ordens-servico/${id}/bloqueios`, this.httpOptions);
  }

  private url = `${environment.apiUrl}`;

  constructor() { }
  public concluirChamadoSemCobranca(id: number): Observable<boolean> {
    return this.httpClient.post<boolean>(this.url + '/vendas/os/' + id + '/concluir-sem-cobranca', {}, this.httpOptions);
  }

  public concluir(id: number, totalEsperado: number, pagamentos: {forma_pagamento: string; valor_pago: number; data_pagamento?: string}[], desconto = 0, observacoes = ''): Observable<void> {
    return this.httpClient.put<void>(this.url + '/ordens-servico/' + id + '/concluir',
      {total_esperado: totalEsperado, pagamentos, desconto, observacoes}, this.httpOptions);
  }
  public buscarQuadro(): Observable<Avulso[]> {
    return this.httpClient.get<Avulso[]>(this.url + '/ordens-servico/quadro', this.httpOptions);
  }
  public moverNoQuadro(id: number, status: number, motivo: string): Observable<void> {
    return this.httpClient.put<void>(this.url + '/ordens-servico/quadro/' + id + '/status',
      { motivo_cancelamento: motivo }, { ...this.httpOptions, params: { status } });
  }

  public cadastrarAvulso(formulario: FormGroup<any>): Observable<number> {
    return this.httpClient.post<number>(`${this.url}/ordens-servico/cadastrar`, formulario.getRawValue(), this.httpOptions).pipe(catchError(this.handleError));
  }

  public buscarAvulsosPorPagina(page: number, limit: number, inicio = '', fim = '', ordem = ''): Observable<any> {
    return this.httpClient.get<any>(`${this.url}/ordens-servico/listar?page=${page}&limit=${limit}${ordem ? `&ordem=${encodeURIComponent(ordem)}` : ''}${inicio ? `&inicio=${encodeURIComponent(inicio)}` : ''}${fim ? `&fim=${encodeURIComponent(fim)}` : ''}`, this.httpOptions).pipe(catchError(this.handleError));
  }

  public buscarAvulsosAtributoEPorPagina(page: number, limit: number, pesquisa: string, tipoConsulta: string, inicio = '', fim = '', ordem = ''): Observable<any> {
    return this.httpClient.get<any>(`${this.url}/ordens-servico/listar-com-pesquisa?page=${page}&limit=${limit}${ordem ? `&ordem=${encodeURIComponent(ordem)}` : ''}&pesquisa=${encodeURIComponent(pesquisa)}&tipoConsulta=${encodeURIComponent(tipoConsulta)}${inicio ? `&inicio=${encodeURIComponent(inicio)}` : ''}${fim ? `&fim=${encodeURIComponent(fim)}` : ''}`, this.httpOptions).pipe(catchError(this.handleError));
  }

  public buscarPorId(id: number | null): Observable<Avulso> {
    return this.httpClient.get<Avulso>(`${this.url}/ordens-servico/buscar-por-id/${id}`, this.httpOptions).pipe(catchError(this.handleError));
  }

  public atualizarAvulso(formulario: FormGroup<any>): Observable<any> {
    return this.httpClient.put<any>(`${this.url}/ordens-servico/atualizar`, formulario.getRawValue(), this.httpOptions).pipe(catchError(this.handleError));
  }

  public atualizarAvulsoPayload(payload: any): Observable<any> {
    return this.httpClient.put<any>(`${this.url}/ordens-servico/atualizar`, payload, this.httpOptions).pipe(catchError(this.handleError));
  }

  public alterarStatusAtendimento(id: number, status: number, motivo_cancelamento: string): Observable<any> {
    return this.httpClient.put<any>(`${this.url}/ordens-servico/alterar-status`, { motivo_cancelamento: motivo_cancelamento ?? '' }, {
      ...this.httpOptions,
      params: { id, status }
    }).pipe(catchError(this.handleError));
  }

  public excluirAvulso(id: number | null): Observable<any> {
    return this.httpClient.delete<any>(`${this.url}/ordens-servico/excluir/${id}`, this.httpOptions).pipe(catchError(this.handleError));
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

export interface BloqueioOs {
  id: number;
  motivo: string;
  inicio: string;
  fim: string | null;
}
