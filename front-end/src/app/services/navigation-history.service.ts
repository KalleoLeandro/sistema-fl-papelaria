import { Injectable, inject } from '@angular/core';
import { NavigationEnd, Router } from '@angular/router';
import { filter } from 'rxjs/operators';

@Injectable({
  providedIn: 'root'
})
export class NavigationHistoryService {
  private readonly router = inject(Router);
  private previousUrl: string | null = null;
  private currentUrl: string | null = this.router.lastSuccessfulNavigation?.finalUrl?.toString() ?? null;
  private origemOs: string | null = null;

  constructor() {
    this.router.events
      .pipe(filter((event): event is NavigationEnd => event instanceof NavigationEnd))
      .subscribe((event) => {
        const destino = event.urlAfterRedirects;
        if (destino === this.currentUrl) return;
        if (this.ehListaOs(destino)) {
          this.origemOs = destino;
        } else if (!this.ehFluxoOs(destino)) {
          this.origemOs = null;
        } else if (this.currentUrl && this.ehListaOs(this.currentUrl)) {
          // O serviço pode ser criado apenas ao abrir os detalhes pela primeira vez.
          this.origemOs = this.currentUrl;
        }
        this.previousUrl = this.currentUrl;
        this.currentUrl = event.urlAfterRedirects;
      });
  }

  private ehListaOs(url: string): boolean {
    return /^\/ordens-servico\/(quadro|listar)$/.test(url.split(/[?#]/)[0]);
  }

  private ehFluxoOs(url: string): boolean {
    return /^\/(ordens-servico\/detalhes|comercial\/(orcamento|orcamentos\/(editar|detalhes)|pdv|vendas\/(editar|detalhes)))(\/|$)/.test(url.split(/[?#]/)[0]);
  }

  public voltarDosDetalhesOs(): Promise<boolean> {
    return this.router.navigateByUrl(this.origemOs ?? '/ordens-servico/listar');
  }

  public navigateBack(fallbackUrl: string, fallbackCommands?: Array<string | number>): Promise<boolean> {
    if (this.previousUrl && this.previousUrl !== this.currentUrl) {
      return this.router.navigateByUrl(this.previousUrl);
    }

    if (fallbackCommands?.length) {
      return this.router.navigate(fallbackCommands);
    }

    return this.router.navigateByUrl(fallbackUrl);
  }
}
