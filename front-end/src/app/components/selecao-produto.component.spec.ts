import { TestBed, fakeAsync, tick } from '@angular/core/testing';
import { OverlayContainer } from '@angular/cdk/overlay';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { SelecaoProdutoComponent } from './selecao-produto.component';

describe('Busca nas opções de produto', () => {
  for (const rotulo of ['Categoria', 'Marca', 'Fornecedor principal']) {
    it(rotulo + ' só confirma valores selecionados na lista', fakeAsync(() => {
      TestBed.configureTestingModule({providers: [provideNoopAnimations()]});
      const fixture = TestBed.createComponent(SelecaoProdutoComponent);
      fixture.componentRef.setInput('rotulo', rotulo);
      fixture.componentRef.setInput('opcoes', ['INFORMÁTICA', 'PAPELARIA']);
      fixture.componentRef.setInput('valor', 'PAPELARIA');
      fixture.detectChanges();
      const campo = fixture.nativeElement.querySelector('input') as HTMLInputElement;
      const editor = fixture.componentInstance;
      const digitar = (valor: string) => {
        campo.value = valor;
        campo.dispatchEvent(new Event('input'));
        fixture.detectChanges();
        tick();
      };
      campo.focus();
      digitar('não cadastrado');
      expect(editor.pendente).toBeTrue();
      expect(editor.valor()).toBe('PAPELARIA');
      digitar('informatica');
      expect(editor.filtradas()).toEqual(['INFORMÁTICA']);
      expect(editor.pendente).toBeTrue();
      const painel = TestBed.inject(OverlayContainer).getContainerElement();
      painel.querySelectorAll<HTMLElement>('mat-option')[1].click();
      fixture.detectChanges();
      tick();
      expect(editor.valor()).toBe('INFORMÁTICA');
      expect(editor.pendente).toBeFalse();
      digitar('sem cadastro');
      expect(editor.pendente).toBeTrue();
      digitar('');
      expect(editor.valor()).toBeNull();
      expect(editor.pendente).toBeFalse();
      digitar('   ');
      expect(campo.value).toBe('');
      expect(editor.pendente).toBeFalse();
      fixture.destroy();
    }));
  }
});
