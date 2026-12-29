import { HttpErrorResponse } from '@angular/common/http';
import { getHttpErrorMessage } from '@utils/http-error.util';

export function mensagemErroStatus(erro: HttpErrorResponse): string {
  const aviso = 'Não foi possível alterar o status da OS. Tente novamente.';
  if (erro.status >= 400 && erro.status < 500) {
    return getHttpErrorMessage({ error: erro.error }, aviso);
  }
  return aviso;
}
