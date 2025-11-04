import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { Manutencao } from '@models/manutencao';
import { ManutencaoService } from '@services/manutencao.service';

@Component({
  selector: 'app-detalhes',
  imports: [CommonModule],
  templateUrl: './detalhes.component.html',
  styleUrl: './detalhes.component.css'
})
export class DetalhesComponent {

  private manutencaoService = inject(ManutencaoService);
  private activatedRoute = inject(ActivatedRoute);
  public manutencao: Manutencao | undefined;
  private id: number;

  constructor() {
    this.id = this.activatedRoute.snapshot.paramMap.get('id') as unknown as number;
    if (this.id != null && this.id != undefined) {
      this.carregarManutencaoPorId(this.id);
    }
  }

  public carregarManutencaoPorId(id: number) {
    this.manutencaoService.buscarPorId(id).subscribe({
      next: (response: Manutencao) => {
        this.manutencao = response;
      },
      error: (error: any) => {
        console.log(error);
      },
    })
  }
}
