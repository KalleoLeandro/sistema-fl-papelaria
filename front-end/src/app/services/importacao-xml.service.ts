import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { environment } from '@environments/environment';

export interface PessoaXml {
  nome: string;
  documento: string;
  fantasia: string | null;
  inscricaoEstadual: string | null;
  inscricaoMunicipal: string | null;
  email: string | null;
  endereco: { logradouro: string | null; numero: string | null; cidade: string | null; uf: string | null;
    cep: string | null; complemento: string | null; bairro: string | null; telefone: string | null };

}

export type TipoCadastroXml = 'CLIENTE' | 'FORNECEDOR';
export type TipoImportacaoXml = TipoCadastroXml | 'COMPRA';

export interface CadastroXml {
  pessoa: PessoaXml;
  id: number | null;
  empresa: boolean;
  existente: boolean;
}

export interface ItemXml {
  linha: number;
  codigo: string;
  codigoBarras: string | null;
  nome: string;
  unidade: string;
  quantidade: number;
  unitario: number;
  total: number;
}

export interface ProdutoCatalogoXml {
  codigo: string; nome: string; unidade: string;
  estoque: number; estoqueMinimo: number; valorVenda: number; ativo: boolean;
}

export interface PreviaXml {
  nota: {
    chave: string; numero: string; serie: string; emissao: string;
    fornecedor: PessoaXml; itens: ItemXml[]; total: number;
    parcelas: { numero: string | null; vencimento: string | null; valor: number }[];
  };
  fornecedorCadastrado: boolean;
  compraExistente: number | null;
  vencimento: string | null;
  associacoes: {
    linha: number;
    conflito: string | null;
    produto: ProdutoCatalogoXml | null;
    opcoes?: ProdutoCatalogoXml[];
  }[];
}

export interface ResultadoXml {
  compra: number;
  titulo: number | null;
  existente: boolean;
  status: string;
  vencimento: string;
}

@Injectable({ providedIn: 'root' })
export class ImportacaoXmlService {
  private readonly http = inject(HttpClient);
  private readonly url = environment.apiUrl + '/importacoes-xml';

  previaCadastro(arquivo: File, tipo: TipoCadastroXml) {
    const body = new FormData();
    body.append('arquivo', arquivo);
    return this.http.post<CadastroXml>(this.url + '/cadastros/' + tipo + '/previa', body, { withCredentials: true });
  }

  confirmarCadastro(arquivo: File, tipo: TipoCadastroXml, dados: PessoaXml) {
    const body = new FormData();
    body.append('arquivo', arquivo);
    body.append('dados', new Blob([JSON.stringify(dados)], { type: 'application/json' }));
    return this.http.post<CadastroXml>(this.url + '/cadastros/' + tipo + '/confirmar', body, { withCredentials: true });
  }

  previa(arquivo: File, codigosBarras?: Record<number, string>) {
    const body = new FormData();
    body.append('arquivo', arquivo);
    if (codigosBarras) {
      body.append('codigosBarras', new Blob([JSON.stringify(codigosBarras)], { type: 'application/json' }));
    }
    return this.http.post<PreviaXml>(this.url + '/previa', body, { withCredentials: true });
  }

  confirmar(arquivo: File, chave: string, vencimento: string, produtos: Record<number, number>, fornecedor: PessoaXml,
            nomes: Record<number, string>, valoresVenda: Record<number, number | null>, codigosBarras: Record<number, string>,
            estoquesMinimos: Record<number, number | null>) {
    const body = new FormData();
    body.append('arquivo', arquivo);
    body.append('dados', new Blob([JSON.stringify({ chave, vencimento, produtos, fornecedor, nomes, valoresVenda, codigosBarras, estoquesMinimos })], { type: 'application/json' }));
    return this.http.post<ResultadoXml>(this.url + '/confirmar', body, { withCredentials: true });
  }
}
