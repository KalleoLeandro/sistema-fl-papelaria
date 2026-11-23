import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { Subject,of,throwError } from 'rxjs';
import { PortalComponent } from './portal.component';
import { PortalService } from '@services/portal.service';
import { LoginService } from '@services/login.service';
describe('PortalComponent',()=>{
 let service:any,component:PortalComponent;
 beforeEach(()=>{service=jasmine.createSpyObj('PortalService',['abrir','contexto','listar','buscar','imagens','enviarImagem','urlImagem']);TestBed.configureTestingModule({providers:[{provide:PortalService,useValue:service},{provide:LoginService,useValue:{}},{provide:Router,useValue:{navigate:jasmine.createSpy()}}]});component=TestBed.runInInjectionContext(()=>new PortalComponent());});
 it('bloqueia abertura sem contrato vigente',()=>{component.contexto={id_empresa:1,nome_fantasia:'Empresa',nome:'Cliente',pode_abrir:false};component.descricao='Problema';component.abrir();expect(service.abrir).not.toHaveBeenCalled();});
 it('nao duplica o envio de chamado enquanto aguarda resposta',()=>{service.abrir.and.returnValue(new Subject());component.contexto={id_empresa:1,nome_fantasia:'Empresa',nome:'Cliente',pode_abrir:true};component.descricao='Problema';component.abrir();component.abrir();expect(service.abrir).toHaveBeenCalledTimes(1);});
 it('preserva o identificador da operacao para tentar novamente apos falha',async()=>{const resposta=new Subject();service.abrir.and.returnValue(resposta);component.contexto={id_empresa:1,nome_fantasia:'Empresa',nome:'Cliente',pode_abrir:true};component.descricao='Problema';const chave=component.chave;const envio=component.abrir();resposta.error(new Error('Indisponivel'));await envio;expect(component.chave).toBe(chave);expect(component.processando).toBeFalse();});
 it('reenvia somente imagens pendentes sem duplicar chamado',async()=>{
  const c={id:10,id_os:20};const arquivo=new File(['img'],'foto.png',{type:'image/png'});service.abrir.and.returnValue(of(c));service.enviarImagem.and.returnValue(throwError(()=>new Error('Falha')));component.contexto={id_empresa:1,nome_fantasia:'Empresa',nome:'Cliente',pode_abrir:true};component.descricao='Problema';component.arquivos=[arquivo];await component.abrir();expect(service.abrir).toHaveBeenCalledWith('Problema', component.chave, '');expect(component.chamadoPendente?.id).toBe(10);expect(component.arquivos.length).toBe(1);
  service.enviarImagem.and.returnValue(of({}));service.buscar.and.returnValue(of(c));service.imagens.and.returnValue(of([]));service.contexto.and.returnValue(of(component.contexto));service.listar.and.returnValue(of({lista:[],total:0}));await component.abrir();expect(service.abrir).toHaveBeenCalledTimes(1);expect(component.arquivos.length).toBe(0);expect(component.chamadoPendente).toBeNull();
 });
 it('secundarios nao sao exibidos como responsavel principal',()=>{expect(component.executores({executores:'[{"id":2,"nome":"Apoio","principal":false}]'} as any)).toBe('Aguardando atribuicao');});
});
