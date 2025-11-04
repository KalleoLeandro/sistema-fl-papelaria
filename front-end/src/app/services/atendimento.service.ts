import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { FormGroup } from '@angular/forms';
import { Atendimento } from '@models/atendimento';
import { Observable, catchError, throwError } from 'rxjs';

@Injectable({
  providedIn: 'root'
})
export class AtendimentoService {

  private httpClient = inject(HttpClient);
  //private url = 'http://10.10.10.250:8080/api';
  //private url = 'http://192.168.10.28:8080/api';
  private url = 'http://localhost:8080/api';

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
}
