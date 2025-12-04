import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { FormGroup, FormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink, RouterLinkActive } from '@angular/router';
import { Avulso } from '@models/avulso';
import { Empresa } from '@models/empresa';
import { AvulsoService } from '@services/avulso.service';

@Component({
  selector: 'app-detalhes',
  imports: [CommonModule, FormsModule],
  templateUrl: './detalhes.component.html',
  styleUrl: './detalhes.component.css'
})
export class DetalhesComponent {
  private router = inject(Router);
  private avulsoService = inject(AvulsoService);
  private activatedRoute = inject(ActivatedRoute);  
  private token: string = sessionStorage.getItem('token') || '';
  public perfil: string = sessionStorage.getItem('perfil') || '';
  public excluir: boolean = false;
  public resposta: string = '';
  private id: number = 0;
  public avulso: Avulso | undefined;   

   constructor() {
    this.id = this.activatedRoute.snapshot.paramMap.get('id') as unknown as number;    
    if (this.id != null && this.id != undefined) {
      this.carregarAtendimentoAvulso();
    }
  }

   public carregarAtendimentoAvulso() {
    this.avulsoService.buscarPorId(this.id, this.token).subscribe({
      next: (response) => {
        this.avulso = response;
      },
      error: (error) => {
        console.log(error);
      }
    })
  }

   public alterarAvulso() {
    this.router.navigate([`/avulsos/cadastrar`],
      { queryParams: { id: this.id } }
    )
  }

  public modalExcluirAvulso() {
    this.excluir = true;    
    this.resposta = "Tem certeza que deseja excluir esse atendimento(Essa operação é irreversível)?";
    document.getElementById("botaoModal")?.click();
  }

  public excluirAvulso() {
    this.excluir = false;
    this.avulsoService.excluirAvulso(this.id, this.token).subscribe({
      next: (response: any) => {
        this.resposta = "Atendimento avulso excluído com sucesso.";        
      },
      error: (error: any) => {
        console.log(error);
        this.resposta = "Erro ao excluir o atendimento avulso!";
      },
    });
  }

  public redirecionar() {
    if (!this.resposta.includes("Erro") && this.excluir === false) {
      this.router.navigate([`/avulsos/listar`]
      )
    }
  }

}
