import { Atendimento } from "./atendimento";

export interface ListaAtendimentoResponse {
    lista: Atendimento[];
    total: number;
}