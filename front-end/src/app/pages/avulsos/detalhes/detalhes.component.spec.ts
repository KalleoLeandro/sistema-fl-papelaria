import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter,Router } from '@angular/router';

import { DetalhesComponent } from './detalhes.component';

describe('DetalhesComponent', () => {
  let component: DetalhesComponent;
  let fixture: ComponentFixture<DetalhesComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [DetalhesComponent],
      providers: [provideHttpClient(), provideRouter([])]
    })
    .compileComponents();

    fixture = TestBed.createComponent(DetalhesComponent);
    component = fixture.componentInstance;
    spyOn(TestBed.inject(Router),'navigate').and.resolveTo(true);
    fixture.detectChanges();
  });

  it('nao abre modal de pagamento sem tentativa de concluir', () => {
    const elemento = fixture.nativeElement as HTMLElement;
    expect(elemento.textContent).not.toContain('Mudar Status');
    expect(elemento.textContent).not.toContain('Salvar Status');
    expect(elemento.querySelector('#modalMotivoCancelamento')).toBeNull();
    expect(elemento.querySelector('#modalCobrancaFinalizacao')).toBeNull();
    expect(elemento.querySelector('.details-actions select')).toBeNull();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
  it('abre venda apenas ao tentar Concluido a partir de Finalizado', () => {
    component.avulso = {id:15,status_atendimento:3,total:100} as any;
    component.perfil='ADMIN'; component.mudarStatus(6);
    expect(TestBed.inject(Router).navigate).toHaveBeenCalled();
    expect(component.avulso!.status_atendimento).toBe(3);
  });
  it('nao permite pular Finalizado nem permite USER concluir', () => {
    component.avulso = {id:15,status_atendimento:2,total:100} as any;
    component.perfil='ADMIN';component.mudarStatus(6);expect(TestBed.inject(Router).navigate).not.toHaveBeenCalled();
    component.avulso!.status_atendimento=3;component.perfil='USER';component.mudarStatus(6);expect(TestBed.inject(Router).navigate).not.toHaveBeenCalled();
  });
});
