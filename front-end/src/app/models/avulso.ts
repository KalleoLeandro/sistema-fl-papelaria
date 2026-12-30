export interface PagamentoAvulso {
    id?: number;
    data_pagamento?: string | Date | null;
    forma_pagamento?: string | null;
    valor_pago: number;
    troco?: number;
    observacoes?: string | null;
}

export interface Avulso {
    prioridade?:'BAIXA'|'MEDIA'|'ALTA';
    id_chamado?:number|null;
    titulo_chamado?: string;
    id: number;    
    codigo_cliente?: number | null;
    nome_cliente: string;
    tipo_pessoa: string;
    cpf_cnpj: string;
    ie?: string;
    razao_social: string;
    contato?: string;
    data_entrada?: string | null;
    data_inicio: Date | null;
    data_fim: Date | null;
    prazo_previsto?: string | null;
    tma_finalizado_em?: string | null;
    tma_segundos?: number | null;
    motivo_bloqueio?: string | null;
    executores: string; 
    descricao?: string;
    laudo_tecnico?: string;
    solucao_problema?: string;
    observacoes_cliente?: string;
    cep?: string;
    endereco?: string;
    numero?: number;
    complemento?: string;
    bairro?: string;
    cidade?: string;
    uf?: string;
    telefone?: string;
    celular?: string;
    email?: string;
    tipo_atendimento: string;
    forma_pagamento?: string;
    status_atendimento: number;
    motivo_cancelamento: string;
    observacoes?: string;
    deslocamento: number;
    valor_deslocamento: number;
    total: number;
    desconto_recebimento?: number;
    observacoes_recebimento?: string;
    pagamentos?: PagamentoAvulso[];
}
