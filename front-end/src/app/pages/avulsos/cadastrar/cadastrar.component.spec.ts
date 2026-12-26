import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideNativeDateAdapter } from '@angular/material/core';
import { provideRouter } from '@angular/router';
import { provideEnvironmentNgxMask } from 'ngx-mask';

import { CadastrarComponent } from './cadastrar.component';

describe('CadastrarComponent', () => {
  let component: CadastrarComponent;
  let fixture: ComponentFixture<CadastrarComponent>;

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

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
