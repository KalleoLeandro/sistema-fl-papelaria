import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable, catchError, throwError } from 'rxjs';
import { environment } from 'environments/environment';

export interface Notificacao {
  id: string;
  titulo: string;
  mensagem: string;
  tipo_registro: string;
  registro_id: number;
  usuario_origem_id: number;
  usuario_origem_nome: string;
  lida: boolean;
  criado_em: string;
  lida_em: string | null;
}

@Injectable({
  providedIn: 'root'
})
export class NotificacaoService {
  private readonly httpClient = inject(HttpClient);
  private readonly url = `${environment.apiUrl}`;

  public listar(limit = 20): Observable<Notificacao[]> {
    return this.httpClient
      .get<Notificacao[]>(`${this.url}/notificacoes?limit=${limit}`, this.httpOptions)
      .pipe(catchError(this.handleError));
  }

  public contarNaoLidas(): Observable<{ quantidade: number }> {
    return this.httpClient
      .get<{ quantidade: number }>(`${this.url}/notificacoes/nao-lidas/quantidade`, this.httpOptions)
      .pipe(catchError(this.handleError));
  }

  public marcarComoLida(id: string): Observable<void> {
    return this.httpClient
      .put<void>(`${this.url}/notificacoes/${id}/ler`, null, this.httpOptions)
      .pipe(catchError(this.handleError));
  }

  public marcarTodasComoLidas(): Observable<void> {
    return this.httpClient
      .put<void>(`${this.url}/notificacoes/ler-todas`, null, this.httpOptions)
      .pipe(catchError(this.handleError));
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
