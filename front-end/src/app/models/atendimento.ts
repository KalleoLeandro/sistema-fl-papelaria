export interface Atendimento {
    id: number;
    id_equipamento: number;
    data_inicio: Date;
    data_fim: Date;
    tipo_servico: string;
    descricao: string;
}