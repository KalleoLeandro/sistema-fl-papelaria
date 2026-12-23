import { Observable } from 'rxjs';
import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { environment } from 'environments/environment';
import { Fornecedor, ListaFornecedores } from '@models/fornecedor';
@Injectable({ providedIn: 'root' })
export class FornecedorService {
  private http = inject(HttpClient);
  private url = environment.apiUrl + '/fornecedores';
  listar(page: number, limit: number, pesquisa = '', ordem = '') {
    const params: Record<string, string | number> = { page, limit, pesquisa, ...(ordem ? { ordem } : {}) };
    return this.http.get<ListaFornecedores>(this.url, { withCredentials: true, params });
  }
  buscar(id: number) { return this.http.get<Fornecedor>(this.url + '/' + id, { withCredentials: true }); }
  salvar(fornecedor: Fornecedor, id?: number): Observable<number | void> {
    return id ? this.http.put<void>(this.url + '/' + id, fornecedor, { withCredentials: true })
      : this.http.post<number>(this.url, fornecedor, { withCredentials: true });
  }
}
