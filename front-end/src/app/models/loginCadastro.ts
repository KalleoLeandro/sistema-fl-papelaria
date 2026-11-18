export interface LoginCadastro {
    id: number;
    id_empresa?:number|null;
    nome: string;
    login: string;
    senha: string;
    perfil: string;
}