export interface Atendimento {
    id: number;
    id_os?:number|null;
    id_empresa: number;    
    data_inicio: Date;
    data_fim: Date;
    solicitante: string;
    executores: string;
    tipo_atendimento: string;
    valor_servico: number;
    status_atendimento: number;
    motivo_cancelamento: string;
    descricao: string;
    observacoes?: string;
}
