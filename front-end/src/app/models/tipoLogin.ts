export enum Perfil {
    CLIENTE = 'CLIENTE',
    ADMIN = 'ADMIN',
    DEV = "DEV",
    COMERCIAL = "COMERCIAL",
    USER = "USER"
}

export const TiposLogin = [
    Perfil.ADMIN, Perfil.COMERCIAL, Perfil.DEV, Perfil.USER, Perfil.CLIENTE
]