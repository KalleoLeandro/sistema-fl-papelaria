import { TestBed } from '@angular/core/testing';
import { provideRouter, ActivatedRoute, convertToParamMap } from '@angular/router';
import { of, throwError, Subject } from 'rxjs';
import { CadastrarFornecedorComponent } from './cadastrar-fornecedor.component';
import { FornecedorService } from '@services/fornecedor.service';
import { UtilsService } from '@services/utils.service';
import { ToastService } from '@services/toast.service';
describe('Cadastro de fornecedor', () => {
 let service: jasmine.SpyObj<FornecedorService>;
 const route = {snapshot:{paramMap:convertToParamMap({}),data:{} as Record<string,unknown>}};
 beforeEach(() => {
  route.snapshot.data={};
  service=jasmine.createSpyObj('FornecedorService',['buscar','salvar']);
  service.salvar.and.returnValue(of(1));
  TestBed.configureTestingModule({providers:[provideRouter([]),
   {provide:ActivatedRoute,useValue:route},{provide:FornecedorService,useValue:service},
   {provide:UtilsService,useValue:jasmine.createSpyObj('UtilsService',['buscarEnderecoPorCep','buscarDadosPorCnpj'])},
   {provide:ToastService,useValue:jasmine.createSpyObj('ToastService',['warning','error','success'])}
  ]});
 });
 it('permite cadastro somente com identificacao obrigatoria', () => {
  const c=TestBed.runInInjectionContext(()=>new CadastrarFornecedorComponent());
  c.form.patchValue({documento:'11.222.333/0001-81',razao_social:'Fornecedor',numero:'S/N'});
  expect(c.form.valid).toBeTrue();
  c.salvar();
  expect(service.salvar).toHaveBeenCalled();
  expect(service.salvar.calls.mostRecent().args[0].numero).toBe('S/N');
 });
 it('permite cadastro sem documento', () => {
  const c=TestBed.runInInjectionContext(()=>new CadastrarFornecedorComponent());
  c.form.patchValue({tipo_pessoa:'f',razao_social:'Freelancer'}); c.salvar();
  expect(service.salvar).toHaveBeenCalled();
 });
 it('nao salva documento invalido', () => {
  const c=TestBed.runInInjectionContext(()=>new CadastrarFornecedorComponent());
  c.form.patchValue({documento:'123',razao_social:'Fornecedor'}); c.salvar();
  expect(service.salvar).not.toHaveBeenCalled();
 });
 it('mantem preenchimento quando o servidor rejeita duplicidade', () => {
  service.salvar.and.returnValue(throwError(()=>new Error('Duplicado')));
  const c=TestBed.runInInjectionContext(()=>new CadastrarFornecedorComponent());
  c.form.patchValue({documento:'11.222.333/0001-81',razao_social:'Fornecedor'}); c.salvar();
  expect(c.form.controls.razao_social.value).toBe('Fornecedor'); expect(c.salvando).toBeFalse();
 });
 it('consulta nao permite salvar', () => {
  route.snapshot.data={readonly:true};
  const c=TestBed.runInInjectionContext(()=>new CadastrarFornecedorComponent());
  c.salvar(); expect(service.salvar).not.toHaveBeenCalled(); expect(c.form.disabled).toBeTrue();
 });
 it('consulta CNPJ ao sair do documento e preenche identificacao, endereco e contato', () => {
  const utils=TestBed.inject(UtilsService) as jasmine.SpyObj<UtilsService>;
  utils.buscarDadosPorCnpj.and.returnValue(of({razao_social:'Fornecedor Ltda',estabelecimento:{nome_fantasia:'Loja',cep:'01234567',tipo_logradouro:'Rua',logradouro:'Teste',numero:'S/N',bairro:'Centro',cidade:{nome:'Sao Paulo'},estado:{sigla:'SP'},ddd1:'11',telefone1:'12345678',email:'teste@example.com',inscricoes_estaduais:[{ativo:true,estado:{sigla:'SP'},inscricao_estadual:'001234'}]}}));
  const c=TestBed.runInInjectionContext(()=>new CadastrarFornecedorComponent());
  c.form.controls.documento.setValue('11.222.333/0001-81'); c.buscarCnpj();
  expect(utils.buscarDadosPorCnpj).toHaveBeenCalledWith('11222333000181');
  expect(c.form.controls.razao_social.value).toBe('Fornecedor Ltda');
  expect(c.form.controls.numero.value).toBe('S/N');
  expect(c.form.controls.inscricao_estadual.value).toBe('001234');
  expect(c.form.controls.telefone.value).toBe('1112345678');
  expect(c.consultandoCnpj).toBeFalse();
 });
 it('nao consulta CPF, documento invalido ou modo consulta', () => {
  const utils=TestBed.inject(UtilsService) as jasmine.SpyObj<UtilsService>;
  const c=TestBed.runInInjectionContext(()=>new CadastrarFornecedorComponent());
  c.form.patchValue({tipo_pessoa:'f',documento:'52998224725'});c.buscarCnpj();
  c.form.patchValue({tipo_pessoa:'j',documento:'123'});c.buscarCnpj();
  c.readonly=true;c.form.controls.documento.setValue('11222333000181');c.buscarCnpj();
  expect(utils.buscarDadosPorCnpj).not.toHaveBeenCalled();
 });
 it('permite repetir consulta que falhou e mantem preenchimento manual', () => {
  const utils=TestBed.inject(UtilsService) as jasmine.SpyObj<UtilsService>;
  utils.buscarDadosPorCnpj.and.returnValue(throwError(()=>new Error('Indisponivel')));
  const c=TestBed.runInInjectionContext(()=>new CadastrarFornecedorComponent());
  c.form.patchValue({documento:'11222333000181',razao_social:'Manual'});
  c.buscarCnpj();c.buscarCnpj();
  expect(utils.buscarDadosPorCnpj).toHaveBeenCalledTimes(2);
  expect(c.form.controls.razao_social.value).toBe('Manual');
  expect(c.consultandoCnpj).toBeFalse();
 });
 it('descarta resposta de consulta se o documento mudou', () => {
  const utils=TestBed.inject(UtilsService) as jasmine.SpyObj<UtilsService>;
  const resposta=new Subject<any>();utils.buscarDadosPorCnpj.and.returnValue(resposta);
  const c=TestBed.runInInjectionContext(()=>new CadastrarFornecedorComponent());
  c.form.patchValue({documento:'11222333000181',razao_social:'Manual'});c.buscarCnpj();
  c.form.controls.documento.setValue('123');
  resposta.next({razao_social:'Antigo',estabelecimento:{nome_fantasia:'Antigo'}});
  expect(c.form.controls.razao_social.value).toBe('Manual');
 });
});
