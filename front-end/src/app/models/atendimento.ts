export interface Atendimento {
    id: number;
    id_empresa: number;
    id_executor: number;
    data_inicio: Date;
    data_fim: Date;
    solicitante: string;
    executor: string;
    valor_servico: number;
    descricao: string;
}