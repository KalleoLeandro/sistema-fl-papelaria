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
import { Notificacao, NotificacaoService } from '@services/notificacao.service';
import { ToastService } from '@services/toast.service';
import { Subscription, forkJoin, timer } from 'rxjs';

@Component({
  selector: 'app-main-layout',
  imports: [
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
  private readonly changeDetectorRef = inject(ChangeDetectorRef);
  private readonly elementRef = inject(ElementRef<HTMLElement>);
  public route = inject(Router);
  public userName: string = sessionStorage.getItem('userName') || '';
  public perfil: string = sessionStorage.getItem('perfil') || '';
  public loginService = inject(LoginService);
  public notificacaoService = inject(NotificacaoService);
  public toastService = inject(ToastService);
  public isMobile = false;
  public sidebarOpened = true;
  public notificacoes: Notificacao[] = [];
  public quantidadeNaoLidas = 0;
  public notificationsOpen = false;
  private notificacoesSubscription?: Subscription;
  private notificacoesInicializadas = false;
  private readonly localReadNotificationIds = new Set<string>();

  public readonly menuItems = [
    { label: 'Dashboard', icon: 'fa-chart-line', route: 'dashboard', roles: ['ADMIN', 'DEV', 'COMERCIAL', 'USER'] },
    { label: 'Agenda', icon: 'fa-calendar-days', route: 'agenda', roles: ['ADMIN', 'DEV', 'COMERCIAL', 'USER'] },
    { label: 'Clientes', icon: 'fa-address-book', route: 'clientes/listar', roles: ['ADMIN', 'DEV', 'COMERCIAL', 'USER'] },
    { label: 'Ordens de Serviço', icon: 'fa-clipboard-check', route: 'avulsos/listar', roles: ['ADMIN', 'DEV', 'COMERCIAL', 'USER'] },
    { label: 'Vendas', icon: 'fa-cart-shopping', route: 'comercial/vendas/listar', roles: ['ADMIN', 'DEV', 'COMERCIAL'] },
    { label: 'Caixa', icon: 'fa-cash-register', route: 'caixa', roles: ['ADMIN', 'DEV'] },
    { label: 'Produtos', icon: 'fa-boxes-stacked', route: 'produtos/listar', roles: ['ADMIN', 'DEV', 'COMERCIAL'] },
    { label: 'Serviços', icon: 'fa-screwdriver-wrench', route: 'servicos/listar', roles: ['ADMIN', 'DEV', 'COMERCIAL'] },
    { label: 'Usuarios', icon: 'fa-user-gear', route: 'usuarios/listar', roles: ['ADMIN', 'DEV'] }
  ];

  ngOnInit(): void {
    this.handleViewport();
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
        const notificacoesNormalizadas = (notificacoes ?? []).map((item) =>
          this.localReadNotificationIds.has(item.id)
            ? { ...item, lida: true, lida_em: item.lida_em ?? new Date().toISOString() }
            : item
        );
        const quantidadeBackend = quantidade?.quantidade ?? 0;
        const quantidadeLocal = notificacoesNormalizadas.filter((item) => !item.lida).length;
        const novaQuantidade = Math.min(quantidadeBackend, quantidadeLocal);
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
    return Boolean(notificacao?.lida) || this.localReadNotificationIds.has(notificacao?.id ?? '');
  }

  public marcarNotificacaoComoLida(notificacao: Notificacao, event?: Event): void {
    event?.preventDefault();
    event?.stopPropagation();

    if (!notificacao?.id || notificacao.lida) {
      return;
    }

    const agora = new Date().toISOString();
    this.localReadNotificationIds.add(notificacao.id);

    this.notificacoes = this.notificacoes.map((item) =>
      item.id === notificacao.id ? { ...item, lida: true, lida_em: item.lida_em ?? agora } : item
    );
    this.quantidadeNaoLidas = Math.max(0, this.quantidadeNaoLidas - 1);
    this.changeDetectorRef.detectChanges();

    this.notificacaoService.marcarComoLida(notificacao.id).subscribe({
      next: () => {},
      error: (error) => {
        console.log(error);
      }
    });
  }

  public marcarTodasComoLidas(event?: Event): void {
    event?.preventDefault();
    event?.stopPropagation();

    if (!this.quantidadeNaoLidas) {
      return;
    }

    const agora = new Date().toISOString();
    this.notificacoes.forEach((item) => this.localReadNotificationIds.add(item.id));

    this.notificacoes = this.notificacoes.map((item) => ({
      ...item,
      lida: true,
      lida_em: item.lida_em ?? agora
    }));
    this.quantidadeNaoLidas = 0;
    this.changeDetectorRef.detectChanges();

    this.notificacaoService.marcarTodasComoLidas().subscribe({
      next: () => {},
      error: (error) => {
        console.log(error);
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
    this.notificacoesSubscription = timer(0, 30000).subscribe(() => {
      this.carregarNotificacoes();
    });
  }
}
