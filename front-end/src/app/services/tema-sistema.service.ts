import { DOCUMENT } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { environment } from '@environments/environment';
import { firstValueFrom, timeout } from 'rxjs';

export const cores = {
  fundo: 'Fundo da página', painel: 'Cards e janelas', suave: 'Campos e áreas internas',
  texto: 'Texto principal', muted: 'Texto secundário', borda: 'Bordas', destaque: 'Destaque', link: 'Links e rótulos',
  cabecalho: 'Cabeçalho · início', cabecalhoFim: 'Cabeçalho · fim',
  menu: 'Menu · início', menuFim: 'Menu · fim', menuTexto: 'Texto do menu', menuDestaque: 'Ícones do menu',
  botao: 'Botão · início', botaoFim: 'Botão · fim', botaoTexto: 'Texto do botão',
  secundario: 'Botão secundário', secundarioTexto: 'Texto secundário do botão',
  perigo: 'Botão de exclusão', perigoTexto: 'Texto de exclusão'
};
export type Cor = keyof typeof cores;
export type Modo = 'claro' | 'escuro';
export type Paleta = Record<Cor, string>;
export interface Tema {
  titulo: string;
  tituloPdf: string;
  logo: string;
  logoLogin: string;
  logoPdf: string;
  claro: Partial<Paleta>;
  escuro: Partial<Paleta>;
}

export const padrao: Tema = {
  titulo: 'Sistema FL Papelaria', tituloPdf: 'FL Papelaria', logo: '', logoLogin: '', logoPdf: '',
  claro: {}, escuro: {}
};
const claro: Paleta = {
  fundo: '#f0f5fb', painel: '#ffffff', suave: '#f0f5fb', texto: '#142b46', muted: '#50647a',
  borda: '#d3dfeb', destaque: '#0067c4', link: '#0058ac', cabecalho: '#fffdf8', cabecalhoFim: '#e0edf8',
  menu: '#212529', menuFim: '#171a1d', menuTexto: '#ffffff', menuDestaque: '#56caff',
  botao: '#003985', botaoFim: '#006bc5', botaoTexto: '#ffffff', secundario: '#f0f5fb',
  secundarioTexto: '#004c96', perigo: '#b42338', perigoTexto: '#ffffff'
};
export const base = { claro, escuro: {
  ...claro, fundo: '#101b2a', painel: '#192637', suave: '#101b2a', texto: '#edf5ff',
  muted: '#b5c6da', borda: '#364a62', destaque: '#4dbaff', link: '#7aceff',
  cabecalho: '#575e65', cabecalhoFim: '#20374c', secundario: '#233750', secundarioTexto: '#ffffff'
} };

function rgb(hex: string): string {
  return [1, 3, 5].map(i => parseInt(hex.slice(i, i + 2), 16)).join(',');
}

function regras(modo: Modo, alteracoes: Partial<Paleta>): string {
  const p = {...base[modo]};
  for (const chave of Object.keys(cores) as Cor[]) {
    const valor = alteracoes[chave];
    if (valor && /^#[0-9a-f]{6}$/i.test(valor)) p[chave] = valor;
  }
  if (!Object.keys(alteracoes).length) return '';
  const raiz = modo === 'escuro' ? ':root[data-tema="escuro"]' : ':root:not([data-tema="escuro"])';
  return `${raiz} {
    --fl-blue-rgb:${rgb(p.destaque)}; --fl-link:${p.link}; --fl-panel-rgb:${rgb(p.painel)};
    --fl-soft:${p.suave}; --fl-ink:${p.texto}; --fl-muted:${p.muted}; --fl-line:${p.borda};
    --fl-action:linear-gradient(120deg,${p.botao},${p.botaoFim});
    --fl-action-hover:linear-gradient(120deg,${p.botaoFim},${p.botao});
    --fl-action-text:${p.botaoTexto}; --fl-action-secondary:${p.secundario};
    --fl-action-secondary-text:${p.secundarioTexto}; --fl-action-secondary-border:${p.secundarioTexto};
    --fl-action-danger:${p.perigo}; --fl-danger-label:${p.perigoTexto};
    --fl-action-danger-text:${p.perigo};
    --bs-body-color:${p.texto}; --bs-heading-color:${p.texto}; --bs-secondary-color:${p.muted};
    --bs-body-bg:${p.fundo}; --bs-border-color:${p.borda}; --bs-link-color-rgb:${rgb(p.link)};
    --mat-sys-primary:${p.link}; --mat-sys-on-surface:${p.texto}; --mat-sys-surface:${p.painel};
  }
  ${raiz} body { background:${p.fundo}; color:${p.texto}; }
  ${raiz} body .card-header::after { background:linear-gradient(90deg,${p.cabecalho},${p.cabecalhoFim});z-index:-1; }
  ${raiz} body .card-header {isolation:isolate;position:relative;}
  ${raiz} body :is(.sidebar-panel,.login-brand-panel,.login-shell) {
    --fl-blue:${p.menuDestaque}; --fl-blue-rgb:${rgb(p.menuDestaque)};
    background:linear-gradient(160deg,${p.menu},${p.menuFim});
  }
  ${raiz} body .sidebar-panel :is(.brand-title,.brand-kicker,.sidebar-menu-header span,.nav-section-toggle span,.nav-submenu a span,.nav-link-content span),
  ${raiz} body .login-brand-panel :is(h1,p,span,strong) { color:${p.menuTexto} !important; }
  ${raiz} body .table { --bs-table-color:${p.texto}; --bs-table-bg:${p.painel}; --bs-table-border-color:${p.borda}; }
  ${raiz} body .table :is(th,td) { color:${p.texto} !important; }
  ${raiz} body .card {background:${p.painel};color:${p.texto};border-color:${p.borda};}
  ${raiz} body .text-secondary {color:${p.muted} !important;}
  ${raiz} body .login-form-panel {color:${p.texto};}
  ${raiz} body :is(.form-control,.form-select,.mat-mdc-input-element,.mat-mdc-select-value) { color:${p.texto} !important; }
  ${raiz} body :is(.mat-mdc-dialog-surface,.modal-content,.mat-mdc-select-panel,.mat-mdc-autocomplete-panel) { background:${p.painel}; color:${p.texto}; }
  ${raiz} body .sidebar-panel i {color:${p.menuDestaque} !important;}
  ${raiz} body .card-header {color:${p.texto};}
  ${raiz} body :is(.form-label, .mat-mdc-form-field .mdc-floating-label) {color:${p.link} !important;}
  ${raiz} body .pagination {--bs-pagination-color:${p.link};--bs-pagination-bg:${p.painel};--bs-pagination-active-bg:${p.botao};}
  `;
}

@Injectable({providedIn: 'root'})
export class TemaSistemaService {
  private readonly documento = inject(DOCUMENT);
  readonly atual = signal<Tema>(padrao);
  readonly falha = signal(false);
  readonly url = environment.apiUrl + '/config/temas';

  async carregar(http: HttpClient) {
    try {
      const tema = await firstValueFrom(http.get<Tema>(this.url).pipe(timeout(6000)));
      this.aplicar(tema);
    } catch {
      this.falha.set(true);
    }
  }

  aplicar(tema: Tema) {
    let estilo = this.documento.getElementById('tema-sistema');
    if (!estilo) {
      estilo = this.documento.createElement('style');
      estilo.id = 'tema-sistema';
      this.documento.head.appendChild(estilo);
    }
    estilo.textContent = regras('claro', tema.claro) + regras('escuro', tema.escuro);
    this.documento.title = tema.titulo;
    const icone = this.documento.querySelector<HTMLLinkElement>('link[rel="icon"]');
    if (icone) icone.href = tema.logo || 'fl.png';
    this.atual.set(tema);
    this.falha.set(false);
  }
}
