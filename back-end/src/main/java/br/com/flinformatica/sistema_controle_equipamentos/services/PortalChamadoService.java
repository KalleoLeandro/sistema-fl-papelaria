package br.com.flinformatica.sistema_controle_equipamentos.services;
import java.util.*;
import java.time.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import jakarta.validation.Validator;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.PortalChamadoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AbrirChamadoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
@Service @lombok.RequiredArgsConstructor @Transactional(readOnly=true)
public class PortalChamadoService {
 private final PortalChamadoRepository repository;private final CurrentUserService usuario;private final Validator validator;
 private final AtualizacoesService atualizacoes;
 private Map<String,Object> contexto(boolean bloquear){try{return repository.contexto(usuario.buscarIdUsuarioAtual(),bloquear);}catch(EmptyResultDataAccessException e){throw new DefaultErrorException("Usuario sem empresa vinculada para acesso ao portal.",HttpStatus.FORBIDDEN);}}
 public Map<String,Object> contexto(){return contexto(false);}
 public Map<String,Object> listar(int page,int limit){if(page<1||page>1000000||limit<1||limit>100)throw new DefaultErrorException("Paginacao invalida.",HttpStatus.BAD_REQUEST);int empresa=((Number)contexto(false).get("id_empresa")).intValue();var resultado=repository.listar(empresa,page,limit);for(var item:(List<Map<String,Object>>)resultado.get("lista"))textoSeguro(item);return resultado;}
 public Map<String,Object> buscar(int id){
  int empresa = ((Number) contexto(false).get("id_empresa")).intValue();
  var chamado = buscarDaEmpresa(empresa, id);
  int os = ((Number) chamado.get("id_os")).intValue();
  chamado.put("orcamento", repository.orcamento(os));
  return chamado;
 }
 private Map<String,Object> buscarDaEmpresa(int empresa,int id){try{return textoSeguro(repository.buscar(empresa,id));}catch(EmptyResultDataAccessException e){throw new DefaultErrorException("Chamado nao encontrado.",HttpStatus.NOT_FOUND);}}
 @Transactional public Map<String,Object> abrir(AbrirChamadoRequest r){
  if(r==null||!validator.validate(r).isEmpty())throw new DefaultErrorException("Informe a descricao do chamado.",HttpStatus.BAD_REQUEST);
  var c=contexto(true);int empresa=((Number)c.get("id_empresa")).intValue(),autor=((Number)c.get("id_usuario")).intValue();
  Integer id=repository.existente(r.chave_abertura(),empresa,autor);if(id!=null)return buscarDaEmpresa(empresa,id);
  Object habilitado=c.get("pode_abrir");if(!Boolean.TRUE.equals(habilitado)&&!(habilitado instanceof Number n&&n.intValue()==1))throw new DefaultErrorException("A empresa precisa de contrato vigente para abrir chamados.",HttpStatus.FORBIDDEN);
  id=repository.abrir(c,r,LocalDateTime.now(ZoneId.of("America/Sao_Paulo")));
  atualizacoes.empresa(empresa);
  return buscarDaEmpresa(empresa,id);
 }
 private Map<String,Object> textoSeguro(Map<String,Object> item){for(String campo:List.of("descricao","descricao_atual")){String texto=Objects.toString(item.get(campo),"");item.put(campo,org.springframework.web.util.HtmlUtils.htmlUnescape(texto.replaceAll("(?s)<[^>]*>"," ")).trim());}return item;}
}
