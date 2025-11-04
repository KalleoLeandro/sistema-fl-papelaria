export interface Atendimento {
    id: number;
    id_equipamento: number;
    data_inicio: Date;
    data_fim: Date;
    solicitante: string;
    executor: string;
    descricao: string;
}