import { TestBed } from '@angular/core/testing';
import { Event, NavigationEnd, NavigationError, provideRouter, Router } from '@angular/router';
import { Subject } from 'rxjs';
import { ToastService } from '@services/toast.service';
import { AppComponent } from './app.component';

describe('AppComponent', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AppComponent],
      providers: [provideRouter([])],
    }).compileComponents();
  });

  it('should create the app', () => {
    const fixture = TestBed.createComponent(AppComponent);
    const app = fixture.componentInstance;
    expect(app).toBeTruthy();
  });

  it('should use the system title', () => {
    const fixture = TestBed.createComponent(AppComponent);
    const app = fixture.componentInstance;
    expect(app.title).toEqual('Sistema FL Papelaria');
  });

  it('should render toast component', () => {
    const fixture = TestBed.createComponent(AppComponent);
    fixture.detectChanges();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('app-toast')).not.toBeNull();
  });

  it('mostra um aviso no segundo erro de chunk e limpa a tentativa ao concluir a rota', () => {
    const eventos = new Subject<Event>();
    spyOnProperty(TestBed.inject(Router), 'events', 'get').and.returnValue(eventos);
    const toast = spyOn(TestBed.inject(ToastService), 'error');
    const rota = '/agenda/detalhes/7';
    const chave = 'recuperar-chunk:' + rota;
    sessionStorage.setItem(chave, '1');
    try {
      TestBed.createComponent(AppComponent);
      eventos.next(new NavigationError(1, rota, new Error('Failed to fetch dynamically imported module')));
      expect(toast).toHaveBeenCalled();
      eventos.next(new NavigationEnd(2, rota, rota));
      expect(sessionStorage.getItem(chave)).toBeNull();
    } finally {
      sessionStorage.removeItem(chave);
    }
  });
});
