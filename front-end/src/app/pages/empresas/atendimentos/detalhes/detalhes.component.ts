import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { Atendimento } from '@models/atendimento';
import { AtendimentoService } from '@services/atendimento.service';

@Component({
  selector: 'app-detalhes',
  imports: [CommonModule],
  templateUrl: './detalhes.component.html',
  styleUrl: './detalhes.component.css'
})
export class DetalhesComponent {

  public atendimentoService = inject(AtendimentoService);
  private activatedRoute = inject(ActivatedRoute);
  private token: string = sessionStorage.getItem('token') || '';
  public atendimento: Atendimento | undefined;
   private id: number;
  
    constructor() {
      this.id = this.activatedRoute.snapshot.paramMap.get('id') as unknown as number;
      if (this.id != null && this.id != undefined) {
        this.carregarAtendimentoPorId(this.id);
      }
    }
  
    public carregarAtendimentoPorId(id: number) {
      this.atendimentoService.buscarPorId(id, this.token).subscribe({
        next: (response: Atendimento) => {
          this.atendimento = response;
        },
        error: (error: any) => {
          console.log(error);
        },
      })
    }

}
