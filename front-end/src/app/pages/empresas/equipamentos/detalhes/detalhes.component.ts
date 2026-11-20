import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { ActivatedRoute, Router } from '@angular/router';
import { FormSubmitLoaderComponent } from '@components/form-submit-loader/form-submit-loader.component';

import { Equipamento } from '@models/equipamento';
import { EquipamentoService } from '@services/equipamento.service';
import { NavigationHistoryService } from '@services/navigation-history.service';
import { PdfExportService } from '@services/pdf-export.service';
import { ToastService } from '@services/toast.service';
import { getHttpErrorMessage } from '@utils/http-error.util';

@Component({
  selector: 'app-detalhes',
  imports: [CommonModule, MatButtonModule, FormSubmitLoaderComponent],
  templateUrl: './detalhes.component.html',
  styleUrl: './detalhes.component.css'
})
export class DetalhesComponent {
  private router = inject(Router);
  private equipamentoService = inject(EquipamentoService);
  private navigationHistoryService = inject(NavigationHistoryService);
  private pdfExportService = inject(PdfExportService);
  private activatedRoute = inject(ActivatedRoute);
  private toastService = inject(ToastService);

  public equipamento: Equipamento | undefined;
  public resposta = '';
  public excluir = true;
  private id_empresa = 0;
  public exportandoPdf = false;

  private id = 0;
  private idExcluir = 0;

  constructor() {
    this.id = this.activatedRoute.snapshot.paramMap.get('id') as unknown as number;
    this.id_empresa = this.activatedRoute.snapshot.queryParamMap.get('id_empresa') as unknown as number;

    if (this.id != null && this.id != undefined) {
      this.carregarEquipamento();
    }
  }

  public carregarEquipamento() {
    this.equipamentoService.buscarEquipamentoPorId(this.id).subscribe({
      next: (response: Equipamento) => {
        this.equipamento = response;
      },
      error: (error: any) => {
        console.log(error);
      }
    });
  }

  public alterarEquipamento() {
    this.router.navigate(
      ['/equipamentos/cadastrar'],
      { queryParams: { id_empresa: this.equipamento?.id_empresa, id: this.id } }
    );
  }

  public modalExcluirEquipamento() {
    const confirmou = window.confirm('Tem certeza que deseja excluir este equipamento? Essa operação é irreversível.');
    if (!confirmou) {
      return;
    }

    this.idExcluir = this.id;
    this.excluirEquipamento();
  }

  public excluirEquipamento() {
    this.equipamentoService.excluirEquipamento(this.idExcluir).subscribe({
      next: () => {
        this.toastService.success('Equipamento excluído com sucesso.');
        this.router.navigate(
          [`/empresas/detalhes/${this.id_empresa}`],
          { queryParams: { aba: 2 } }
        );
      },
      error: (error: any) => {
        console.log(error);
        this.toastService.error(getHttpErrorMessage(error, 'Erro ao excluir o equipamento!'));
      }
    });
  }

  public voltar(): void {
    this.navigationHistoryService.navigateBack(
      `/empresas/detalhes/${this.id_empresa}`,
      ['/empresas/detalhes', this.id_empresa]
    );
  }

  public exportarPdf() {
    if (this.exportandoPdf) {
      return;
    }

    const elemento = document.getElementById('equipamento-detalhes-pdf');
    this.exportandoPdf = true;
    this.pdfExportService.exportElementToPdf(
      elemento,
      `Equipamento - ${this.equipamento?.nome_maquina ?? 'Detalhes'}`
    ).catch((error) => {
      console.error('Erro ao exportar PDF do equipamento:', error);
      const message = error instanceof Error ? error.message : 'Nao foi possivel exportar o PDF.';
      this.toastService.error(message);
    }).finally(() => {
      this.exportandoPdf = false;
    });
  }
}
