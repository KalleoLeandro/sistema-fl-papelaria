import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Agendamento } from '@models/agendamento';
import { environment } from '@environments/environment';
import { Observable, catchError, throwError } from 'rxjs';

export interface GoogleCalendarStatus {
  configurado: boolean;
  conectado: boolean;
  requer_autorizacao: boolean;
  fonte: 'GOOGLE' | 'LOCAL';
  ultima_sincronizacao: string;
  pendencias: number;
}

export interface AgendamentoPayload {
  id?: number;
  titulo: string;
  tipo_tarefa: string;
  data_agendamento: string;
  data_fim?: string;
  fuso_horario?: string;
  dia_inteiro?: boolean;
  local_evento?: string;
  cor_google?: string | null;
  detalhes: string;
  concluido: boolean;
}

@Injectable({
  providedIn: 'root'
})
export class AgendamentoService {
  private httpClient = inject(HttpClient);
  private url = `${environment.apiUrl}`;

  public listarTipos(): Observable<string[]> {
    return this.httpClient.get<string[]>(`${this.url}/agendamento/tipos`, this.httpOptions);
  }

  public adicionarTipo(nome: string): Observable<{ nome: string }> {
    return this.httpClient.post<{ nome: string }>(`${this.url}/agendamento/tipos`, { nome }, this.httpOptions);
  }

  public editarTipo(anterior: string, nome: string): Observable<{ nome: string }> {
    return this.httpClient.put<{ nome: string }>(`${this.url}/agendamento/tipos`, { nome },
      { ...this.httpOptions, params: { anterior } });
  }

  public statusGoogle(): Observable<GoogleCalendarStatus> {
    return this.httpClient.get<GoogleCalendarStatus>(`${this.url}/agendamento/google/status`, this.httpOptions);
  }

  public autorizarGoogle(): Observable<{ url: string }> {
    return this.httpClient.post<{ url: string }>(`${this.url}/agendamento/google/autorizar`, {}, this.httpOptions);
  }

  public cadastrar(payload: AgendamentoPayload): Observable<any> {
    return this.httpClient.post<any>(`${this.url}/agendamento/cadastrar`, payload, this.httpOptions).pipe(catchError(this.handleError));
  }

  public listarPorPagina(page: number, limit: number): Observable<any> {
    return this.httpClient.get<any>(`${this.url}/agendamento/listar?page=${page}&limit=${limit}`, this.httpOptions).pipe(catchError(this.handleError));
  }

  public buscarPorId(id: number): Observable<Agendamento> {
    return this.httpClient.get<Agendamento>(`${this.url}/agendamento/buscar-por-id/${id}`, this.httpOptions).pipe(catchError(this.handleError));
  }

  public atualizar(payload: AgendamentoPayload): Observable<any> {
    return this.httpClient.put<any>(`${this.url}/agendamento/atualizar`, payload, this.httpOptions).pipe(catchError(this.handleError));
  }

  public excluir(id: number): Observable<any> {
    return this.httpClient.delete<any>(`${this.url}/agendamento/excluir/${id}`, this.httpOptions).pipe(catchError(this.handleError));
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
