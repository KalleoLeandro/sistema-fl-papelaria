import { DestroyRef, Injectable, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Observable, auditTime, filter, share, switchMap, take, timer } from 'rxjs';
import { environment } from '@environments/environment';

type Canal = 'equipe' | 'portal';

@Injectable({ providedIn: 'root' })
export class AtualizacoesService {
  readonly equipe = this.conectar('/eventos');
  readonly portal = this.conectar('/portal/eventos');

  private conectar(rota: string): Observable<string[] | null> {
    return new Observable<string[] | null>(subscriber => {
      let fonte: EventSource | undefined;
      let conectado = false;

      const abrir = () => {
        if (typeof EventSource === 'undefined') return;
        fonte = new EventSource(environment.apiUrl + rota, { withCredentials: true });
        fonte.onopen = () => {
          conectado = true;
          subscriber.next(null);
        };
        fonte.onerror = () => { conectado = false; };
        fonte.addEventListener('alteracoes', evento => {
          try {
            const modulos: unknown = JSON.parse((evento as MessageEvent<string>).data);
            if (Array.isArray(modulos) && modulos.every(modulo => typeof modulo === 'string')) {
              subscriber.next(modulos);
            }
          } catch {
            // Uma mensagem incompleta pode ser recuperada na proxima consulta.
          }
        });
      };

      abrir();
      const consulta = timer(30000, 30000).subscribe(() => {
        if (conectado) return;
        subscriber.next(null);
        if (fonte && fonte.readyState === EventSource.CLOSED) abrir();
      });
      return () => {
        fonte?.close();
        consulta.unsubscribe();
      };
    }).pipe(share());
  }
}

/** Capture o ciclo de vida da tela durante a injeção do componente. */
export function atualizacaoDaTela() {
  const servico = inject(AtualizacoesService);
  const cicloDeVida = inject(DestroyRef);
  return (
    modulos: string[],
    atualizar: () => void,
    podeAtualizar: () => boolean = () => true,
    canal: Canal = 'equipe'
  ) => servico[canal].pipe(
    filter(alterados => alterados === null || modulos.length === 0 || modulos.some(modulo => alterados.includes(modulo))),
    auditTime(200),
    switchMap(() => timer(0, 500).pipe(filter(podeAtualizar), take(1))),
    takeUntilDestroyed(cicloDeVida)
  ).subscribe(atualizar);
}
