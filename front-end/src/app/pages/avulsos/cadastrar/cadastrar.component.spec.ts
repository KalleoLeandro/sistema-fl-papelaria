import { MatDialog } from '@angular/material/dialog';
import { of } from 'rxjs';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideNativeDateAdapter } from '@angular/material/core';
import { provideRouter } from '@angular/router';
import { provideEnvironmentNgxMask } from 'ngx-mask';

import { CadastrarComponent } from './cadastrar.component';

describe('CadastrarComponent', () => {
  let component: CadastrarComponent;
  let fixture: ComponentFixture<CadastrarComponent>;

  it('limita os quatro textos pelo conteúdo visível sem contar a formatação', () => {
    for (const {chave} of component.camposOs) {
      const controle = component.cadastroForm.controls[chave];
      controle.setValue('<p><strong>' + 'a'.repeat(500) + '</strong></p>');
      expect(controle.valid).toBeTrue();
      controle.setValue('<p>' + 'a'.repeat(501) + '</p>');
      expect(controle.hasError('limiteOs')).toBeTrue();
      controle.setValue('<p>Texto</p>'.repeat(5));
      expect(controle.hasError('limiteOs')).toBeTrue();
      controle.setValue('<p>Texto</p>'.repeat(4));
      expect(controle.valid).toBeTrue();
    }
  });

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CadastrarComponent],
      providers: [provideHttpClient(), provideRouter([]), provideEnvironmentNgxMask(), provideNativeDateAdapter()]
    })
    .compileComponents();

    fixture = TestBed.createComponent(CadastrarComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('abre aguardando sem exigir horários e mostra as datas ao finalizar diretamente', () => {
    const form = component.cadastroForm;
    expect(component.exibirInicio).toBeFalse();
    expect(component.exibirFim).toBeFalse();
    expect(form.controls['data_inicio'].valid).toBeTrue();
    expect(form.controls['data_fim'].valid).toBeTrue();
    form.controls['status_atendimento'].setValue(2);
    expect(component.exibirInicio).toBeTrue();
    expect(component.exibirFim).toBeFalse();
    form.controls['status_atendimento'].setValue(3);
    expect(component.exibirInicio && component.exibirFim).toBeTrue();
    form.controls['status_atendimento'].setValue(1);
    component.vinculadaChamado = true;
    expect(component.exibirInicio && component.exibirFim).toBeTrue();
  });

  it('vincula a empresa selecionada pelo código e mantém o texto da OS', () => {
    const form = component.cadastroForm;
    form.patchValue({descricao: 'Falha no monitor'});
    expect(form.controls['codigo_cliente'].invalid).toBeTrue();
    spyOn(TestBed.inject(MatDialog), 'open').and.returnValue({
      afterClosed: () => of({id: -34, nome: 'Loja', documento: ''})
    } as any);
    component.selecionarCliente();
    fixture.detectChanges();
    expect(form.value.codigo_cliente).toBe(34);
    expect(form.value.tipo_pessoa).toBe('j');
    expect(form.value.descricao).toBe('Falha no monitor');
    expect(fixture.nativeElement.querySelector('a[href="/empresas/detalhes/34"]').textContent).toContain('LOJA');
    expect(fixture.nativeElement.querySelector('[formControlName="cpf_cnpj"]')).toBeNull();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
