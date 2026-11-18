package br.com.flinformatica.sistema_controle_equipamentos.services;

import java.math.BigDecimal;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.dao.EmptyResultDataAccessException;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.CompraRepository;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CompraRequest;

/** Regra compartilhada para entradas manuais e para o futuro adaptador XML. */
@Service @lombok.RequiredArgsConstructor
public class EntradaProdutoService {
 private final CompraRepository repository;
 @Transactional(propagation=org.springframework.transaction.annotation.Propagation.MANDATORY)
 public Map<String,Object> receber(CompraRequest.Item item,int usuario){
  repository.bloquearCatalogo();
  Integer id=item.getId_produto();
  if(id==null){
   List<Integer> encontrados=item.getCodigo()==null?List.of():repository.procurarExato("codigo",item.getCodigo());
   if(encontrados.isEmpty()){
    encontrados=repository.procurarExato("nome",item.getNome());
    if(encontrados.size()==1 && item.getCodigo()!=null){var existente=repository.produto(encontrados.get(0));if(!Objects.equals(item.getCodigo(),existente.get("codigo")))conflito("Ja existe produto com este nome e outro codigo. Selecione o produto ou diferencie o nome.");}
   }
   if(encontrados.size()>1)conflito("Mais de um produto corresponde ao codigo ou nome. Selecione o produto na consulta.");
   id=encontrados.isEmpty()?repository.novoProduto(item,usuario):encontrados.get(0);
  }
  Map<String,Object> produto;
  try{produto=repository.produto(id);}catch(EmptyResultDataAccessException e){throw new DefaultErrorException("Produto selecionado nao encontrado.",HttpStatus.NOT_FOUND);}
  if(!Boolean.TRUE.equals(produto.get("ativo")) && !Objects.toString(produto.get("ativo")).equals("1"))conflito("O produto esta inativo. Confira seu cadastro antes da compra.");
  if(!item.getUnidade_medida().equalsIgnoreCase(produto.get("unidade_medida").toString().trim()))conflito("A unidade da compra deve ser igual a unidade do produto. Conversao de embalagens precisa ser informada antes da entrada.");
  BigDecimal estoque=new BigDecimal(produto.get("estoque_atual").toString()).add(item.getQuantidade());
  if(estoque.compareTo(new BigDecimal("999999999.999"))>0)conflito("O estoque ultrapassa o limite do cadastro.");
  repository.entrada(id,item);
  return produto;
 }
 private void conflito(String mensagem){throw new DefaultErrorException(mensagem,HttpStatus.CONFLICT);}
}
