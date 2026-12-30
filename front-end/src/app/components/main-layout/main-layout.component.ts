import { TemaSistemaService } from '@services/tema-sistema.service';
import { TemaComponent } from '@components/tema.component';
import { CdkDrag, CdkDragDrop, CdkDropList, moveItemInArray } from '@angular/cdk/drag-drop';
import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, ElementRef, HostListener, OnDestroy, OnInit, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDividerModule } from '@angular/material/divider';
import { MatListModule } from '@angular/material/list';
import { MatMenuModule } from '@angular/material/menu';
import { MatSidenavModule } from '@angular/material/sidenav';
import { MatToolbarModule } from '@angular/material/toolbar';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { LoginService } from '@services/login.service';
import { MenuService } from '@services/menu.service';
import { Notificacao, NotificacaoService } from '@services/notificacao.service';
import { ToastService } from '@services/toast.service';
import { Subscription, forkJoin, timer } from 'rxjs';
import { atualizacaoDaTela } from '@services/atualizacoes.service';

@Component({
  selector: 'app-main-layout',
  imports: [
    CdkDrag,
    CdkDropList,
    TemaComponent,
    CommonModule,
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
    MatButtonModule,
    MatDividerModule,
    MatListModule,
    MatMenuModule,
    MatSidenavModule,
    MatToolbarModule
  ],
  templateUrl: './main-layout.component.html',
  styleUrl: './main-layout.component.css'
})
export class MainLayoutComponent implements OnInit, OnDestroy {
  readonly identidade = inject(TemaSistemaService).atual;
  private readonly acompanhar = atualizacaoDaTela();
  private readonly changeDetectorRef = inject(ChangeDetectorRef);
  private readonly elementRef = inject(ElementRef<HTMLElement>);
  public route = inject(Router);
  public userName: string = sessionStorage.getItem('userName') || '';
  public perfil: string = sessionStorage.getItem('perfil') || '';
  public loginService = inject(LoginService);
  private readonly menuService = inject(MenuService);
  public notificacaoService = inject(NotificacaoService);
  public toastService = inject(ToastService);
  public isMobile = false;
  public sidebarOpened = true;
  public cadastrosExpanded = this.cadastroAtivo;
  public readonly exibirContratosNoMenu = false;
  public get configAtivo(): boolean { return this.route.url.startsWith('/config/'); }
  public configExpanded = this.configAtivo;
  public readonly config = [
    { label: 'Temas do sistema', icon: 'fa-palette', route: '/config/temas' },
    { label: 'Textos padrões de PDF', icon: 'fa-file-pdf', route: '/config/textos-pdf' }
  ];
  public comprasExpanded = this.comprasAtivo;
  public estoqueExpanded = this.estoqueAtivo;
  public ordensExpanded = this.route.url.startsWith('/ordens-servico');
  public financeiroExpanded = this.route.url.startsWith('/financeiro') || this.route.url.startsWith('/caixa');
  public notificacoes: Notificacao[] = [];
  public quantidadeNaoLidas = 0;
  public notificationsOpen = false;
  private notificacoesSubscription?: Subscription;
  private notificacoesInicializadas = false;

  public menuItems = [
    { label: 'Agenda', icon: 'fa-calendar-days', route: 'agenda', roles: ['ADMIN', 'DEV', 'COMERCIAL', 'USER'] },
    { label: 'Cadastros', icon: 'fa-address-card', route: 'cadastros', roles: ['ADMIN', 'DEV', 'COMERCIAL', 'USER'] },
    { label: 'Compras', icon: 'fa-basket-shopping', route: 'compras', roles: ['ADMIN', 'DEV', 'COMERCIAL'] },
    { label: 'Config', icon: 'fa-gear', route: 'config', roles: ['ADMIN', 'DEV'] },
    { label: 'Dashboard', icon: 'fa-chart-line', route: 'dashboard', roles: ['ADMIN', 'DEV', 'COMERCIAL', 'USER'] },
    { label: 'Estoque', icon: 'fa-boxes-stacked', route: 'estoque', roles: ['ADMIN', 'DEV', 'COMERCIAL'] },
    { label: 'Financeiro', icon: 'fa-wallet', route: 'financeiro', roles: ['ADMIN', 'DEV', 'COMERCIAL'] },
    { label: 'Ordens de Serviço', icon: 'fa-clipboard-check', route: 'ordens-servico/listar', roles: ['ADMIN', 'DEV', 'COMERCIAL', 'USER'] },
    { label: 'Vendas', icon: 'fa-cart-shopping', route: 'comercial/vendas/listar', roles: ['ADMIN', 'DEV', 'COMERCIAL'] },
  ];

  public readonly cadastros = [
    { label: 'Clientes', icon: 'fa-address-book', route: '/clientes/listar', roles: ['ADMIN', 'DEV', 'COMERCIAL', 'USER'] },
    { label: 'Fornecedores', icon: 'fa-truck', route: '/fornecedores/listar', roles: ['ADMIN', 'DEV', 'COMERCIAL', 'USER'] },
    { label: 'Usuários', icon: 'fa-user-gear', route: '/usuarios/listar', roles: ['ADMIN', 'DEV'] }
  ];

  public readonly compras = [
    { label: 'Lista de compras', icon: 'fa-list', route: '/compras/listar' },
    { label: 'Importar XML', icon: 'fa-file-import', route: '/importar-xml' }
  ];

  public get comprasAtivo(): boolean {
    return /^\/(compras|importar-xml)(?:[/?#]|$)/.test(this.route.url);
  }

  public readonly estoque = [
    { label: 'Produtos', icon: 'fa-boxes-stacked', route: '/produtos/listar' },
    { label: 'Serviços', icon: 'fa-screwdriver-wrench', route: '/servicos/listar' }
  ];

  public get estoqueAtivo(): boolean {
    return /^\/(produtos|servicos)(?:[/?#]|$)/.test(this.route.url);
  }

  public get cadastroAtivo(): boolean {
    return /^\/(clientes|empresas|fornecedores|usuarios)(?:[/?#]|$)/.test(this.route.url);
  }

  public get menuVisivel() {
    return this.menuItems.filter(item => this.canAccess(item.roles));
  }

  public reordenarMenu(evento: CdkDragDrop<unknown>): void {
    if (evento.previousIndex === evento.currentIndex) return;
    const anterior = this.menuItems;
    const visiveis = this.menuVisivel;
    moveItemInArray(visiveis, evento.previousIndex, evento.currentIndex);
    // Itens sem permissão de acesso mantêm a posição.
    this.menuItems = anterior.map(item => this.canAccess(item.roles) ? visiveis.shift()! : item);
    this.menuService.salvarOrdem(this.menuItems.map(item => item.route)).subscribe({
      error: () => {
        this.menuItems = anterior;
        this.toastService.error('Não foi possível salvar a ordem do menu. Tente novamente.');
      }
    });
  }

  private aplicarOrdemMenu(ordem: string[]): void {
    // Itens novos, ainda ausentes da ordem gravada, ficam no fim.
    const posicao = (rota: string) => {
      const indice = ordem.indexOf(rota);
      return indice < 0 ? ordem.length : indice;
    };
    this.menuItems = [...this.menuItems].sort((a, b) => posicao(a.route) - posicao(b.route));
  }

  ngOnInit(): void {
    this.handleViewport();
    this.menuService.buscarOrdem().subscribe({
      next: ordem => this.aplicarOrdemMenu(ordem),
      error: () => { /* Mantém a ordem padrão. */ }
    });
    this.loginService.getPerfil().subscribe({
      next: (response) => {
        this.perfil = response.role;
        this.loginService.persistSessionMetadata(response);
      },
      error: (error) => {
        console.log(error);
      }
    });

    this.loginService.buscarPorToken().subscribe({
      next: (response) => {
        this.userName = response?.nome || this.userName;
        this.loginService.persistSessionMetadata({
          userName: this.userName,
          perfil: this.perfil
        });
      },
      error: (error) => {
        console.log(error);
      }
    });

    this.iniciarAtualizacaoNotificacoes();
  }

  ngOnDestroy(): void {
    this.notificacoesSubscription?.unsubscribe();
  }

  @HostListener('window:resize')
  handleViewport(): void {
    this.isMobile = window.innerWidth < 1024;
    this.sidebarOpened = !this.isMobile;
  }

  @HostListener('document:click', ['$event'])
  handleDocumentClick(event: MouseEvent): void {
    if (!this.notificationsOpen) {
      return;
    }

    const target = event.target as Node | null;
    const notificationsShell = this.elementRef.nativeElement.querySelector('.notifications-shell');
    if (notificationsShell && target && !notificationsShell.contains(target)) {
      this.notificationsOpen = false;
    }
  }

  public toggleSidebar(): void {
    this.sidebarOpened = !this.sidebarOpened;
  }

  public closeSidebarOnMobile(): void {
    if (this.isMobile) {
      this.sidebarOpened = false;
    }
  }

  public canAccess(itemRoles: string[]): boolean {
    return itemRoles.includes(this.perfil || 'USER');
  }

  public carregarNotificacoes(exibirToast = true): void {
    forkJoin({
      notificacoes: this.notificacaoService.listar(20),
      quantidade: this.notificacaoService.contarNaoLidas()
    }).subscribe({
      next: ({ notificacoes, quantidade }) => {
        const notificacoesNormalizadas = notificacoes ?? [];
        const novaQuantidade = quantidade?.quantidade ?? 0;
        if (this.notificacoesInicializadas && exibirToast && novaQuantidade > this.quantidadeNaoLidas) {
          const diferenca = novaQuantidade - this.quantidadeNaoLidas;
          this.toastService.info(
            diferenca === 1
              ? 'Você recebeu 1 nova notificação.'
              : `Você recebeu ${diferenca} novas notificações.`
          );
        }

        this.notificacoes = notificacoesNormalizadas;
        this.quantidadeNaoLidas = novaQuantidade;
        this.notificacoesInicializadas = true;
        this.changeDetectorRef.detectChanges();
      },
      error: (error) => {
        console.log(error);
        if (!exibirToast) {
          this.toastService.error('Não foi possível carregar as notificações. Tente novamente.');
        }
      }
    });
  }

  public toggleNotifications(event?: Event): void {
    event?.preventDefault();
    event?.stopPropagation();

    this.notificationsOpen = !this.notificationsOpen;
    if (this.notificationsOpen) {
      this.carregarNotificacoes(false);
    }
  }

  public notificacaoEstaLida(notificacao: Notificacao): boolean {
    return Boolean(notificacao?.lida);
  }

  public marcarNotificacaoComoLida(notificacao: Notificacao, event?: Event): void {
    event?.preventDefault();
    event?.stopPropagation();

    if (!notificacao?.id || notificacao.lida) {
      return;
    }

    this.notificacaoService.marcarComoLida(notificacao.id).subscribe({
      next: () => {
        const agora = new Date().toISOString();
        this.notificacoes = this.notificacoes.map((item) =>
          item.id === notificacao.id ? { ...item, lida: true, lida_em: item.lida_em ?? agora } : item
        );
        this.carregarNotificacoes(false);
      },
      error: (error) => {
        console.log(error);
        this.toastService.error('Não foi possível marcar a notificação como lida. Tente novamente.');
      }
    });
  }

  public marcarTodasComoLidas(event?: Event): void {
    event?.preventDefault();
    event?.stopPropagation();

    if (!this.quantidadeNaoLidas) {
      return;
    }

    this.notificacaoService.marcarTodasComoLidas().subscribe({
      next: () => {
        const agora = new Date().toISOString();
        this.notificacoes = this.notificacoes.map((item) => ({
          ...item, lida: true, lida_em: item.lida_em ?? agora
        }));
        this.quantidadeNaoLidas = 0;
        this.changeDetectorRef.detectChanges();
        this.carregarNotificacoes(false);
      },
      error: (error) => {
        console.log(error);
        this.toastService.error('Não foi possível marcar todas as notificações como lidas. Tente novamente.');
      }
    });
  }

  public sair(): void {
    this.loginService.logout().subscribe({
      next: () => {
        this.loginService.clearSessionMetadata();
        this.route.navigate(['/login']);
      },
      error: () => {
        this.loginService.clearSessionMetadata();
        this.route.navigate(['/login']);
      }
    });
  }

  private iniciarAtualizacaoNotificacoes(): void {
    this.acompanhar([], () => this.carregarNotificacoes());
    this.notificacoesSubscription = timer(0, 30000).subscribe(() => {
      this.carregarNotificacoes();
    });
  }
}
