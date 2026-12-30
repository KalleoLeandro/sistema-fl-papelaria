import { MatDialog } from '@angular/material/dialog';
import { ConfirmarRetomadaComponent } from '../confirmar-retomada.component';
import { CodigoInternoPipe, formatarCodigo } from '@utils/codigo';
import { mensagemErroStatus } from '../erro-status';
import { atualizacaoDaTela } from '@services/atualizacoes.service';
import { normalizarExecutores } from '@components/executores/executores.component';
import { CommonModule } from '@angular/common';
import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { interval } from 'rxjs';
import { FormsModule } from '@angular/forms';
import { DragDropModule, CdkDragDrop, CdkDrag, CdkDropList } from '@angular/cdk/drag-drop';
import { MatButtonModule } from '@angular/material/button';

import { getHttpErrorMessage } from '@utils/http-error.util';
import { Router,RouterLink } from '@angular/router';
import { Avulso } from '@models/avulso';
import { AvulsoService } from '@services/avulso.service';
import { ToastService } from '@services/toast.service';
import { StatusPipe } from 'app/pipes/status.pipe';
@Component({ selector: 'app-quadro', standalone: true,
    imports: [CodigoInternoPipe, CommonModule, FormsModule, DragDropModule, MatButtonModule, RouterLink, StatusPipe],
    templateUrl: './quadro.component.html', styleUrl: './quadro.component.css' })
export class QuadroComponent implements OnInit {
  private readonly acompanhar = atualizacaoDaTela();
    private dialog = inject(MatDialog);
    private service = inject(AvulsoService);
    private router = inject(Router);
    private toast = inject(ToastService);
    private readonly destroyRef = inject(DestroyRef);
    private readonly horarioDoPrazo = new Intl.DateTimeFormat('sv-SE', {
        timeZone: 'America/Sao_Paulo', dateStyle: 'short', timeStyle: 'medium'
    });
    private readonly agora = signal(this.horarioDoPrazo.format(new Date()).replace(' ', 'T'));
    perfil = sessionStorage.getItem('perfil') || 'USER';
    podeReceber = (_drag: CdkDrag<Avulso>, destino: CdkDropList<number>): boolean => this.podeMoverPara(destino.data) && (destino.data !== 6 || [3, 4].includes(_drag.data.status_atendimento));
    podeMoverPara(status: number): boolean { return status !== 6 || this.perfil !== 'USER'; }
    colunas = [5, 1, 2, 3, 6, 4];
    ordens: Avulso[] = [];

    pesquisa = '';
    carregando = true;
    salvando = false;
    erro = false;
    pendente: {
        ordem: Avulso;
        status: number;
    } | null = null;
    motivo = '';
    ordemParaBloquear: Avulso | null = null;
    motivoBloqueio = '';
    arrastandoQuadro = false;
    arrastandoOs = false;
    private arrasteQuadro: { pointerId: number; inicioX: number; scrollLeft: number } | null = null;

    iniciarArrasteQuadro(event: PointerEvent): void {
        const alvo = event.target as Element;
        const quadro = event.currentTarget as HTMLElement;
        if (event.pointerType !== 'mouse' || event.button !== 0 ||
            alvo.closest('.os-card, a, button, input, textarea, select, [role="button"]') ||
            event.clientY >= quadro.getBoundingClientRect().top + quadro.clientHeight) return;
        this.arrasteQuadro = { pointerId: event.pointerId, inicioX: event.clientX, scrollLeft: quadro.scrollLeft };
        this.arrastandoQuadro = true;
        quadro.setPointerCapture(event.pointerId);
        event.preventDefault();
    }

    arrastarQuadro(event: PointerEvent): void {
        const arraste = this.arrasteQuadro;
        if (!arraste || event.pointerId !== arraste.pointerId) return;
        if (event.buttons !== 1) { this.encerrarArrasteQuadro(event); return; }
        (event.currentTarget as HTMLElement).scrollLeft = arraste.scrollLeft - (event.clientX - arraste.inicioX);
        event.preventDefault();
    }

    encerrarArrasteQuadro(event: PointerEvent): void {
        if (this.arrasteQuadro?.pointerId !== event.pointerId) return;
        this.arrasteQuadro = null;
        this.arrastandoQuadro = false;
        const quadro = event.currentTarget as HTMLElement;
        if (quadro.hasPointerCapture(event.pointerId)) quadro.releasePointerCapture(event.pointerId);
    }
    ngOnInit(): void {
    this.acompanhar(['avulso', 'atendimento', 'vendas', 'orcamentos', 'portal'], () => this.carregar(), () => !this.salvando && !this.pendente && !this.ordemParaBloquear && !this.arrastandoOs && !this.arrastandoQuadro);
    this.carregar();
    interval(1000).pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => {
        this.agora.set(this.horarioDoPrazo.format(new Date()).replace(' ', 'T'));
    });
    }
    carregar(): void { this.service.buscarQuadro().subscribe({ next: ordens => { this.ordens = ordens; this.carregando = false; this.erro = false; }, error: () => { this.carregando = false; this.erro = true; this.toast.error('Erro ao carregar o quadro.'); } }); }
    itens(status: number): Avulso[] { const termo = this.pesquisa.trim().toLocaleLowerCase('pt-BR'); return this.ordens.filter(o => o.status_atendimento === status && (!termo || [formatarCodigo(o.id), o.nome_cliente, o.titulo_chamado, this.executores(o)].some(v => v?.toLocaleLowerCase('pt-BR').includes(termo)))); }
    executores(o: Avulso): string { try {
        const lista = JSON.parse(o.executores || '[]');
        return Array.isArray(lista) ? (normalizarExecutores(lista).find(e => e.principal)?.nome || '') : '';
    }
    catch {
        return '';
    } }
    podeBloquear(ordem: Avulso): boolean {
        return [1, 2, 5].includes(ordem.status_atendimento);
    }

    faixaPrazo(ordem: Avulso, agora = this.agora()): 'verde' | 'amarelo' | 'vermelho' | null {
        if (!this.podeBloquear(ordem) || !ordem.prazo_previsto) return null;

        const prazo = Date.parse(ordem.prazo_previsto + 'Z');
        const restante = prazo - Date.parse(agora + 'Z');
        const umDia = 24 * 60 * 60 * 1000;
        if (!Number.isFinite(restante)) return null;
        if (restante > 2 * umDia) return 'verde';
        return restante >= umDia ? 'amarelo' : 'vermelho';
    }

    nomePrioridade(prioridade: Avulso['prioridade']): string {
        return prioridade === 'ALTA' ? 'Alta' : prioridade === 'BAIXA' ? 'Baixa' : 'Média';
    }

    abrirBloqueio(ordem: Avulso): void {
        this.motivoBloqueio = '';
        this.ordemParaBloquear = ordem;
    }

    salvarBloqueio(): void {
        const ordem = this.ordemParaBloquear;
        const motivo = this.motivoBloqueio.trim();
        if (!ordem || !motivo || this.salvando) return;
        this.salvando = true;
        this.service.bloquear(ordem.id, motivo).subscribe({
            next: () => {
                this.salvando = false;
                this.ordemParaBloquear = null;
                this.carregar();
            },
            error: erro => {
                this.salvando = false;
                this.toast.error(getHttpErrorMessage(erro, 'Não foi possível bloquear a OS.'));
            }
        });
    }

    desbloquear(ordem: Avulso): void {
        if (this.salvando) return;
        this.salvando = true;
        this.service.desbloquear(ordem.id).subscribe({
            next: () => { this.salvando = false; this.carregar(); },
            error: erro => {
                this.salvando = false;
                this.toast.error(getHttpErrorMessage(erro, 'Não foi possível desbloquear a OS.'));
                this.carregar();
            }
        });
    }

    soltar(event: CdkDragDrop<number>, status: number): void { this.mover(event.item.data as Avulso, status); }
    mover(ordem: Avulso, status: number): void {
        if (!this.podeMoverPara(status)) { this.toast.error('Seu perfil nao permite concluir ordens de servico.'); return; }
        if (this.salvando || ordem.status_atendimento === status)
            return;
        if (ordem.status_atendimento === 4 && (status === 3 || status === 6)) {
            this.dialog.open(ConfirmarRetomadaComponent, {data: status, width: '440px'}).afterClosed().subscribe(ok => {
                if (ok !== true || this.salvando) return;
                this.pendente = {ordem, status};
                this.motivo = '';
                this.confirmar();
            });
            return;
        }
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
            next: atual => {
                if (atual.status_atendimento !== 3) {
                    this.salvando = false;
                    this.toast.error('O status da OS mudou. Atualize o quadro.');
                    this.carregar();
                    return;
                }
                const abrirPdv = () => {
                    this.salvando = false;
                    this.router.navigate(['/comercial/pdv'], {queryParams: {origemTipo: 'AVULSO', origemId: atual.id}});
                };
                if (!atual.id_chamado) return abrirPdv();
                this.service.concluirChamadoSemCobranca(atual.id).subscribe({
                    next: concluida => {
                        if (!concluida) return abrirPdv();
                        this.salvando = false;
                        this.toast.success('OS concluída sem cobrança.');
                        this.carregar();
                    },
                    error: erro => {
                        this.salvando = false;
                        this.toast.error(mensagemErroStatus(erro));
                        this.carregar();
                    }
                });
            },
            error: () => { this.salvando = false; this.toast.error('OS finalizada. Nao foi possivel abrir o pagamento; tente novamente.'); this.carregar(); }
        });
    }


    confirmar(): void {
        if (!this.pendente || this.salvando || (this.pendente.status === 4 && !this.motivo.trim()))
            return;
        const { ordem, status } = this.pendente;
        if ((status === 6 && ordem.status_atendimento !== 4) || !this.podeMoverPara(status)) { this.pendente = null; this.toast.error('Seu perfil nao permite concluir ordens de servico.'); return; }
        this.salvando = true;
        this.service.moverNoQuadro(ordem.id, status === 6 ? 3 : status, this.motivo.trim()).subscribe({
            next: () => {
                this.pendente = null;
                if (status === 6) return this.abrirRecebimento(ordem.id);
                this.salvando = false;
                this.toast.success('Ordem atualizada.');
                this.carregar();
            },
            error: erro => {
                this.salvando = false;
                this.pendente = null;
                this.toast.error(mensagemErroStatus(erro));
                this.carregar();
            }
        });
    }
}
