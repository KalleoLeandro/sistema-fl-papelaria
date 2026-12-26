package br.com.flinformatica.sistema_controle_equipamentos.services;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.DetalhesProduto;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.PeriodoListagem;

import java.math.*;
import java.time.*;
import java.util.*;
import java.security.MessageDigest;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Validator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.dao.EmptyResultDataAccessException;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.*;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.*;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;

@Service @lombok.RequiredArgsConstructor @Transactional(readOnly=true)
public class CompraService {
 private final CompraRepository repository;
 private final EntradaProdutoService entrada;
 private final FinanceiroRepository financeiro;
 private final CurrentUserService usuario;
 private final Validator validator;
 private static final BigDecimal LIMITE=new BigDecimal("9999999999.99");
 public Map<String,Object> listar(int page,int limit,String pesquisa,PeriodoListagem periodo){if(page<1||page>1000000||limit<1||limit>100)erro("Paginacao invalida.");return repository.listar(page,limit,pesquisa==null?"":pesquisa.trim(),periodo);}
 public Map<String,Object> detalhe(int id){try{return Map.of("compra",repository.buscar(id),"itens",repository.itens(id));}catch(EmptyResultDataAccessException e){throw new DefaultErrorException("Compra nao encontrada.",HttpStatus.NOT_FOUND);}}
 public List<Map<String,Object>> produtos(String campo,String pesquisa){if(!Set.of("codigo","nome").contains(campo))erro("Campo de pesquisa invalido.");String termo=pesquisa==null?"":pesquisa.trim();return termo.isEmpty()?List.of():repository.produtos(campo,termo);}
 @Transactional public int registrar(CompraRequest r){
  if(r!=null&&"XML".equals(r.getOrigem()))erro("Utilize o modulo Importar XML.");
  return registrarCompra(r,null);
 }
 @Transactional(propagation=org.springframework.transaction.annotation.Propagation.MANDATORY)
 public int registrarXml(CompraRequest request, BigDecimal subtotal, BigDecimal total, List<BigDecimal> totaisItens) {
  request.setOrigem("XML");
  return registrarCompra(request,new ValoresXml(subtotal,total,List.copyOf(totaisItens)));
 }
 private record ValoresXml(BigDecimal subtotal,BigDecimal total,List<BigDecimal> itens) {}
 private int registrarCompra(CompraRequest r,ValoresXml xml){
  if(r!=null){r.setNumero_documento(texto(r.getNumero_documento()));r.setChave_nfe(texto(r.getChave_nfe()));}
  if(r==null||!validator.validate(r).isEmpty())erro("Confira datas, valores e os campos dos produtos.");
  if("PRODUTO".equals(r.getOrigem())&&(r.getNumero_documento()!=null||r.getChave_nfe()!=null))erro("Utilize Compras para registrar entradas com documento fiscal.");
  try{UUID.fromString(r.getChave_operacao());}catch(Exception e){erro("Identificador da operacao invalido.");}
  LocalDate hoje=LocalDate.now(ZoneId.of("America/Sao_Paulo"));
  if(r.getData_compra().isAfter(hoje))erro("A data da compra nao pode ser futura.");
  if(r.isJa_pago()&&(r.getData_pagamento()==null||r.getData_pagamento().isAfter(hoje)||r.getForma_pagamento()==null))erro("Informe a data e a forma de pagamento; a data nao pode ser futura.");
  for(var i:r.getItens()){i.setCodigo(texto(i.getCodigo()));i.setNome(i.getNome().trim());i.setUnidade_medida(i.getUnidade_medida().trim().toUpperCase(Locale.ROOT));}
  if(r.getCategoria()!=null && !"COMPRA_ESTOQUE".equals(r.getCategoria()) && !financeiro.categoriaValida("PAGAR", r.getCategoria(),"COMPRA_ESTOQUE"))
   conflito("Selecione uma categoria de compra válida.");
  String hash=resumo(r);
  repository.bloquearCatalogo();
  var anterior=repository.operacao(r.getChave_operacao());
  if(anterior!=null){if(!hash.equals(anterior.get("resumo_requisicao")))conflito("Esta operacao ja foi confirmada com outros dados. Abra uma nova compra.");return ((Number)anterior.get("id")).intValue();}
  if(r.getChave_nfe()!=null&&repository.existeNfe(r.getChave_nfe()))conflito("Esta nota fiscal ja foi registrada.");
  String fornecedor="Fornecedor nao informado";
  try{if(r.getId_fornecedor()!=null)fornecedor=repository.fornecedor(r.getId_fornecedor());}catch(EmptyResultDataAccessException e){throw new DefaultErrorException("Fornecedor nao encontrado.",HttpStatus.NOT_FOUND);}
  List<BigDecimal> totaisItens=xml==null?r.getItens().stream().map(this::totalItem).toList():xml.itens();
  BigDecimal subtotal=xml==null?totaisItens.stream().reduce(BigDecimal.ZERO,BigDecimal::add):xml.subtotal();
  BigDecimal total=xml==null?subtotal.subtract(r.getDesconto()).add(r.getFrete()).add(r.getOutras_despesas()).setScale(2,RoundingMode.HALF_UP):xml.total();
  if(subtotal.compareTo(LIMITE)>0||(xml==null&&r.getDesconto().compareTo(subtotal)>0)||total.signum()<=0||total.compareTo(LIMITE)>0)erro("Confira o desconto e o total da compra. O total deve ser positivo e respeitar o limite de valor.");
  int autor=usuario.buscarIdUsuarioAtual();
  int id=repository.cadastrar(r,fornecedor,subtotal,total,hash,autor);
  for(int indice=0;indice<r.getItens().size();indice++){
   var item=r.getItens().get(indice);
   // Usa uma cópia para não alterar o conteúdo usado na verificação de reenvio.
   if (item.getId_produto() == null && r.getId_fornecedor() != null) {
    var copia = new CompraRequest.Item();
    org.springframework.beans.BeanUtils.copyProperties(item, copia);
    copia.setDetalhes(Objects.requireNonNullElse(item.getDetalhes(),DetalhesProduto.VAZIO)
        .comFornecedorPadrao(fornecedor));
    item = copia;
   }
   var produto=xml==null?entrada.receber(item,autor):entrada.receberXml(item,autor);
   repository.item(id,produto,item,totaisItens.get(indice));
  }
  var titulo=new FinanceiroTituloRequest();titulo.setTipo("PAGAR");titulo.setDescricao(("PRODUTO".equals(r.getOrigem())?"Entrada sem nota #":"Compra #")+id+(texto(r.getNumero_documento())==null?"":" - "+r.getNumero_documento().trim()));titulo.setEntidade_nome(fornecedor);titulo.setId_fornecedor(r.getId_fornecedor());titulo.setCategoria(r.getCategoria()==null?"COMPRA_ESTOQUE":r.getCategoria());titulo.setCompetencia(r.getData_compra());titulo.setVencimento(r.getVencimento());titulo.setValor(total);titulo.setObservacoes(r.getObservacoes());
  int idTitulo=financeiro.salvar(null,titulo,autor);repository.vincularTitulo(id,idTitulo);
  if(r.isJa_pago()){var baixa=new FinanceiroBaixaRequest();baixa.setValor(total);baixa.setData_pagamento(r.getData_pagamento());baixa.setForma_pagamento(r.getForma_pagamento());baixa.setObservacoes("Pagamento informado na compra #"+id);financeiro.baixar("MANUAL",idTitulo,baixa,autor);}
  return id;
 }
 @Transactional public void cancelar(int id,String motivo){
  if(motivo==null||motivo.isBlank()||motivo.length()>500)erro("Informe o motivo do cancelamento, com ate 500 caracteres.");
  repository.bloquearCatalogo();try{repository.bloquear(id);}catch(EmptyResultDataAccessException e){throw new DefaultErrorException("Compra nao encontrada.",HttpStatus.NOT_FOUND);}
  var compra=repository.buscar(id);if("CANCELADA".equals(compra.get("status")))return;
  int titulo=((Number)compra.get("id_titulo_financeiro")).intValue();financeiro.bloquear("MANUAL",titulo);
  if(financeiro.buscar("MANUAL",titulo).getValor_baixado().signum()>0)conflito("Estorne as baixas no Financeiro antes de cancelar a compra.");
  Map<Integer,BigDecimal> quantidades=new TreeMap<>();for(var item:repository.itens(id))quantidades.merge(((Number)item.get("id_produto")).intValue(),new BigDecimal(item.get("quantidade").toString()),BigDecimal::add);
  for(var entry:quantidades.entrySet()){var produto=repository.produto(entry.getKey());if(new BigDecimal(produto.get("estoque_atual").toString()).compareTo(entry.getValue())<0)conflito("Estoque insuficiente para estornar a entrada desta compra.");repository.saidaCancelamento(entry.getKey(),entry.getValue());}
  financeiro.cancelar(titulo);repository.cancelar(id,motivo.trim(),usuario.buscarIdUsuarioAtual());
 }
 private BigDecimal totalItem(CompraRequest.Item i){var total=i.getQuantidade().multiply(i.getValor_unitario()).setScale(2,RoundingMode.HALF_UP);if(total.compareTo(LIMITE)>0)erro("Valor do item acima do limite.");return total;}
 private String texto(String s){return s==null||s.isBlank()?null:s.trim();}
 private String resumo(CompraRequest r){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(new ObjectMapper().findAndRegisterModules().writeValueAsBytes(r)));}catch(Exception e){throw new IllegalStateException("Erro ao identificar compra",e);}}
 private void erro(String s){throw new DefaultErrorException(s,HttpStatus.BAD_REQUEST);}
 private void conflito(String s){throw new DefaultErrorException(s,HttpStatus.CONFLICT);}
}
