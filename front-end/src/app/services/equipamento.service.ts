import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { FormGroup } from '@angular/forms';
import { Equipamento } from '@models/equipamento';
import { environment } from 'environments/environment';
import { Observable, catchError, throwError } from 'rxjs';

@Injectable({
  providedIn: 'root'
})
export class EquipamentoService {

  private httpClient = inject(HttpClient);
  private url = `${environment.apiUrl}`;

  constructor() { }

  public cadastrarEquipamento(formulario: FormGroup<any>): Observable<any> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
      }),
      withCredentials: true
    }

    return this.httpClient.post<any>(`${this.url}/equipamento/cadastrar`, formulario.getRawValue(), httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }

  public buscarEquipamentosPorPagina(page: number, limit: number, id_empresa: number): Observable<any> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
      }),
      withCredentials: true
    }

    return this.httpClient.get<any>(`${this.url}/equipamento/listar?page=${page}&limit=${limit}&id_empresa=${id_empresa}`, httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }

  public buscarEquipamentoPorId(id: number): Observable<Equipamento> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
      }),
      withCredentials: true
    }

    return this.httpClient.get<Equipamento>(`${this.url}/equipamento/buscar-por-id/${id}`, httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }

  public atualizarEquipamento(formulario: FormGroup<any>): Observable<any> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
      }),
      withCredentials: true
    }

    return this.httpClient.put<any>(`${this.url}/equipamento/atualizar`, formulario.getRawValue(), httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }
  public excluirEquipamento(id: number | null): Observable<any> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
      }),
      withCredentials: true
    }

    return this.httpClient.delete<any>(`${this.url}/equipamento/excluir/${id}`, httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }
}
