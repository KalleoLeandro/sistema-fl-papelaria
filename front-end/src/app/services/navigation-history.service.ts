import { Injectable, inject } from '@angular/core';
import { NavigationEnd, Router } from '@angular/router';
import { filter } from 'rxjs/operators';

@Injectable({
  providedIn: 'root'
})
export class NavigationHistoryService {
  private readonly router = inject(Router);
  private previousUrl: string | null = null;
  private currentUrl: string | null = null;

  constructor() {
    this.router.events
      .pipe(filter((event): event is NavigationEnd => event instanceof NavigationEnd))
      .subscribe((event) => {
        this.previousUrl = this.currentUrl;
        this.currentUrl = event.urlAfterRedirects;
      });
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
