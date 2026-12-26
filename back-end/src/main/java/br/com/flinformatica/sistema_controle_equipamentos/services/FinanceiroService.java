package br.com.flinformatica.sistema_controle_equipamentos.services;
import java.math.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.*;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.*;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.FinanceiroRepository;
@Service @lombok.RequiredArgsConstructor @Transactional(readOnly=true)
public class FinanceiroService {
 private final FinanceiroRepository repository;
 private final CurrentUserService usuario;
 private static final Map<String,String> RECEITAS=Map.of("RECEITA_PRODUTOS","Venda de produtos","RECEITA_SERVICOS","Prestação de serviços","OUTRAS_RECEITAS","Outras receitas","RECEITAS_FINANCEIRAS","Receitas financeiras","APORTE","Aporte / saldo inicial");
 private static final Map<String,String> DESPESAS=Map.ofEntries(Map.entry("CUSTOS_SERVICOS","Custos de serviços / terceiros"),Map.entry("DESPESAS_ADMINISTRATIVAS","Despesas administrativas"),Map.entry("DESPESAS_OPERACIONAIS","Despesas operacionais"),Map.entry("DESPESAS_COMERCIAIS","Despesas comerciais"),Map.entry("DESPESAS_FINANCEIRAS","Despesas financeiras / taxas"),Map.entry("IMPOSTOS_VENDAS","Impostos sobre vendas"),Map.entry("COMISSOES","Comissões"),Map.entry("COMPRA_ESTOQUE","Compra de estoque"),Map.entry("RETIRADA","Retirada de sócios"));
 public Map<String,Object> categorias(){
  return Map.of("RECEBER",listaCategorias("RECEBER",RECEITAS),"PAGAR",listaCategorias("PAGAR",DESPESAS));
 }
 private List<FinanceiroRepository.Categoria> listaCategorias(String tipo,Map<String,String> padroes){
  var lista=new ArrayList<FinanceiroRepository.Categoria>();
  padroes.forEach((codigo,nome)->lista.add(new FinanceiroRepository.Categoria(codigo,nome,null)));
  lista.addAll(repository.categorias(tipo));
  lista.sort(Comparator.comparing(FinanceiroRepository.Categoria::nome,String.CASE_INSENSITIVE_ORDER));
  return lista;
 }
 @Transactional
 public FinanceiroRepository.Categoria criarCategoria(String tipo,String nome,String grupo){
  var padroes="PAGAR".equals(tipo)?DESPESAS:RECEITAS;
  if(!Set.of("PAGAR","RECEBER").contains(tipo)||!padroes.containsKey(grupo)) erro("Grupo incompatível com a conta.");
  String texto=nome.strip().replaceAll("\\s+"," ");
  if(texto.isBlank()||texto.length()>100) erro("Informe um nome de até 100 caracteres.");
  var comparador=java.text.Collator.getInstance(Locale.forLanguageTag("pt-BR"));
  comparador.setStrength(java.text.Collator.PRIMARY);
  if(padroes.values().stream().anyMatch(p->comparador.equals(p,texto))) erro("Esta categoria já existe.");
  try { return repository.criarCategoria(tipo,texto,grupo); }
  catch(org.springframework.dao.DuplicateKeyException e){
   throw new DefaultErrorException("Esta categoria já existe.",HttpStatus.CONFLICT);
  }
 }
 private LocalDate hoje(){return LocalDate.now(ZoneId.of("America/Sao_Paulo"));}
 private void intervalo(LocalDate inicio,LocalDate fim){if(inicio==null||fim==null||fim.isBefore(inicio)||ChronoUnit.DAYS.between(inicio,fim)>366)erro("Selecione um período valido de ate 366 dias.");}
 private void paginacao(int page,int limit){if(page<1||page>1000000||limit<1||limit>100)erro("Paginacao invalida.");}
 private void origem(String origem,int id){if(!Set.of("MANUAL","VENDA","OS").contains(origem)||id<=0)erro("Origem invalida.");}
 private void erro(String mensagem){throw new DefaultErrorException(mensagem,HttpStatus.BAD_REQUEST);}
 private void conflito(String mensagem){throw new DefaultErrorException(mensagem,HttpStatus.CONFLICT);}
 private void bloquear(String origem,int id){origem(origem,id);try{repository.bloquear(origem,id);}catch(EmptyResultDataAccessException e){throw new DefaultErrorException("Conta nao encontrada.",HttpStatus.NOT_FOUND);}}
 public Map<String,Object> contas(String tipo,LocalDate inicio,LocalDate fim,String pesquisa,String situacao,int page,int limit){
  if(!Set.of("PAGAR","RECEBER").contains(tipo))erro("Tipo invalido.");intervalo(inicio,fim);paginacao(page,limit);
  return repository.contas(tipo,inicio,fim,pesquisa==null?"":pesquisa.trim(),situacao==null?"":situacao,page,limit,hoje());
 }
 public Map<String,Object> detalhe(String origem,int id){origem(origem,id);try{return repository.detalhe(origem,id);}catch(EmptyResultDataAccessException e){throw new DefaultErrorException("Conta nao encontrada.",HttpStatus.NOT_FOUND);}}
 private FinanceiroConta buscar(String origem,int id){try{return repository.buscar(origem,id);}catch(EmptyResultDataAccessException e){throw new DefaultErrorException("Conta nao encontrada.",HttpStatus.NOT_FOUND);}}
 @Transactional public int salvar(Integer id,FinanceiroTituloRequest r){
  if(r.getTipo()==null||!(r.getTipo().equals("PAGAR")||r.getTipo().equals("RECEBER")))erro("Tipo invalido.");
  if(r.getValor()==null||r.getValor().signum()<=0||r.getValor().scale()>2)erro("Informe um valor positivo com ate duas casas decimais.");
  if(r.getDescricao()==null||r.getDescricao().isBlank()||r.getCompetencia()==null||r.getVencimento()==null)erro("Informe descricao, competencia e vencimento.");
  if(!(r.getTipo().equals("PAGAR")?DESPESAS:RECEITAS).containsKey(r.getCategoria()) && !repository.categoriaValida(r.getTipo(),r.getCategoria()))erro("Categoria incompativel com a conta.");
  if(id!=null){bloquear("MANUAL",id);if(repository.compraVinculada(id))conflito("Conta vinculada a uma compra. Consulte ou cancele pela tela de compras.");var atual=buscar("MANUAL",id);if(atual.isCancelado()||atual.getValor_baixado().signum()>0)conflito("Somente contas abertas sem baixas podem ser editadas.");}
  r.setDescricao(r.getDescricao().trim());
  if(r.getId_fornecedor()!=null){if(!r.getTipo().equals("PAGAR"))erro("Fornecedor deve ser vinculado a conta a pagar.");try{r.setEntidade_nome(repository.fornecedor(r.getId_fornecedor()));}catch(EmptyResultDataAccessException e){erro("Fornecedor nao encontrado.");}}
  if(r.getEntidade_nome()==null||r.getEntidade_nome().isBlank())erro("Informe o cliente ou fornecedor.");
  r.setEntidade_nome(r.getEntidade_nome().trim());
  return repository.salvar(id,r,usuario.buscarIdUsuarioAtual());
 }
 @Transactional public void vencimento(String origem,int id,LocalDate vencimento){if(vencimento==null)erro("Informe o vencimento.");bloquear(origem,id);var c=buscar(origem,id);if(c.isCancelado())conflito("Conta cancelada.");repository.vencimento(origem,id,vencimento);}
 @Transactional public void cancelar(int id){bloquear("MANUAL",id);if(repository.compraVinculada(id))conflito("Cancele a compra pela tela de compras para estornar tambem o estoque.");var c=buscar("MANUAL",id);if(c.getValor_baixado().signum()>0)conflito("Estorne as baixas antes de cancelar.");repository.cancelar(id);}
 @Transactional public void baixar(String origem,int id,FinanceiroBaixaRequest r){
  bloquear(origem,id);var c=buscar(origem,id);
  if(origem.equals("OS")&&!c.isServicos_os_recebiveis())conflito("Receba os serviços e peças pela venda vinculada à OS.");
  if(c.isCancelado()||c.getSaldo().signum()<=0)conflito("Conta cancelada ou ja quitada.");
  if(r.getValor()==null||r.getValor().signum()<=0||r.getValor().scale()>2||r.getValor().compareTo(c.getSaldo())>0)erro("O valor da baixa deve ser positivo e nao pode exceder o saldo.");
  if(r.getData_pagamento()==null||r.getData_pagamento().isAfter(hoje()))erro("A data da baixa nao pode ser futura.");
  if(!Set.of("PIX","BOLETO","CARTAO_CREDITO","CARTAO_DEBITO","DINHEIRO","TRANSFERENCIA").contains(r.getForma_pagamento()))erro("Forma de pagamento invalida.");
  if(origem.equals("VENDA")&&repository.herdouPagamentosOs(id))conflito("Esta venda usa recebimentos da OS. Confira e ajuste os pagamentos na tela da venda.");
  repository.baixar(origem,id,r,usuario.buscarIdUsuarioAtual());
 }
 @Transactional public void estornar(int baixa,String motivo){if(motivo==null||motivo.isBlank()||motivo.length()>500)erro("Informe um motivo de ate 500 caracteres.");try{int titulo=repository.tituloDaBaixa(baixa);bloquear("MANUAL",titulo);repository.estornar(baixa,motivo.trim());}catch(EmptyResultDataAccessException e){throw new DefaultErrorException("Baixa nao encontrada.",HttpStatus.NOT_FOUND);}}
 private static BigDecimal valor(Object o){return o==null?BigDecimal.ZERO:new BigDecimal(o.toString());}
 private static BigDecimal dinheiro(BigDecimal v){return v.setScale(2,RoundingMode.HALF_UP);}
 private LocalDate data(Object o){return o instanceof LocalDate d?d:LocalDate.parse(o.toString().substring(0,10));}
 public Map<String,Object> fluxo(LocalDate inicio,LocalDate fim,int page,int limit){
  intervalo(inicio,fim);paginacao(page,limit);var raw=repository.fluxo(inicio,fim,page,limit);
  @SuppressWarnings("unchecked") var realizados=(List<Map<String,Object>>)raw.get("realizado");
  @SuppressWarnings("unchecked") var previstos=(List<Map<String,Object>>)raw.get("previstos");
  Map<LocalDate,BigDecimal[]> dias=new TreeMap<>();
  for(var r:realizados){var valores=dias.computeIfAbsent(data(r.get("data")),d->new BigDecimal[]{BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO});valores[0]=valor(r.get("entradas"));valores[1]=valor(r.get("saidas"));}
  for(var r:previstos){var valores=dias.computeIfAbsent(data(r.get("data")),d->new BigDecimal[]{BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO});valores[2]=valor(r.get("entradas"));valores[3]=valor(r.get("saidas"));}
  BigDecimal saldo=valor(raw.get("saldo_anterior")),projetado=saldo,entradas=BigDecimal.ZERO,saidas=BigDecimal.ZERO,receber=BigDecimal.ZERO,pagar=BigDecimal.ZERO;
  List<Map<String,Object>> diario=new ArrayList<>();
  for(var dia:dias.entrySet()){var v=dia.getValue();entradas=entradas.add(v[0]);saidas=saidas.add(v[1]);receber=receber.add(v[2]);pagar=pagar.add(v[3]);saldo=saldo.add(v[0]).subtract(v[1]);projetado=projetado.add(v[0]).subtract(v[1]).add(v[2]).subtract(v[3]);diario.add(Map.of("data",dia.getKey(),"entradas",v[0],"saidas",v[1],"a_receber",v[2],"a_pagar",v[3],"saldo",dinheiro(saldo),"saldo_previsto",dinheiro(projetado)));}
  return Map.of("resumo",Map.of("saldo_anterior",raw.get("saldo_anterior"),"entradas",dinheiro(entradas),"saidas",dinheiro(saidas),"saldo",dinheiro(saldo),"saldo_previsto",dinheiro(projetado),"a_receber",dinheiro(receber),"a_pagar",dinheiro(pagar)),"diario",diario,"movimentos",raw.get("movimentos"),"total",raw.get("total"));
 }
 public Map<String,Object> dre(LocalDate inicio,LocalDate fim){
  intervalo(inicio,fim);List<String> meses=new ArrayList<>();for(YearMonth mes=YearMonth.from(inicio);!mes.isAfter(YearMonth.from(fim));mes=mes.plusMonths(1))meses.add(mes.toString());
  Map<String,Map<String,BigDecimal>> dados=new HashMap<>();
  for(String mes:meses)dados.put(mes,new HashMap<>());
  for(var r:repository.dreReceitas(inicio,fim)){
   var m=dados.get(r.get("mes").toString());if(m==null)continue;String categoria=r.get("categoria").toString();String origem=r.get("origem_tipo").toString();
   if(origem.equals("VENDA")||origem.equals("OS")){m.merge(origem,valor(r.get("bruto")),BigDecimal::add);m.merge("DESCONTOS",valor(r.get("desconto")).negate(),BigDecimal::add);}
   else m.merge(categoria,valor(r.get("liquido")),BigDecimal::add);
  }
  int estimados=0,semCusto=0;for(var r:repository.dreCustos(inicio,fim)){var m=dados.get(r.get("mes").toString());if(m!=null)m.put("CMV",valor(r.get("custo")));estimados+=valor(r.get("estimados")).intValue();semCusto+=valor(r.get("sem_custo")).intValue();}
  for(var m:dados.values()){
   for(String k:List.of("CMV","CUSTOS_SERVICOS","DESPESAS_ADMINISTRATIVAS","DESPESAS_OPERACIONAIS","DESPESAS_COMERCIAIS","DESPESAS_FINANCEIRAS","IMPOSTOS_VENDAS","COMISSOES"))m.put(k,m.getOrDefault(k,BigDecimal.ZERO).negate());
   somar(m,"RECEITA_BRUTA","VENDA","OS","RECEITA_PRODUTOS","RECEITA_SERVICOS","OUTRAS_RECEITAS");
   somar(m,"DEDUCOES","DESCONTOS","IMPOSTOS_VENDAS","COMISSOES");somar(m,"RECEITA_LIQUIDA","RECEITA_BRUTA","DEDUCOES");
   somar(m,"CUSTOS","CMV","CUSTOS_SERVICOS");somar(m,"LUCRO_BRUTO","RECEITA_LIQUIDA","CUSTOS");
   somar(m,"DESPESAS","DESPESAS_ADMINISTRATIVAS","DESPESAS_OPERACIONAIS","DESPESAS_COMERCIAIS");somar(m,"LUCRO_OPERACIONAL","LUCRO_BRUTO","DESPESAS");
   somar(m,"RESULTADO_FINANCEIRO","RECEITAS_FINANCEIRAS","DESPESAS_FINANCEIRAS");somar(m,"RESULTADO","LUCRO_OPERACIONAL","RESULTADO_FINANCEIRO");
  }
  String[][] linhas={{"RECEITA_BRUTA","Receita bruta","total"},{"VENDA","Vendas de produtos e serviços","item"},{"OS","Ordens de serviço","item"},{"RECEITA_PRODUTOS","Outras receitas de produtos","item"},{"RECEITA_SERVICOS","Outras receitas de serviços","item"},{"OUTRAS_RECEITAS","Outras receitas","item"},{"DEDUCOES","Deduções","total"},{"DESCONTOS","Descontos concedidos","item"},{"IMPOSTOS_VENDAS","Impostos sobre vendas","item"},{"COMISSOES","Comissões","item"},{"RECEITA_LIQUIDA","Receita líquida","resultado"},{"CUSTOS","Custos operacionais","total"},{"CMV","Custo dos produtos vendidos","item"},{"CUSTOS_SERVICOS","Custos de serviços / terceiros","item"},{"LUCRO_BRUTO","Lucro bruto","resultado"},{"DESPESAS","Despesas operacionais","total"},{"DESPESAS_ADMINISTRATIVAS","Despesas administrativas","item"},{"DESPESAS_OPERACIONAIS","Despesas da operação","item"},{"DESPESAS_COMERCIAIS","Despesas comerciais","item"},{"LUCRO_OPERACIONAL","Lucro operacional","resultado"},{"RESULTADO_FINANCEIRO","Resultado financeiro","total"},{"RECEITAS_FINANCEIRAS","Receitas financeiras","item"},{"DESPESAS_FINANCEIRAS","Despesas financeiras e taxas","item"},{"RESULTADO","Resultado gerencial do período","resultado"}};
  List<Map<String,Object>> resultado=new ArrayList<>();for(var linha:linhas){List<BigDecimal> valores=meses.stream().map(m->dinheiro(dados.get(m).getOrDefault(linha[0],BigDecimal.ZERO))).toList();resultado.add(Map.of("codigo",linha[0],"descricao",linha[1],"tipo",linha[2],"valores",valores,"total",valores.stream().reduce(BigDecimal.ZERO,BigDecimal::add)));}
  return Map.of("meses",meses,"linhas",resultado,"custos_estimados",estimados,"custos_nao_informados",semCusto,"inicio",inicio,"fim",fim);
 }
 private void somar(Map<String,BigDecimal> m,String destino,String...origens){BigDecimal total=BigDecimal.ZERO;for(String k:origens)total=total.add(m.getOrDefault(k,BigDecimal.ZERO));m.put(destino,total);}
}
