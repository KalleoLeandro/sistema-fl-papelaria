import { DetalhesProduto } from '@models/detalhes-produto';
export interface CompraItem {
 ncm?: string | null;
  detalhes?: DetalhesProduto;
  codigosAdicionais?: string[];
 id_produto?:number;codigo:string;nome:string;descricao?:string;unidade_medida:string;quantidade:number;valor_unitario:number;valor_venda:number|null;estoque_minimo:number|null;
}
export interface CompraPayload {
 categoria?:string;
 origem?:'MANUAL'|'PRODUTO';
 id_fornecedor:number|null;data_compra:string;vencimento:string;numero_documento:string;chave_operacao:string;desconto:number;frete:number;outras_despesas:number;observacoes:string;ja_pago:boolean;data_pagamento:string|null;forma_pagamento:string|null;itens:CompraItem[];
}
export interface Compra {origem?:string;id:number;id_fornecedor:number|null;fornecedor_nome:string;data_compra:string;vencimento:string;numero_documento:string;subtotal:number;desconto:number;frete:number;outras_despesas:number;total:number;valor_pago:number;status:string;id_titulo_financeiro:number;observacoes:string;motivo_cancelamento?:string;criado_em:string;}
export interface CompraDetalhe {compra:Compra;itens:(CompraItem & {id:number;valor_total:number})[];}
export function chaveCompra(){return globalThis.crypto?.randomUUID?.()||'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g,c=>{const n=Math.floor(Math.random()*16);return (c==='x'?n:(n&3)|8).toString(16);});}
export function itemCompra():CompraItem{return {codigo:'',nome:'',descricao:'',unidade_medida:'UN',quantidade:1,valor_unitario:0,valor_venda:0,estoque_minimo:0};}
export function totalItemCompra(item:CompraItem){return Math.round(Math.round(Number(item.quantidade)*1000)*Math.round(Number(item.valor_unitario)*100)/1000)/100;}
