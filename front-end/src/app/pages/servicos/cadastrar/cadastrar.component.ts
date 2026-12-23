import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { CurrencyMaskModule } from 'ng2-currency-mask';
import { ActivatedRoute, Router } from '@angular/router';
import { FormSubmitLoaderComponent } from '@components/form-submit-loader/form-submit-loader.component';
import { NavigationHistoryService } from '@services/navigation-history.service';
import { ServicoPayload, ServicoComercialService } from '@services/servico-comercial.service';
import { ToastService } from '@services/toast.service';

@Component({
  selector: 'app-servicos-cadastrar',
  imports: [CommonModule, FormsModule, CurrencyMaskModule, MatButtonModule, MatCheckboxModule, MatFormFieldModule, MatInputModule, FormSubmitLoaderComponent],
  templateUrl: './cadastrar.component.html',
  styleUrl: './cadastrar.component.css'
})
export class CadastrarComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly navigationHistoryService = inject(NavigationHistoryService);
  private readonly servicoService = inject(ServicoComercialService);
  private readonly toastService = inject(ToastService);

  public codigo: number | null = null;
  public salvando = false;
  public readonly moneyMaskOptions = { prefix: 'R$ ', thousands: '.', decimal: ',', align: 'left', allowNegative: false };
  public form: ServicoPayload = {
    nome: '',
    descricao: '',
    valor_padrao: 0,
    ativo: true
  };

  ngOnInit(): void {
    const parametro = this.route.snapshot.paramMap.get('codigo');
    if (parametro === null) return;
    if (!/^[0-9]{1,10}$/.test(parametro) || Number(parametro) < 1 || Number(parametro) > 2147483647) {
      this.toastService.error('Código de serviço inválido.');
      this.voltar();
      return;
    }
    this.codigo = Number(parametro);
    this.carregar();
  }

  public salvar(): void {
    if (this.salvando) {
      return;
    }

    if (!this.form.nome?.trim()) {
      this.toastService.warning('Informe o nome do serviço.');
      return;
    }

    this.salvando = true;
    const request$ = this.codigo
      ? this.servicoService.atualizar({ ...this.form, codigo: this.codigo })
      : this.servicoService.cadastrar(this.form);

    request$.subscribe({
      next: () => {
        this.toastService.success(`Serviço ${this.codigo ? 'atualizado' : 'cadastrado'} com sucesso.`);
        this.router.navigate(['/servicos/listar']);
      },
      error: () => {
        this.salvando = false;
        this.toastService.error('Nao foi possivel salvar o serviço.');
      }
    });
  }

  public voltar(): void {
    this.navigationHistoryService.navigateBack('/servicos/listar');
  }

  private carregar(): void {
    if (!this.codigo) {
      return;
    }

    this.servicoService.buscarPorCodigo(this.codigo).subscribe({
      next: (response) => {
        const { nome, descricao, valor_padrao, ativo } = response;
        this.form = { nome, descricao, valor_padrao, ativo };
      },
      error: () => this.toastService.error('Nao foi possivel carregar o serviço.')
    });
  }
}
