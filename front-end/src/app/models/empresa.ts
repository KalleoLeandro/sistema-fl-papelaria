export interface Empresa {
    id: number;
    tipo_pessoa: 'f' | 'j';
    nome_fantasia: string;
    razao_social: string;
    cnpj?: string;
    inscricao?: string;
    infraestrutura?: string;    
    possui_contrato: boolean;
    contato?: string;
    data_inicio?: Date | null;
    data_fim?: Date | null;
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
}
