import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { FormGroup } from '@angular/forms';
import { Empresa } from '@models/empresa';
import { environment } from 'environments/environment';
import { Observable, catchError, throwError } from 'rxjs';

@Injectable({
  providedIn: 'root'
})
export class EmpresasService {

  private httpClient = inject(HttpClient);
  private url = `${environment.apiUrl}`;
  constructor() { }

  public cadastrarEmpresa(formulario: FormGroup<any>, token: string): Observable<any> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        'Authorization': token
      }),
      withCredentials: true
    }

    return this.httpClient.post<any>(`${this.url}/empresa/cadastrar`, formulario.getRawValue(), httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }

  public atualizarEmpresa(formulario: FormGroup<any>, token: string): Observable<any> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        'Authorization': token
      }),
      withCredentials: true
    }

    return this.httpClient.put<any>(`${this.url}/empresa/atualizar`, formulario.getRawValue(), httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }

  public buscarEmpresasPorPagina(page: number, limit: number, token: string): Observable<any> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        'Authorization': token
      }),
      withCredentials: true
    }

    return this.httpClient.get<any>(`${this.url}/empresa/listar?page=${page}&limit=${limit}`, httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }

  public buscarEmpresasPorPaginaENome(page: number, limit: number, dadosPesquisa: string, token: string): Observable<any> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        'Authorization': token
      }),
      withCredentials: true
    }

    return this.httpClient.get<any>(`${this.url}/empresa/listar-por-nome?page=${page}&limit=${limit}&nome=${dadosPesquisa}`, httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }

  public buscarPorId(id: number | null, token: string): Observable<Empresa> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        'Authorization': token
      }),
      withCredentials: true
    }

    return this.httpClient.get<Empresa>(`${this.url}/empresa/buscar-por-id/${id}`, httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }

    public excluirEmpresa(id: number | null, token: string): Observable<Empresa> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        'Authorization': token
      }),
      withCredentials: true
    }

    return this.httpClient.delete<any>(`${this.url}/empresa/excluir/${id}`, httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }

  public salvarDadosInfra(dadosInfra: string, id: number, token: string): Observable<any> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        'Authorization': token
      }),
      withCredentials: true
    }

    return this.httpClient.post<any>(`${this.url}/empresa/salvar-infra/${id}`, dadosInfra, httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }
}
