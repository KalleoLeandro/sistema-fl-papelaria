import { HttpHeaders, HttpErrorResponse, HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { FormGroup } from '@angular/forms';
import { Login } from '@models/login';
import { LoginCadastro } from '@models/loginCadastro';
import { LoginReponse } from '@models/loginResponse';
import { environment } from 'environments/environment';
import { Observable, shareReplay, catchError, throwError } from 'rxjs';

@Injectable({
  providedIn: 'root'
})
export class LoginService {
  

  private httpClient = inject(HttpClient);
  private url = `${environment.apiUrl}`;

  constructor() { }

  public validarLogin(formulario: FormGroup<any>): Observable<LoginReponse> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
      }),
      withCredentials: true
    };
    return this.httpClient.post<LoginReponse>(`${this.url}/login/validar-login`, formulario.getRawValue(), httpOptions).pipe(
      shareReplay(),
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    )
  }

  public validarToken(token: string): Observable<Boolean> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        "Authorization": token
      }),
      withCredentials: true
    }

    return this.httpClient.post<Boolean>(`${this.url}/login/validar-token`, null, httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }  

  public getPerfil(token: string): Observable<any> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        'Authorization': token
      }),
      withCredentials: true
    }

    return this.httpClient.get<any>(`${this.url}/login/retorna-perfil`, httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }

  public cadastrarUsuario(formulario: FormGroup<any>, token: string): Observable<any> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        'Authorization': token
      }),
      withCredentials: true
    }

    return this.httpClient.post<any>(`${this.url}/login/cadastrar`, formulario.getRawValue(), httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }

  public atualizarUsuario(formulario: FormGroup<any>, token: string): Observable<any> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        'Authorization': token
      }),
      withCredentials: true
    }

    return this.httpClient.put<any>(`${this.url}/login/atualizar`, formulario.getRawValue(), httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }

  public buscarPorId(id: number | null, token: string): Observable<LoginCadastro> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        'Authorization': token
      }),
      withCredentials: true
    }

    return this.httpClient.get<LoginCadastro>(`${this.url}/login/buscar-por-id/${id}`, httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }

   public buscarPorToken(token: string): Observable<LoginCadastro> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        'Authorization': token
      }),
      withCredentials: true
    }

    return this.httpClient.get<LoginCadastro>(`${this.url}/login/buscar-por-token`, httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }

   public buscarPorNome(nome: string | null, token: string): Observable<any> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        'Authorization': token
      }),
      withCredentials: true
    }

    return this.httpClient.get<any>(`${this.url}/login/buscar-por-nome?nome=${nome}`, httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }

  public buscarLoginsPorPagina(limit: number, page: number, token: string): Observable<any> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        'Authorization': token
      }),
      withCredentials: true
    }

    return this.httpClient.get<any>(`${this.url}/login/listar?page=${page}&limit=${limit}`, httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }
  
  public buscarTodos(token: string): Observable<any>{
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        'Authorization': token
      }),
      withCredentials: true
    }

    return this.httpClient.get<any>(`${this.url}/login/listar-todos`, httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }

   public excluirLogin(id: number | null, token: string): Observable<any> {
    const httpOptions = {
      headers: new HttpHeaders({
        'Content-Type': 'application/json',
        'Authorization': token
      }),
      withCredentials: true
    }

    return this.httpClient.delete<any>(`${this.url}/login/excluir/${id}`, httpOptions).pipe(
      catchError((error: HttpErrorResponse) =>
        throwError(() => error)
      )
    );
  }
}
