import { CommonModule } from '@angular/common';
import { Component, HostListener, inject, OnInit } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatDividerModule } from '@angular/material/divider';
import { MatListModule } from '@angular/material/list';
import { MatMenuModule } from '@angular/material/menu';
import { MatSidenavModule } from '@angular/material/sidenav';
import { MatToolbarModule } from '@angular/material/toolbar';
import { LoginService } from '@services/login.service';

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
export class MainLayoutComponent implements OnInit {
  public route = inject(Router);
  public userName: string = sessionStorage.getItem('userName') || '';
  public perfil: string = sessionStorage.getItem('perfil') || '';
  public loginService = inject(LoginService);
  public isMobile = false;
  public sidebarOpened = true;

  public readonly menuItems = [
    { label: 'Dashboard', icon: 'fa-chart-line', route: 'dashboard', roles: ['ADMIN', 'DEV', 'COMERCIAL', 'USER'] },
    { label: 'Agenda', icon: 'fa-calendar-days', route: 'agenda', roles: ['ADMIN', 'DEV', 'COMERCIAL', 'USER'] },
    { label: 'Empresas', icon: 'fa-industry', route: 'empresas/listar', roles: ['ADMIN', 'DEV', 'COMERCIAL', 'USER'] },
    { label: 'Ordens de Serviço', icon: 'fa-clipboard-check', route: 'avulsos/listar', roles: ['ADMIN', 'DEV', 'COMERCIAL', 'USER'] },
    { label: 'Usuários', icon: 'fa-user-gear', route: 'usuarios/listar', roles: ['ADMIN', 'DEV', 'COMERCIAL'] }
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
  }

  @HostListener('window:resize')
  handleViewport(): void {
    this.isMobile = window.innerWidth < 1024;
    this.sidebarOpened = !this.isMobile;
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
}
