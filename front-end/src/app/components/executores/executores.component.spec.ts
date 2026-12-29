import { TestBed } from '@angular/core/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { ExecutoresComponent,normalizarExecutores } from './executores.component';
describe('ExecutoresComponent',()=>{
 let component:ExecutoresComponent;
 beforeEach(()=>{component=new ExecutoresComponent();component.usuarios=[{id:1,nome:'Ana'},{id:2,nome:'Bia'},{id:3,nome:'Caio'}];});
 it('preserva todos os legados e identifica o primeiro como principal',()=>{const lista=normalizarExecutores([{id:1,nome:'Ana'},{id:2,nome:'Bia'}]);expect(lista[0].principal).toBeTrue();expect(lista[1].principal).toBeFalse();expect(lista.length).toBe(2);});
 it('permite secundarios sem principal',()=>{const emitir=spyOn(component.valueChange,'emit');component.ngOnChanges();component.selecionarSecundarios([2]);expect(emitir).toHaveBeenCalledWith([{id:2,nome:'Bia',principal:false}]);});
 it('nao permite alterar o principal em edicao',()=>{component.value=[{id:1,nome:'Ana',principal:true},{id:2,nome:'Bia',principal:false}];component.edicao=true;component.ngOnChanges();component.selecionarPrincipal(3);expect(component.principalId).toBe(1);});
 it('permite substituir secundarios sem duplicar o principal',()=>{component.value=[{id:1,nome:'Ana',principal:true}];component.edicao=true;component.ngOnChanges();const emitir=spyOn(component.valueChange,'emit');component.selecionarSecundarios([1,3]);expect(emitir).toHaveBeenCalledWith([{id:1,nome:'Ana',principal:true},{id:3,nome:'Caio',principal:false}]);});
 it('preserva usuarios antigos ausentes da lista atual',()=>{component.value=[{id:9,nome:'Antigo',principal:true}];component.ngOnChanges();expect(component.opcoes.some(e=>e.id===9)).toBeTrue();});
 it('preserva nome de executor externo principal em edicao',()=>{component.value=[{id:0,nome:'Externo',principal:true}];component.edicao=true;component.ngOnChanges();component.alterarOutro('Outro');expect(component.outroNome).toBe('Externo');});
});

it('remove o secundário e protege o executor principal na edição', () => {
  const campo = new ExecutoresComponent();
  campo.edicao = true;
  campo.value = [{id: 1, nome: 'Ana', principal: true}, {id: 2, nome: 'Bia', principal: false}];
  campo.ngOnChanges();
  const emitir = spyOn(campo.valueChange, 'emit');
  campo.remover(1);
  expect(emitir).not.toHaveBeenCalled();
  campo.remover(2);
  expect(emitir).toHaveBeenCalledOnceWith([{id: 1, nome: 'Ana', principal: true}]);
});

it('mostra o × de remoção em vermelho nos dois temas', () => {
  TestBed.configureTestingModule({providers: [provideNoopAnimations()]});
  const fixture = TestBed.createComponent(ExecutoresComponent);
  fixture.componentRef.setInput('value', [{id: 1, nome: 'Ana'}]);
  fixture.detectChanges();
  const botao = fixture.nativeElement.querySelector('.selecionados button');
  botao.style.transition = 'none';
  const raiz = document.documentElement;
  const anterior = raiz.getAttribute('data-tema');
  try {
    raiz.setAttribute('data-tema', 'claro');
    expect(getComputedStyle(botao).color).toBe('rgb(204, 23, 23)');
    raiz.setAttribute('data-tema', 'escuro');
    expect(getComputedStyle(botao).color).toBe('rgb(255, 96, 96)');
  } finally {
    if (anterior === null) raiz.removeAttribute('data-tema');
    else raiz.setAttribute('data-tema', anterior);
  }
});
