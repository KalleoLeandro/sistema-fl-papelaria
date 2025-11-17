export interface Avulso {
    id: number;    
    nome_cliente: string;
    tipo_pessoa: string;
    cpf_cnpj: string;
    data_inicio: Date;
    data_fim: Date;    
    executor: string;
    descricao: string;
    valor_servico: number;
}