import { normalizarExecutores } from '@components/executores/executores.component';
import { CobrancaComponent } from '../cobranca/cobranca.component';
import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DragDropModule, CdkDragDrop, CdkDrag, CdkDropList } from '@angular/cdk/drag-drop';
import { MatButtonModule } from '@angular/material/button';
import { RouterLink } from '@angular/router';
import { Avulso } from '@models/avulso';
import { AvulsoService } from '@services/avulso.service';
import { ToastService } from '@services/toast.service';
import { StatusPipe } from 'app/pipes/status.pipe';
@Component({ selector: 'app-quadro', standalone: true,
    imports: [CobrancaComponent, CommonModule, FormsModule, DragDropModule, MatButtonModule, RouterLink, StatusPipe],
    templateUrl: './quadro.component.html', styleUrl: './quadro.component.css' })
export class QuadroComponent implements OnInit {
    private service = inject(AvulsoService);
    private toast = inject(ToastService);
    perfil = sessionStorage.getItem('perfil') || 'USER';
    podeReceber = (_drag: CdkDrag<Avulso>, destino: CdkDropList<number>): boolean => this.podeMoverPara(destino.data) && (destino.data !== 6 || _drag.data.status_atendimento === 3);
    podeMoverPara(status: number): boolean { return status !== 6 || this.perfil !== 'USER'; }
    colunas = [5, 1, 2, 3, 6, 4];
    ordens: Avulso[] = [];
    cobranca: Avulso | null = null;
    pesquisa = '';
    carregando = true;
    salvando = false;
    erro = false;
    pendente: {
        ordem: Avulso;
        status: number;
    } | null = null;
    motivo = '';
    ngOnInit(): void { this.carregar(); }
    carregar(): void { this.service.buscarQuadro().subscribe({ next: ordens => { this.ordens = ordens; this.carregando = false; this.erro = false; }, error: () => { this.carregando = false; this.erro = true; this.toast.error('Erro ao carregar o quadro.'); } }); }
    itens(status: number): Avulso[] { const termo = this.pesquisa.trim().toLocaleLowerCase('pt-BR'); return this.ordens.filter(o => o.status_atendimento === status && (!termo || [String(o.id), o.nome_cliente, this.executores(o)].some(v => v?.toLocaleLowerCase('pt-BR').includes(termo)))); }
    total(status: number): number { return this.itens(status).reduce((sum, o) => sum + (o.total || 0), 0); }
    executores(o: Avulso): string { try {
        const lista = JSON.parse(o.executores || '[]');
        return Array.isArray(lista) ? normalizarExecutores(lista).map(e => e.nome + (e.principal ? ' (principal)' : ' (secundario)')).join(', ') : '';
    }
    catch {
        return '';
    } }
    soltar(event: CdkDragDrop<number>, status: number): void { this.mover(event.item.data as Avulso, status); }
    mover(ordem: Avulso, status: number): void {
        if (!this.podeMoverPara(status)) { this.toast.error('Seu perfil nao permite concluir ordens de servico.'); return; }
        if (this.salvando || ordem.status_atendimento === status)
            return;
        if (status === 6) {
            if (ordem.status_atendimento !== 3) { this.toast.error('A OS precisa estar em Finalizado antes de pagar.'); return; }
            this.salvando = true;
            this.abrirRecebimento(ordem.id);
            return;
        }
        this.pendente = { ordem, status };
        this.motivo = '';
        if (status !== 4)
            this.confirmar();
    }
    private abrirRecebimento(id: number): void {
        this.service.buscarPorId(id).subscribe({
            next: atual => { this.salvando = false; if (atual.status_atendimento !== 3) { this.toast.error('O status da OS mudou. Atualize o quadro.'); this.carregar(); return; } this.cobranca = atual; },
            error: () => { this.salvando = false; this.toast.error('OS finalizada. Nao foi possivel abrir o pagamento; tente novamente.'); this.carregar(); }
        });
    }
    conclusaoConfirmada(): void {
        this.cobranca = null;
        this.toast.success('Pagamento registrado e OS concluida.');
        this.carregar();
    }
    cancelarRecebimento(): void { this.cobranca = null; this.carregar(); }
    confirmar(): void {
        if (!this.pendente || this.salvando || (this.pendente.status === 4 && !this.motivo.trim()))
            return;
        const { ordem, status } = this.pendente;
        if (status === 6 || !this.podeMoverPara(status)) { this.pendente = null; this.toast.error('Seu perfil nao permite concluir ordens de servico.'); return; }
        this.salvando = true;
        this.service.moverNoQuadro(ordem.id, status, this.motivo.trim()).subscribe({
            next: () => { this.salvando = false; this.pendente = null; this.toast.success('Ordem atualizada.'); this.carregar(); },
            error: () => { this.salvando = false; this.pendente = null; this.toast.error('Erro ao mover a ordem. Tente novamente.'); this.carregar(); }
        });
    }
}
