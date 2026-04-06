import { ComponentFixture, TestBed } from '@angular/core/testing';
import { SimpleChange } from '@angular/core';
import { of, throwError } from 'rxjs';

import { Imagem } from '@models/imagem';
import { ImagemService } from '@services/imagem.service';
import { ToastService } from '@services/toast.service';
import { ImagemManagerComponent } from './imagem-manager.component';

describe('ImagemManagerComponent', () => {
  let component: ImagemManagerComponent;
  let fixture: ComponentFixture<ImagemManagerComponent>;
  let imagemServiceSpy: jasmine.SpyObj<ImagemService>;
  let toastServiceSpy: jasmine.SpyObj<ToastService>;

  const imagem: Imagem = {
    id: 'img-1',
    entityType: 'AVULSO',
    entityId: 10,
    categoria: 'ANTES',
    nomeArquivo: 'foto.png',
    contentType: 'image/png',
    tamanhoBytes: 2048,
    principal: true
  };

  beforeEach(async () => {
    imagemServiceSpy = jasmine.createSpyObj<ImagemService>('ImagemService', ['listar', 'upload', 'excluir', 'urlConteudo']);
    toastServiceSpy = jasmine.createSpyObj<ToastService>('ToastService', ['success', 'error', 'warning']);
    imagemServiceSpy.listar.and.returnValue(of([imagem]));
    imagemServiceSpy.upload.and.returnValue(of(imagem));
    imagemServiceSpy.excluir.and.returnValue(of(void 0));
    imagemServiceSpy.urlConteudo.and.callFake((id: string) => `/api/imagens/${id}/conteudo`);

    await TestBed.configureTestingModule({
      imports: [ImagemManagerComponent],
      providers: [
        { provide: ImagemService, useValue: imagemServiceSpy },
        { provide: ToastService, useValue: toastServiceSpy }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(ImagemManagerComponent);
    component = fixture.componentInstance;
    component.entityType = 'AVULSO';
    component.entityId = 10;
    component.categoria = 'ANTES';
  });

  it('carrega imagens ao mudar inputs e renderiza o estado', () => {
    component.ngOnChanges({
      entityId: new SimpleChange(null, 10, true)
    });
    fixture.detectChanges();

    expect(imagemServiceSpy.listar).toHaveBeenCalledOnceWith('AVULSO', 10, 'ANTES');
    expect(component.imagens).toEqual([imagem]);
    expect(component.carregando).toBeFalse();
    expect(fixture.nativeElement.textContent).toContain('Principal');
  });

  it('limpa imagens quando os dados obrigatorios nao foram informados', () => {
    component.imagens = [imagem];
    component.entityId = null;

    component.carregar();

    expect(component.imagens).toEqual([]);
    expect(imagemServiceSpy.listar).not.toHaveBeenCalled();
  });

  it('avisa quando tenta enviar arquivos antes de salvar o cadastro', () => {
    const input = { files: [new File(['x'], 'foto.png')], value: 'foto.png' };
    component.entityId = null;

    component.aoSelecionarArquivos({ target: input } as unknown as Event);

    expect(toastServiceSpy.warning).toHaveBeenCalledWith('Salve o cadastro antes de enviar imagens.');
    expect(input.value).toBe('');
  });

  it('envia arquivos selecionados, limpa input e recarrega a lista', () => {
    const input = { files: [new File(['x'], 'foto.png')], value: 'foto.png' };

    component.aoSelecionarArquivos({ target: input } as unknown as Event);

    expect(imagemServiceSpy.upload).toHaveBeenCalledWith({
      entityType: 'AVULSO',
      entityId: 10,
      categoria: 'ANTES',
      arquivo: input.files[0]
    });
    expect(toastServiceSpy.success).toHaveBeenCalledWith('Imagem enviada com sucesso.');
    expect(component.enviando).toBeFalse();
    expect(input.value).toBe('');
    expect(imagemServiceSpy.listar).toHaveBeenCalled();
  });

  it('exibe mensagem plural ao enviar mais de uma imagem', () => {
    const input = {
      files: [new File(['x'], 'foto-1.png'), new File(['y'], 'foto-2.png')],
      value: 'fotos'
    };

    component.aoSelecionarArquivos({ target: input } as unknown as Event);

    expect(toastServiceSpy.success).toHaveBeenCalledWith('Imagens enviadas com sucesso.');
    expect(imagemServiceSpy.upload).toHaveBeenCalledTimes(2);
  });

  it('trata erros de carregar e enviar imagens', () => {
    imagemServiceSpy.listar.and.returnValue(throwError(() => ({ error: { message: 'falha listar' } })));

    component.carregar();

    expect(component.carregando).toBeFalse();
    expect(toastServiceSpy.error).toHaveBeenCalled();

    const input = { files: [new File(['x'], 'foto.png')], value: 'foto.png' };
    imagemServiceSpy.upload.and.returnValue(throwError(() => ({ error: { message: 'falha upload' } })));

    component.aoSelecionarArquivos({ target: input } as unknown as Event);

    expect(component.enviando).toBeFalse();
    expect(input.value).toBe('');
    expect(toastServiceSpy.error).toHaveBeenCalled();
  });

  it('exclui imagem apos confirmacao e ignora quando usuario cancela', () => {
    spyOn(window, 'confirm').and.returnValues(false, true);

    component.excluir(imagem);
    expect(imagemServiceSpy.excluir).not.toHaveBeenCalled();

    component.excluir(imagem);
    expect(imagemServiceSpy.excluir).toHaveBeenCalledOnceWith('img-1');
    expect(toastServiceSpy.success).toHaveBeenCalledWith('Imagem excluída com sucesso.');
  });

  it('trata erro ao excluir imagem', () => {
    spyOn(window, 'confirm').and.returnValue(true);
    imagemServiceSpy.excluir.and.returnValue(throwError(() => ({ error: { message: 'falha excluir' } })));

    component.excluir(imagem);

    expect(toastServiceSpy.error).toHaveBeenCalled();
  });

  it('abre, fecha e formata dados da imagem', () => {
    spyOn(window, 'requestAnimationFrame').and.callFake((callback: FrameRequestCallback) => {
      callback(0);
      return 1;
    });

    component.abrirImagem(imagem);
    expect(component.imagemAberta).toBe(imagem);

    component.fecharImagem();
    expect(component.imagemAberta).toBeNull();
    expect(component.urlConteudo(imagem)).toBe('/api/imagens/img-1/conteudo');
    expect(component.formatarTamanho(900)).toBe('900 B');
    expect(component.formatarTamanho(2048)).toBe('2.0 KB');
    expect(component.formatarTamanho(2 * 1024 * 1024)).toBe('2.0 MB');
  });
});
