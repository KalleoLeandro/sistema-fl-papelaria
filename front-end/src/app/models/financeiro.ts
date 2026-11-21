export interface FinanceiroConta {
 id_compra?:number|null;
 servicos_os_recebiveis?:boolean;
 origem_tipo:'MANUAL'|'VENDA'|'OS';origem_id:number;tipo:'PAGAR'|'RECEBER';descricao:string;entidade_nome:string;id_fornecedor:number|null;categoria:string;
 competencia:string;vencimento:string;valor:number;valor_bruto:number;desconto:number;cancelado:boolean;id_os:number|null;valor_baixado:number;saldo:number;situacao:string;
}
export interface FinanceiroMovimento {origem_tipo:string;origem_id:number;tipo:string;descricao:string;entidade_nome:string;categoria:string;data_movimento:string;valor:number;forma_pagamento:string;legado:boolean;id_baixa?:number;}
export interface FinanceiroContas {lista:FinanceiroConta[];total:number;hoje:string;resumo:{total:number;vencidos:number;vencem_hoje:number;a_vencer:number;baixado:number;};}
export interface FinanceiroTitulo {tipo:string;descricao:string;entidade_nome:string;id_fornecedor:number|null;categoria:string;competencia:string;vencimento:string;valor:number;observacoes:string;}
export interface FinanceiroBaixa {valor:number;data_pagamento:string;forma_pagamento:string;observacoes:string;}
export interface FinanceiroDetalhe {conta:FinanceiroConta;pagamentos:FinanceiroMovimento[];observacoes:string;historico_baixas?:{id:number;data_pagamento:string;valor:number;forma_pagamento:string;estornado:boolean;motivo_estorno?:string;}[];}
export interface FinanceiroFluxo {resumo:{saldo_anterior:number;entradas:number;saidas:number;saldo:number;saldo_previsto:number;a_receber:number;a_pagar:number;};diario:{data:string;entradas:number;saidas:number;a_receber:number;a_pagar:number;saldo:number;saldo_previsto:number;}[];movimentos:FinanceiroMovimento[];total:number;}
export interface FinanceiroDre {meses:string[];linhas:{codigo:string;descricao:string;tipo:string;valores:number[];total:number;}[];custos_estimados:number;custos_nao_informados:number;inicio:string;fim:string;}
export function dataFinanceiro(d:Date):string{return d.getFullYear()+'-'+String(d.getMonth()+1).padStart(2,'0')+'-'+String(d.getDate()).padStart(2,'0');}
export function periodoFinanceiro(){const hoje=new Date();return {inicio:dataFinanceiro(new Date(hoje.getFullYear(),hoje.getMonth(),1)),fim:dataFinanceiro(new Date(hoje.getFullYear(),hoje.getMonth()+1,0)),hoje:dataFinanceiro(hoje)};}
export function linkFinanceiro(origem:string,id:number):string[]{return origem==='OS'?['/ordens-servico/detalhes',String(id)]:['/comercial/vendas/detalhes',String(id)];}
