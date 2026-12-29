import { Pipe, PipeTransform } from '@angular/core';

export function formatarCodigo(valor: unknown): string {
  const texto = String(valor ?? '').trim();
  return /^\d+$/.test(texto) ? texto.padStart(6, '0') : texto;
}

@Pipe({ name: 'codigoInterno', standalone: true })
export class CodigoInternoPipe implements PipeTransform {
  transform(valor: unknown): string {
    return formatarCodigo(valor);
  }
}
