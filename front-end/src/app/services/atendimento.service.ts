import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { FormGroup } from '@angular/forms';
import { Atendimento } from '@models/atendimento';
import { environment } from 'environments/environment';
import { Observable, catchError, throwError } from 'rxjs';

@Injectable({
  providedIn: 'root'
})
export class AtendimentoService {

  private httpClient = inject(HttpClient);
  private url = `${environment.apiUrl}`;

  constructor() { }

  public cadastrarAtendimento(formulario: FormGroup<any>, token: string): Observable<any> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        'Authorization': token
      }),
      withCredentials: true
    }

    return this.httpClient.post<any>(`${this.url}/atendimento/cadastrar`, formulario.getRawValue(), httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }

  public atualizarAtendimento(formulario: FormGroup<any>, token: string): Observable<any> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        'Authorization': token
      }),
      withCredentials: true
    }

    return this.httpClient.put<any>(`${this.url}/atendimento/atualizar`, formulario.getRawValue(), httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }

  public alterarStatusAtendimento(id: number, status: number, motivo_cancelamento: string, token: string): Observable<any> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        'Authorization': token
      }),
      withCredentials: true
    }

    return this.httpClient.put<any>(`${this.url}/atendimento/alterar-status`, { motivo_cancelamento: motivo_cancelamento ?? "" },
      {
        ...httpOptions,
        params: { id, status }
      }).pipe(
        catchError((error: HttpErrorResponse) =>
          throwError(() => error)
        )
      );
  }

  public buscarAtendimentosPorPagina(page: number, limit: number, id: number, token: string): Observable<any> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        'Authorization': token
      }),
      withCredentials: true
    }

    return this.httpClient.get<any>(`${this.url}/atendimento/listar?page=${page}&limit=${limit}&id=${id}`, httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }

  public buscarPorId(id: number | null, token: string): Observable<Atendimento> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        'Authorization': token
      }),
      withCredentials: true
    }

    return this.httpClient.get<Atendimento>(`${this.url}/atendimento/buscar-por-id/${id}`, httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }

  public excluirHistoricoAtendimento(id: number | null, token: string): Observable<any> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        'Authorization': token
      }),
      withCredentials: true
    }

    return this.httpClient.delete<any>(`${this.url}/atendimento/excluir/${id}`, httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }
}
