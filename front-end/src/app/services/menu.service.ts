import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { environment } from '@environments/environment';

@Injectable({ providedIn: 'root' })
export class MenuService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/menu/ordem`;

  buscarOrdem() {
    return this.http.get<string[]>(this.url, { withCredentials: true });
  }

  salvarOrdem(itens: string[]) {
    return this.http.put<void>(this.url, itens, { withCredentials: true });
  }
}
