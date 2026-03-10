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

  public cadastrarEmpresa(formulario: FormGroup<any>): Observable<any> {
    return this.httpClient.post<any>(`${this.url}/empresa/cadastrar`, formulario.getRawValue(), this.httpOptions).pipe(
      catchError((error: HttpErrorResponse) => throwError(() => error))
    );
  }

  public atualizarEmpresa(formulario: FormGroup<any>): Observable<any> {
    return this.httpClient.put<any>(`${this.url}/empresa/atualizar`, formulario.getRawValue(), this.httpOptions).pipe(
      catchError((error: HttpErrorResponse) => throwError(() => error))
    );
  }

  public buscarEmpresasPorPagina(page: number, limit: number): Observable<any> {
    return this.httpClient.get<any>(`${this.url}/empresa/listar?page=${page}&limit=${limit}`, this.httpOptions).pipe(
      catchError((error: HttpErrorResponse) => throwError(() => error))
    );
  }

  public buscarEmpresasPorPaginaENome(page: number, limit: number, dadosPesquisa: string): Observable<any> {
    return this.httpClient.get<any>(`${this.url}/empresa/listar-por-nome?page=${page}&limit=${limit}&nome=${dadosPesquisa}`, this.httpOptions).pipe(
      catchError((error: HttpErrorResponse) => throwError(() => error))
    );
  }

  public buscarPorId(id: number | null): Observable<Empresa> {
    return this.httpClient.get<Empresa>(`${this.url}/empresa/buscar-por-id/${id}`, this.httpOptions).pipe(
      catchError((error: HttpErrorResponse) => throwError(() => error))
    );
  }

  public excluirEmpresa(id: number | null): Observable<Empresa> {
    return this.httpClient.delete<any>(`${this.url}/empresa/excluir/${id}`, this.httpOptions).pipe(
      catchError((error: HttpErrorResponse) => throwError(() => error))
    );
  }

  public salvarDadosInfra(dadosInfra: string, id: number): Observable<any> {
    return this.httpClient.post<any>(`${this.url}/empresa/salvar-infra/${id}`, dadosInfra, this.httpOptions).pipe(
      catchError((error: HttpErrorResponse) => throwError(() => error))
    );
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
