import { PreferenciaPaginacao } from '../../shared/preferencia-paginacao';
import { MatSelectModule } from '@angular/material/select';
import { TemaSistemaService } from '@services/tema-sistema.service';
import { CodigoInternoPipe } from '@utils/codigo';
import { TemaComponent } from '@components/tema.component';
import { TmaOsComponent } from '@components/tma-os/tma-os.component';
import { CabecalhoOrdenavelComponent, OrdenacaoTabela } from '../../shared/ordenacao-tabela';
import { Component,OnInit,inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { forkJoin, firstValueFrom } from 'rxjs';
import { atualizacaoDaTela } from '@services/atualizacoes.service';
import { PortalService,ChamadoPortal,ContextoPortal } from '@services/portal.service';
import { LoginService } from '@services/login.service';
import { getHttpErrorMessage } from '@utils/http-error.util';
import { Imagem } from '@models/imagem';
import { StatusPipe } from 'app/pipes/status.pipe';
@Component({selector:'app-portal',standalone:true,imports:[MatSelectModule, CodigoInternoPipe, TemaComponent, TmaOsComponent, CabecalhoOrdenavelComponent, CommonModule,FormsModule,MatButtonModule,MatFormFieldModule,MatInputModule,StatusPipe],templateUrl:'./portal.component.html',styleUrl:'./portal.component.css'})
export class PortalComponent implements OnInit {
  readonly identidade = inject(TemaSistemaService).atual;
  readonly ordenacaoTabela1 = new OrdenacaoTabela(() => { this.page = 1; this.carregar(); });



 private readonly acompanhar = atualizacaoDaTela();
 private service=inject(PortalService);private login=inject(LoginService);private router=inject(Router);private req=0;
 readonly preferencia = new PreferenciaPaginacao('portal-chamados', 25);
 limit = this.preferencia.ler();
 contexto:ContextoPortal|null=null;chamados:ChamadoPortal[]=[];total=0;page=1;carregando=false;processando=false;erro='';formAberto=false;titulo='';descricao='';selecionado:ChamadoPortal|null=null;chave=this.novaChave();
 arquivos:File[]=[];imagens:Imagem[]=[];chamadoPendente:ChamadoPortal|null=null;
 ngOnInit() {
  this.carregar();
  this.acompanhar(['chamados'], () => this.carregar(false), () => !this.processando && !this.carregando, 'portal');
 }
 get podeAbrir(){return !!this.contexto?.pode_abrir;}
 carregar(indicar=true){const req=++this.req;if(indicar)this.carregando=true;forkJoin({contexto:this.service.contexto(),dados:this.service.listar(this.page, this.ordenacaoTabela1.parametros[0], this.limit)}).subscribe({next:r=>{if(req!==this.req)return;this.contexto=r.contexto;this.chamados=r.dados.lista;this.total=r.dados.total;this.erro='';this.carregando=false;if(this.selecionado){const atual=this.chamados.find(c=>c.id===this.selecionado?.id);if(atual){this.atualizarSelecionado(atual.id, req);}}},error:e=>{if(req!==this.req)return;this.carregando=false;this.erro=getHttpErrorMessage(e,'Nao foi possivel consultar os chamados.');}});}
 async abrir(){
  if(this.processando||(!this.chamadoPendente&&!this.podeAbrir)||!this.descricao.trim())return;
  this.processando=true;this.erro='';
  try{
   const c=this.chamadoPendente||await firstValueFrom(this.service.abrir(this.descricao.trim(),this.chave,this.titulo.trim()));
   this.chamadoPendente=c;
   while(this.arquivos.length){await firstValueFrom(this.service.enviarImagem(c.id,this.arquivos[0]));this.arquivos.shift();}
   this.chamadoPendente=null;this.formAberto=false;this.titulo='';this.descricao='';this.chave=this.novaChave();this.page=1;this.mostrar(c);this.carregar();
  }catch(e){this.erro=getHttpErrorMessage(e,this.chamadoPendente?'Chamado criado. Algumas imagens nao foram enviadas. Tente reenviar as imagens pendentes.':'Nao foi possivel abrir o chamado.');}
  finally{this.processando=false;}
 }
 selecionarArquivos(event:Event){const input=event.target as HTMLInputElement;const lista=Array.from(input.files||[]);if(lista.some(f=>!['image/jpeg','image/png','image/webp','image/gif'].includes(f.type)||f.size>10*1024*1024)){this.erro='Selecione imagens JPG, PNG, WEBP ou GIF de ate 10 MB cada.';input.value='';return;}this.arquivos.push(...lista);input.value='';}
 removerArquivo(index:number){if(!this.processando)this.arquivos.splice(index,1);}
 mostrar(c:ChamadoPortal){this.imagens=[];this.service.buscar(c.id).subscribe({next:d=>{this.selecionado=d;this.carregarImagens(d);},error:e=>this.erro=getHttpErrorMessage(e,'Nao foi possivel consultar este chamado.')});}
 private atualizarSelecionado(id: number, req: number) {
  this.service.buscar(id).subscribe({next: chamado => {
   if (req === this.req && !this.processando && this.selecionado?.id === id) {
    this.selecionado = chamado;
    this.carregarImagens(chamado);
   }
  }, error: () => {}});
 }

 decidirOrcamento(aprovado: boolean) {
  const chamado = this.selecionado;
  if (!chamado?.orcamento || this.processando) return;
  const acao = aprovado ? 'aprovar' : 'reprovar';
  if (!window.confirm('Deseja ' + acao + ' este orçamento?')) return;
  this.processando = true;
  this.erro = '';
  this.service.decidirOrcamento(chamado.id, chamado.orcamento.id, aprovado).subscribe({
   next: atualizado => {
    if (this.selecionado?.id === atualizado.id) this.selecionado = atualizado;
    this.processando = false;
   },
   error: erro => {
    this.erro = getHttpErrorMessage(erro, 'Não foi possível registrar a decisão.');
    this.processando = false;
   }
  });
 }
 carregarImagens(c:ChamadoPortal){this.service.imagens(c.id).subscribe({next:imagens=>{if(this.selecionado?.id===c.id)this.imagens=imagens;},error:e=>this.erro=getHttpErrorMessage(e,'Nao foi possivel carregar as imagens.')});}
 urlImagem(imagem:Imagem){return this.selecionado?this.service.urlImagem(this.selecionado.id,imagem.id):'';}

 pagina(page:number){if(page<1||page>Math.ceil(this.total/this.limit))return;this.page=page;this.carregar();}
 executores(c:ChamadoPortal){try{const lista=JSON.parse(c.executores||'[]');return lista.some((e:any)=>typeof e.principal==='boolean')?(lista.find((e:any)=>e.principal)?.nome||'Aguardando atribuicao'):(lista[0]?.nome||'Aguardando atribuicao');}catch{return 'Aguardando atribuicao';}}
 sair(){this.login.logout().subscribe({next:()=>this.encerrar(),error:()=>this.encerrar()});}
 private encerrar(){this.login.clearSessionMetadata();this.router.navigate(['/login']);}
 private novaChave(){return globalThis.crypto?.randomUUID?.()||'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g,c=>{const n=Math.floor(Math.random()*16);return (c==='x'?n:(n&3)|8).toString(16);});}
}
