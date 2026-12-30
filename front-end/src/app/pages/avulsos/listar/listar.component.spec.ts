import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';

import { ListarComponent } from './listar.component';

describe('ListarComponent', () => {
  let component: ListarComponent;
  let fixture: ComponentFixture<ListarComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ListarComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])]
    })
    .compileComponents();

    fixture = TestBed.createComponent(ListarComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('alinha os filtros e o botão conforme o espaço disponível', () => {
    const lista = fixture.nativeElement.querySelector('.os-lista') as HTMLElement;
    const filtros = lista.querySelector('.os-filtros') as HTMLElement;
    for (const [largura, linhas] of [[1480, 1], [800, 2], [340, 5]]) {
      lista.style.width = largura + 'px';
      const bases = Array.from(filtros.children, el => Math.round(el.getBoundingClientRect().bottom));
      expect(bases.length).toBe(5);
      expect(new Set(bases).size).toBe(linhas);
      expect(filtros.scrollWidth).toBeLessThanOrEqual(filtros.clientWidth);
    }
  });
});
