import { Component, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { base, cores, Cor, Modo, padrao, Tema, TemaSistemaService } from '@services/tema-sistema.service';
import { ToastService } from '@services/toast.service';

type Logo = 'logo' | 'logoLogin' | 'logoPdf';

@Component({
  standalone: true,
  imports: [FormsModule],
  templateUrl: './temas.component.html',
  styleUrl: './temas.component.css'
})
export class TemasComponent {
  readonly temas = inject(TemaSistemaService);
  private readonly http = inject(HttpClient);
  private readonly toast = inject(ToastService);
  readonly logos = [
    {id: 'logo', nome: 'Sistema e ícone da aba'},
    {id: 'logoLogin', nome: 'Login'},
    {id: 'logoPdf', nome: 'PDFs'}
  ] as const;
  readonly grupos: {nome: string; campos: Cor[]}[] = [
    {nome: 'Página e conteúdo', campos: ['fundo','painel','suave','texto','muted','borda','destaque','link']},
    {nome: 'Gradiente dos cabeçalhos', campos: ['cabecalho','cabecalhoFim']},
    {nome: 'Menu lateral e login', campos: ['menu','menuFim','menuTexto','menuDestaque']},
    {nome: 'Botões', campos: ['botao','botaoFim','botaoTexto','secundario','secundarioTexto','perigo','perigoTexto']}
  ];
  readonly cores = cores;
  modo: Modo = document.documentElement.dataset['tema'] === 'escuro' ? 'escuro' : 'claro';
  form = structuredClone(this.temas.atual());
  salvando = false;
  carregando = false;

  get paleta() { return {...base[this.modo], ...this.form[this.modo]}; }

  get alterado() { return JSON.stringify(this.form) !== JSON.stringify(this.temas.atual()); }

  alterar(campo: Cor, cor: string) {
    if (base[this.modo][campo] === cor) delete this.form[this.modo][campo];
    else this.form[this.modo][campo] = cor;
  }

  async tentarNovamente() {
    this.carregando = true;
    await this.temas.carregar(this.http);
    this.form = structuredClone(this.temas.atual());
    this.carregando = false;
  }

  async imagem(id: Logo, campo: HTMLInputElement) {
    const arquivo = campo.files?.[0];
    if (!arquivo) return;
    campo.value = '';
    if (!['image/png','image/jpeg','image/webp'].includes(arquivo.type) || arquivo.size > 5 * 1024 * 1024) {
      this.toast.warning('Escolha uma imagem PNG, JPEG ou WebP de até 5 MB.');
      return;
    }
    this.carregando = true;
    let bitmap: ImageBitmap | undefined;
    try {
      bitmap = await createImageBitmap(arquivo);
      const canvas = document.createElement('canvas');
      for (const limite of [512, 384, 256, 192]) {
        const escala = Math.min(1, limite / Math.max(bitmap.width, bitmap.height));
        canvas.width = Math.max(1, Math.round(bitmap.width * escala));
        canvas.height = Math.max(1, Math.round(bitmap.height * escala));
        canvas.getContext('2d')!.drawImage(bitmap, 0, 0, canvas.width, canvas.height);
        const png = canvas.toDataURL('image/png');
        if (png.length <= 300000) {
          this.form[id] = png;
          return;
        }
      }
      this.toast.warning('A imagem é muito grande. Selecione uma imagem menor.');
    } catch {
      this.toast.error('Não foi possível ler essa imagem.');
    } finally {
      bitmap?.close();
      this.carregando = false;
    }
  }

  restaurar() { this.form = structuredClone(padrao); }
  cancelar() { this.form = structuredClone(this.temas.atual()); }

  salvar() {
    if (this.salvando || this.carregando || this.temas.falha() || !this.alterado) return;
    const tema: Tema = {...this.form, titulo: this.form.titulo.trim(), tituloPdf: this.form.tituloPdf.trim()};
    if (!tema.titulo || !tema.tituloPdf) {
      this.toast.warning('Preencha os títulos do sistema e dos PDFs.');
      return;
    }
    this.salvando = true;
    this.http.put<void>(this.temas.url, tema, {withCredentials: true})
      .pipe(finalize(() => this.salvando = false)).subscribe({
        next: () => {
          this.temas.aplicar(structuredClone(tema));
          this.form = tema;
          this.toast.success('Tema salvo para todos os usuários.');
        },
        error: () => this.toast.error('Não foi possível salvar o tema. Suas alterações foram mantidas para nova tentativa.')
      });
  }
}
