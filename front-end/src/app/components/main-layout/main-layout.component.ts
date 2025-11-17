import { CommonModule } from '@angular/common';
import { AfterViewInit, Component, ElementRef, inject, OnInit, Renderer2 } from '@angular/core';
import { RouterOutlet, RouterLink, RouterLinkActive, Router } from '@angular/router';
import { LoginService } from '@services/login.service';

@Component({
  selector: 'app-main-layout',
  imports: [CommonModule, RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './main-layout.component.html',
  styleUrl: './main-layout.component.css'
})
export class MainLayoutComponent implements OnInit, AfterViewInit {

  public route = inject(Router);
  public userName: string = sessionStorage.getItem('userName') || '';
  public token: string = sessionStorage.getItem('token') || '';
  public perfil: string = '';
  public loginService = inject(LoginService);

  constructor(private el: ElementRef, private renderer: Renderer2) { }

  ngOnInit(): void {
    this.loginService.getPerfil(this.token).subscribe({
      next: (response) => {
        this.perfil = response.role;
      },
      error: (error) => {
        console.log(error);
      }
    })
  }

  ngAfterViewInit(): void {
    const sidebarToggle = this.el.nativeElement.querySelector('#sidebarToggle');
    const sideNav = this.el.nativeElement.querySelector('#layoutSidenav_nav');
    const content = this.el.nativeElement.querySelector('#layoutSidenav_content');
    if (sidebarToggle) {
      if (localStorage.getItem('sb|sidebar-toggle') === 'true') {
        document.body.classList.add('sb-sidenav-toggled');
      }

      this.renderer.listen(sidebarToggle, 'click', (event: Event) => {
        event.preventDefault();
        document.body.classList.toggle('sb-sidenav-toggled');
        localStorage.setItem('sb|sidebar-toggle', String(document.body.classList.contains('sb-sidenav-toggled')));
      });
      if (content) {
        this.renderer.listen(content, 'click', () => {          
          if (document.body.classList.contains('sb-sidenav-toggled')) {
            document.body.classList.remove('sb-sidenav-toggled');
            localStorage.setItem('sb|sidebar-toggle', 'false');
          }
        });
      }
    }
  }

  public sair() {
    sessionStorage.clear();
    this.route.navigate(['/login']);
  }
}
