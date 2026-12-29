import { Component,Input,Output,EventEmitter,OnChanges } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
import { MatInputModule } from '@angular/material/input';
export interface ExecutorVinculado {id:number;nome:string;principal?:boolean;}
export function normalizarExecutores(lista:ExecutorVinculado[]):ExecutorVinculado[]{
 const temPapel=lista.some(e=>typeof e.principal==='boolean');
 return lista.map((e,i)=>({...e,principal:temPapel?e.principal===true:i===0}));
}
@Component({selector:'app-executores',standalone:true,imports:[CommonModule,FormsModule,MatFormFieldModule,MatSelectModule,MatInputModule],template: `
<div class="executores-grid">
 <mat-form-field appearance="fill"><mat-label>Executor principal</mat-label><mat-select [ngModel]="principalId" (ngModelChange)="selecionarPrincipal($event)" [disabled]="edicao" [ngModelOptions]="{standalone:true}">
 <mat-option [value]="null">Sem principal</mat-option>@for(e of opcoes;track e.id){<mat-option [value]="e.id">{{e.nome}}</mat-option>}<mat-option [value]="0">Outro</mat-option>
 </mat-select><mat-hint>{{edicao?'Definido na abertura ou ao iniciar o atendimento.':'Opcional: sera atribuido ao iniciar pelo quadro.'}}</mat-hint></mat-form-field>
 <mat-form-field appearance="fill"><mat-label>Executores secund&#225;rios</mat-label><mat-select multiple [ngModel]="secundariosIds" (ngModelChange)="selecionarSecundarios($event)" [ngModelOptions]="{standalone:true}">
 @for(e of opcoes;track e.id){@if(e.id!==principalId){<mat-option [value]="e.id">{{e.nome}}</mat-option>}}@if(principalId!==0){<mat-option [value]="0">Outro</mat-option>}
 </mat-select></mat-form-field>
 @if(principalId===0 || secundariosIds.includes(0)){<mat-form-field appearance="fill"><mat-label>Nome do outro executor</mat-label><input matInput [ngModel]="outroNome" (ngModelChange)="alterarOutro($event)" [readonly]="edicao && principalId===0" [ngModelOptions]="{standalone:true}"></mat-form-field>}
 @if (value.length) {
   <div class="selecionados">
     @for (executor of value; track executor.id) {
       @if (!edicao || executor.id !== principalId) {
         <span>{{ executor.nome || 'Outro' }}
           <button type="button" title="Remover executor" [attr.aria-label]="'Remover ' + (executor.nome || 'outro executor')"
             (click)="remover(executor.id)">×</button>
         </span>
       }
     }
   </div>
 }
</div>`,styles:[`
.selecionados { grid-column: 1/-1; display: flex; flex-wrap: wrap; gap: .5rem; }
.selecionados:empty { display: none; }
.selecionados span { display: inline-flex; align-items: center; padding-left: .8rem; background: var(--fl-soft); border: 1px solid var(--fl-line); border-radius: 2rem; }
.selecionados button { width: 2rem; height: 2rem; font-size: 1.25rem; border: 0; background: transparent; color: var(--fl-remove-icon); font-weight: 700; }
:host{display:block;width:100%}.executores-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:20px;padding-bottom:12px}mat-form-field{width:100%}@media(max-width:700px){.executores-grid{grid-template-columns:1fr}}`]})
export class ExecutoresComponent implements OnChanges {
 @Input() value:ExecutorVinculado[]=[];
 @Input() usuarios:ExecutorVinculado[]=[];
 @Input() edicao=false;
 @Output() valueChange=new EventEmitter<ExecutorVinculado[]>();
 principalId:number|null=null;secundariosIds:number[]=[];outroNome='';opcoes:ExecutorVinculado[]=[];
 ngOnChanges(){const lista=normalizarExecutores(this.value||[]);this.principalId=lista.find(e=>e.principal)?.id??null;this.secundariosIds=lista.filter(e=>!e.principal).map(e=>e.id);this.outroNome=lista.find(e=>e.id===0)?.nome||'';this.opcoes=[...new Map([...this.usuarios,...lista].filter(e=>e.id!==0).map(e=>[e.id,e])).values()];}
 remover(id: number) {
   if (id === this.principalId) this.selecionarPrincipal(null);
   else this.selecionarSecundarios(this.secundariosIds.filter(atual => atual !== id));
 }
 selecionarPrincipal(id:number|null){if(this.edicao)return;this.principalId=id;this.secundariosIds=this.secundariosIds.filter(e=>e!==id);this.emitir();}
 selecionarSecundarios(ids:number[]){this.secundariosIds=ids.filter(id=>id!==this.principalId);this.emitir();}
 alterarOutro(nome:string){if(this.edicao&&this.principalId===0)return;this.outroNome=nome;this.emitir();}
 private emitir(){const ids=[...(this.principalId===null?[]:[this.principalId]),...this.secundariosIds];this.valueChange.emit(ids.map(id=>({id,nome:id===0?this.outroNome:(this.opcoes.find(e=>e.id===id)?.nome||''),principal:id===this.principalId})));}
}
