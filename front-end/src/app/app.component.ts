import { Component, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationEnd, NavigationError, Router, RouterOutlet } from '@angular/router';
import { ToastComponent } from '@components/toast/toast.component';
import { ToastService } from '@services/toast.service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, ToastComponent],
  templateUrl: './app.component.html',
  styleUrl: './app.component.css'
})
export class AppComponent {
  title = 'Sistema FL Papelaria';

  constructor() {
    const toast = inject(ToastService);
    inject(Router).events.pipe(takeUntilDestroyed()).subscribe(event => {
      if (event instanceof NavigationEnd) {
        sessionStorage.removeItem('recuperar-chunk:' + event.url);
      }
      if (!(event instanceof NavigationError)
          || !/dynamically imported module|importing a module script failed|chunkloaderror|loading chunk/i.test(String(event.error))
          || !event.url.startsWith('/') || event.url.startsWith('//')) {
        return;
      }

      const chave = 'recuperar-chunk:' + event.url;
      if (sessionStorage.getItem(chave)) {
        toast.error('Não foi possível carregar a página. Atualize o navegador e tente novamente.');
        return;
      }
      sessionStorage.setItem(chave, '1');
      window.location.assign(window.location.origin + event.url);
    });
  }
}
