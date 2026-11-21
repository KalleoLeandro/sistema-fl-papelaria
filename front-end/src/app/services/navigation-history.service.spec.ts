import { TestBed } from '@angular/core/testing';
import { Event as RouterEvent, NavigationEnd, Router } from '@angular/router';
import { Subject } from 'rxjs';

import { NavigationHistoryService } from './navigation-history.service';

describe('NavigationHistoryService', () => {
  let service: NavigationHistoryService;
  let routerEvents: Subject<RouterEvent>;
  let routerSpy: jasmine.SpyObj<Router>;

  beforeEach(() => {
    routerEvents = new Subject<RouterEvent>();
    routerSpy = jasmine.createSpyObj<Router>('Router', ['navigateByUrl', 'navigate'], {
      events: routerEvents.asObservable()
    });
    routerSpy.navigateByUrl.and.resolveTo(true);
    routerSpy.navigate.and.resolveTo(true);

    TestBed.configureTestingModule({
      providers: [
        NavigationHistoryService,
        { provide: Router, useValue: routerSpy }
      ]
    });

    service = TestBed.inject(NavigationHistoryService);
  });

  it('volta para a url anterior quando existir historico valido', async () => {
    routerEvents.next(new NavigationEnd(1, '/caixa', '/caixa'));
    routerEvents.next(new NavigationEnd(2, '/vendas', '/vendas'));

    await service.navigateBack('/dashboard');

    expect(routerSpy.navigateByUrl).toHaveBeenCalledOnceWith('/caixa');
    expect(routerSpy.navigate).not.toHaveBeenCalled();
  });

  it('usa comandos de fallback quando nao existe historico anterior', async () => {
    routerEvents.next(new NavigationEnd(1, '/caixa', '/caixa'));

    await service.navigateBack('/dashboard', ['/ordens-servico', 3]);

    expect(routerSpy.navigate).toHaveBeenCalledOnceWith(['/ordens-servico', 3]);
  });

  it('usa url de fallback quando nao ha comandos', async () => {
    await service.navigateBack('/dashboard');

    expect(routerSpy.navigateByUrl).toHaveBeenCalledOnceWith('/dashboard');
  });
});
