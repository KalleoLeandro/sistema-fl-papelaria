import { DetalhesProduto } from '@models/detalhes-produto';
import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { environment } from '@environments/environment';
import { ListaPaginada } from '@models/lista-paginada';
import { Produto } from '@models/produto';
import { Observable, catchError, throwError } from 'rxjs';

export interface EdicaoProduto {
  nome: string;
  unidade: string;
  valorVenda: number;
  valorVendaOriginal: number;
  valorCusto: number;
  estoqueAtual: number;
  estoqueOriginal: number;
  estoqueMinimo: number;
  ativo: boolean;
}

export type TipoOpcaoProduto = 'categorias' | 'marcas';

export interface ProdutoPayload {
  id?: number;
  ncm?: string | null;
  detalhes?: DetalhesProduto;
  codigosAdicionais?: string[];
  codigo?: string | null;
  nome: string;
  descricao?: string | null;
  unidade_medida?: string | null;
  valor_venda?: number | null;
  valor_custo?: number | null;
  estoque_atual?: number | null;
  estoque_minimo?: number | null;
  ativo?: boolean | null;
}

@Injectable({
  providedIn: 'root'
})
export class ProdutoService {
  private httpClient = inject(HttpClient);
  private url = `${environment.apiUrl}`;

  public cadastrar(payload: ProdutoPayload): Observable<number> {
    return this.httpClient.post<number>(`${this.url}/produtos/cadastrar`, payload, this.httpOptions).pipe(catchError(this.handleError));
  }

  opcoes(tipo: TipoOpcaoProduto | 'fornecedores') {
    return this.httpClient.get<string[]>(`${this.url}/produtos/${tipo}`, this.httpOptions);
  }

  criarOpcao(tipo: TipoOpcaoProduto, nome: string) {
    return this.httpClient.post<{ nome: string }>(`${this.url}/produtos/${tipo}`, { nome }, this.httpOptions);
  }

  salvarFicha(id: number, codigosAdicionais: string[], ncm: string, detalhes: DetalhesProduto, complemento: string, edicao: EdicaoProduto) {
    return this.httpClient.put<void>(`${this.url}/produtos/${id}/ficha`,
      { codigosAdicionais, ncm, detalhes, complemento, edicao }, this.httpOptions);
  }

  public atualizar(payload: ProdutoPayload): Observable<any> {
    return this.httpClient.put<any>(`${this.url}/produtos/atualizar`, payload, this.httpOptions).pipe(catchError(this.handleError));
  }

  public listar(page: number, limit: number, pesquisa = '', ordem = ''): Observable<ListaPaginada<Produto>> {
    return this.httpClient.get<ListaPaginada<Produto>>(`${this.url}/produtos/listar`, { ...this.httpOptions, params: { ...(ordem ? { ordem } : {}), page, limit, pesquisa } }).pipe(catchError(this.handleError));
  }

  public listarAtivos(): Observable<Produto[]> {
    return this.httpClient.get<Produto[]>(`${this.url}/produtos/listar-ativos`, this.httpOptions).pipe(catchError(this.handleError));
  }

  public listarEmFalta(): Observable<Produto[]> {
    return this.httpClient.get<Produto[]>(`${this.url}/produtos/listar-em-falta`, this.httpOptions).pipe(catchError(this.handleError));
  }

  public buscarPorCodigo(codigo: number): Observable<Produto> {
    return this.httpClient.get<Produto>(`${this.url}/produtos/buscar-por-codigo/${codigo}`, this.httpOptions).pipe(catchError(this.handleError));
  }

  public excluir(id: number): Observable<any> {
    return this.httpClient.delete<any>(`${this.url}/produtos/excluir/${id}`, this.httpOptions).pipe(catchError(this.handleError));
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
