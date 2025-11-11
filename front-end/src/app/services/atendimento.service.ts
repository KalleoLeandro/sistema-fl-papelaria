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

  public cadastrarAtendimento(formulario: FormGroup<any>): Observable<any> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
      }),
      withCredentials: true
    }

    return this.httpClient.post<any>(`${this.url}/historico-atendimento/cadastrar`, formulario.getRawValue(), httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }

   public atualizarAtendimento(formulario: FormGroup<any>): Observable<any> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
      }),
      withCredentials: true
    }   

    return this.httpClient.put<any>(`${this.url}/historico-atendimento/atualizar`, formulario.getRawValue(), httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }

  public buscarAtendimentosPorPagina(page: number, limit: number, id: number): Observable<any> {
      const httpOptions = {
        headers: new HttpHeaders({
          'Content-Type': 'application/json',
        }),
        withCredentials: true
      }
  
      return this.httpClient.get<any>(`${this.url}/historico-atendimento/listar?page=${page}&limit=${limit}&id=${id}`, httpOptions).pipe(
        catchError((error: HttpErrorResponse) =>
          throwError(() => error)
        )
      );
    }
  
    public buscarPorId(id: number | null): Observable<Atendimento> {
      const httpOptions = {
        headers: new HttpHeaders({
          'Content-Type': 'application/json',
        }),
        withCredentials: true
      }
  
      return this.httpClient.get<Atendimento>(`${this.url}/historico-atendimento/buscar-por-id/${id}`, httpOptions).pipe(
        catchError((error: HttpErrorResponse) =>
          throwError(() => error)
        )
      );
    }

    public excluirHistoricoAtendimento(id: number | null): Observable<any> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
      }),
      withCredentials: true
    }

    return this.httpClient.delete<any>(`${this.url}/historico-atendimento/excluir/${id}`, httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }
}
