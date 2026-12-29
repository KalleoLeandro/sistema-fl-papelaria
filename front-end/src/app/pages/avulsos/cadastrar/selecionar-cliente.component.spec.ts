import { TestBed } from '@angular/core/testing';
import { MatDialog, MatDialogRef } from '@angular/material/dialog';
import { ComercialService } from '@services/comercial.service';
import { of } from 'rxjs';
import { SelecionarClienteComponent } from './selecionar-cliente.component';

describe('Seleção de cliente na OS', () => {
  it('busca CNPJ, abre o cadastro e devolve a empresa criada para a OS', () => {
    const documento = '12345678000190';
    const cliente = {id: -31, nome: 'LOJA', documento};
    const comercial = {
      buscarCliente: jasmine.createSpy().and.returnValue(of([])),
      buscarClientePorDocumento: jasmine.createSpy().and.returnValue(of(cliente))
    };
    const close = jasmine.createSpy();
    const open = jasmine.createSpy().and.returnValue({
      afterClosed: () => of({documento, tipo: 'j'})
    });
    spyOn(Storage.prototype, 'getItem').and.returnValue('ADMIN');
    TestBed.configureTestingModule({providers: [
      {provide: MatDialogRef, useValue: {close}},
      {provide: MatDialog, useValue: {open}},
      {provide: ComercialService, useValue: comercial}
    ]});
    const modal = TestBed.createComponent(SelecionarClienteComponent).componentInstance;
    modal.termo = '12.345.678/0001-90';
    modal.buscar();
    expect(comercial.buscarCliente).toHaveBeenCalledWith(modal.termo, 'j');
    expect(modal.aviso).toContain('não encontrado');
    modal.cadastrar();
    expect(open.calls.mostRecent().args[1].data).toEqual({nome: '', documento});
    expect(comercial.buscarClientePorDocumento).toHaveBeenCalledWith(documento, 'j');
    expect(close).toHaveBeenCalledWith(cliente);
  });
});
