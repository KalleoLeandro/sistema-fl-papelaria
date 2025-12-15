import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { FormGroup } from '@angular/forms';
import { Manutencao } from '@models/manutencao';
import { environment } from 'environments/environment';
import { Observable, catchError, throwError } from 'rxjs';

@Injectable({
  providedIn: 'root'
})
export class ManutencaoService {

  private httpClient = inject(HttpClient);
  private url = `${environment.apiUrl}`;
  constructor() { }

  public cadastrarManutencao(formulario: FormGroup<any>, token: string): Observable<any> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        'Authorization': token
      }),
      withCredentials: true
    }

    return this.httpClient.post<any>(`${this.url}/manutencao/cadastrar`, formulario.getRawValue(), httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }

  public atualizarManutencao(formulario: FormGroup<any>, token: string): Observable<any> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        'Authorization': token
      }),
      withCredentials: true
    }

    return this.httpClient.put<any>(`${this.url}/manutencao/atualizar`, formulario.getRawValue(), httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }

  public alterarStatusManutencao(id: number, status: number, motivo_cancelamento: string, token: string): Observable<any> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        'Authorization': token
      }),
      withCredentials: true
    }

    return this.httpClient.put<any>(`${this.url}/manutencao/alterar-status`, { motivo_cancelamento: motivo_cancelamento ?? "" },
      {
        ...httpOptions,
        params: { id, status }
      }).pipe(
        catchError((error: HttpErrorResponse) =>
          throwError(() => error)
        )
      );
  }

  public buscarManutencoesPorPagina(page: number, limit: number, id: number, token: string): Observable<any> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        'Authorization': token
      }),
      withCredentials: true
    }

    return this.httpClient.get<any>(`${this.url}/manutencao/listar?page=${page}&limit=${limit}&id=${id}`, httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }

  public buscarPorId(id: number | null, token: string): Observable<Manutencao> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        'Authorization': token
      }),
      withCredentials: true
    }

    return this.httpClient.get<Manutencao>(`${this.url}/manutencao/buscar-por-id/${id}`, httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }

  public excluirManutencao(id: number | null, token: string): Observable<any> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        'Authorization': token
      }),
      withCredentials: true
    }

    return this.httpClient.delete<any>(`${this.url}/manutencao/excluir/${id}`, httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }
}
