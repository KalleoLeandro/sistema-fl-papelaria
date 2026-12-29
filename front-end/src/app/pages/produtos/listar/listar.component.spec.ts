import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { OverlayContainer } from '@angular/cdk/overlay';
import { of } from 'rxjs';
import { ProdutoService } from '@services/produto.service';
import { ImagemService } from '@services/imagem.service';
import { ListarComponent } from './listar.component';

describe('Lista de produtos', () => {
  it('exibe cinco colunas, abre a prévia ao focar e edita ao clicar no nome', () => {
    const lista = [
      { codigo: '000001', nome: 'Papel', imagem_exibicao_id: 'foto' },
      { codigo: '000002', nome: 'Caneta azul ponta fina '.repeat(5) }
    ];
    TestBed.configureTestingModule({ providers: [
      provideRouter([]), provideHttpClient(),
      { provide: ProdutoService, useValue: { listar: () => of({ lista, total: 2 }) } },
      { provide: ImagemService, useValue: { urlConteudo: () => 'data:image/svg+xml,<svg xmlns="http://www.w3.org/2000/svg"/>' } }
    ] });
    const fixture = TestBed.createComponent(ListarComponent);
    fixture.detectChanges();
    const tabela = fixture.nativeElement.querySelector('table');
    const overlay = TestBed.inject(OverlayContainer).getContainerElement();
    const area = tabela.parentElement;
    area.style.width = '320px';
    const nomeLongo = tabela.rows[2].cells[1];
    expect(getComputedStyle(nomeLongo).whiteSpace).toBe('nowrap');
    expect(nomeLongo.clientWidth).toBeGreaterThan(area.clientWidth);
    expect(area.scrollWidth).toBeGreaterThan(area.clientWidth);
    area.scrollLeft = 40;
    expect(area.scrollLeft).toBe(40);
    expect(tabela.querySelectorAll('th').length).toBe(5);
    expect(tabela.querySelectorAll('.product-name').length).toBe(2);
    expect(tabela.querySelector('img')).toBeNull();
    const nome = tabela.querySelector('.product-name');
    nome.dispatchEvent(new MouseEvent('mouseenter'));
    fixture.detectChanges();
    expect(overlay.querySelector('img')?.alt).toBe('Papel');
    nome.dispatchEvent(new MouseEvent('mouseleave'));
    fixture.detectChanges();
    expect(overlay.querySelector('img')).toBeNull();
    const navegar = spyOn(TestBed.inject(Router), 'navigate');
    nome.click();
    expect(navegar).toHaveBeenCalledWith(['/produtos/codigo', '000001']);
    nome.dispatchEvent(new FocusEvent('focus'));
    fixture.detectChanges();
    expect(overlay.querySelector('img')?.alt).toBe('Papel');
    nome.dispatchEvent(new KeyboardEvent('keydown', {key: 'Escape'}));
    fixture.detectChanges();
    expect(overlay.querySelector('img')).toBeNull();

    const semFoto = nomeLongo.querySelector('.product-name');
    semFoto.dispatchEvent(new MouseEvent('mouseenter'));
    fixture.detectChanges();
    expect(overlay.querySelector('[role="tooltip"]')?.textContent).toContain('Sem imagem');
    expect(overlay.querySelector('img')).toBeNull();
    semFoto.dispatchEvent(new MouseEvent('mouseleave'));
    fixture.detectChanges();
    expect(overlay.querySelector('[role="tooltip"]')).toBeNull();
  });
});
