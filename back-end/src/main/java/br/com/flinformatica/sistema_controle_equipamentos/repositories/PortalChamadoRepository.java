package br.com.flinformatica.sistema_controle_equipamentos.repositories;
import java.util.*;
import java.time.LocalDateTime;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AbrirChamadoRequest;
@Repository @lombok.RequiredArgsConstructor
public class PortalChamadoRepository {
 private final NamedParameterJdbcTemplate jdbc;
 private static final String CHAMADO="SELECT t.id,a.id id_os,t.solicitante,t.descricao,DATE_FORMAT(COALESCE(t.aberto_em,t.data_inicio),'%Y-%m-%dT%H:%i:%s') aberto_em,a.status_atendimento,a.prioridade,a.tipo_atendimento,a.executores,a.descricao descricao_atual,DATE_FORMAT(a.data_inicio,'%Y-%m-%dT%H:%i:%s') data_inicio,DATE_FORMAT(a.data_fim,'%Y-%m-%dT%H:%i:%s') data_fim,a.motivo_cancelamento,DATE_FORMAT(a.atualizado_em,'%Y-%m-%dT%H:%i:%s') atualizado_em FROM chamados t JOIN ordens_servico a ON a.id_chamado=t.id AND a.id_empresa=t.id_empresa WHERE t.id_empresa=:empresa";
 public Map<String,Object> contexto(int usuario,boolean bloquear){return jdbc.queryForMap("SELECT l.id id_usuario,l.nome,e.id id_empresa,e.nome_fantasia, (e.possui_contrato AND (e.data_inicio IS NULL OR DATE(e.data_inicio)<=:hoje) AND (e.data_fim IS NULL OR DATE(e.data_fim)>=:hoje)) pode_abrir FROM login l JOIN empresas e ON e.id=l.id_empresa WHERE l.id=:usuario AND l.perfil='CLIENTE'"+(bloquear?" FOR UPDATE":""),new MapSqlParameterSource("usuario",usuario).addValue("hoje",java.time.LocalDate.now(java.time.ZoneId.of("America/Sao_Paulo"))));}
 public Integer existente(String chave,int empresa,int usuario){var lista=jdbc.queryForList("SELECT id FROM chamados WHERE chave_abertura=:chave AND id_empresa=:empresa AND id_usuario_criacao=:usuario FOR UPDATE",new MapSqlParameterSource("chave",chave).addValue("empresa",empresa).addValue("usuario",usuario),Integer.class);return lista.isEmpty()?null:lista.get(0);}
 public Map<String,Object> listar(int empresa,int page,int limit){var p=new MapSqlParameterSource("empresa",empresa).addValue("limit",limit).addValue("offset",(page-1)*limit);return Map.of("lista",jdbc.queryForList(CHAMADO+ OrdenacaoPagina.PORTAL.sql() + " LIMIT :limit OFFSET :offset",p),"total",jdbc.queryForObject("SELECT COUNT(*) FROM chamados t JOIN ordens_servico a ON a.id_chamado=t.id AND a.id_empresa=t.id_empresa WHERE t.id_empresa=:empresa",p,Long.class));}
 public Map<String,Object> buscar(int empresa,int id){return jdbc.queryForMap(CHAMADO+" AND t.id=:id",new MapSqlParameterSource("empresa",empresa).addValue("id",id));}
 public Map<String, Object> orcamento(int os) {
  var params = new MapSqlParameterSource("os", os);
  var registros = jdbc.queryForList("""
      SELECT id,codigo,status,validade_em,subtotal,desconto_financeiro,acrescimo_financeiro,total_geral
      FROM orcamentos WHERE id_ordem_servico=:os
      ORDER BY (status NOT IN ('APROVADO','REJEITADO')) DESC, id DESC LIMIT 1
      """, params);
  if (registros.isEmpty()) return null;
  var orcamento = registros.get(0);
  params.addValue("id", orcamento.get("id"));
  orcamento.put("itens", jdbc.queryForList("""
      SELECT id,descricao,quantidade,valor_unitario,valor_total
      FROM orcamento_itens WHERE id_orcamento=:id ORDER BY ordem,id
      """, params));
  return orcamento;
 }

 public int abrir(Map<String,Object> contexto,AbrirChamadoRequest r,LocalDateTime agora){var p=new MapSqlParameterSource("empresa",contexto.get("id_empresa")).addValue("usuario",contexto.get("id_usuario")).addValue("nome",contexto.get("nome")).addValue("descricao",r.descricao().trim()).addValue("titulo",r.titulo()==null?null:r.titulo().strip()).addValue("chave",r.chave_abertura()).addValue("agora",agora);var key=new GeneratedKeyHolder();jdbc.update("INSERT INTO chamados(id_empresa,id_usuario_criacao,solicitante,descricao,tipo_atendimento,executores,status_atendimento,data_inicio,data_fim,aberto_em,chave_abertura,titulo) VALUES(:empresa,:usuario,LEFT(:nome,50),:descricao,NULL,'[]',1,:agora,NULL,:agora,:chave,NULLIF(:titulo,''))",p,key,new String[]{"id"});int id=Objects.requireNonNull(key.getKey()).intValue();p.addValue("atendimento",id);jdbc.update("INSERT INTO ordens_servico(id_chamado,id_empresa,id_usuario_criacao,descricao,tipo_atendimento,executores,status_atendimento,prioridade,data_inicio,status_alterado_em,total) VALUES(:atendimento,:empresa,:usuario,:descricao,NULL,'[]',1,'ALTA',:agora,:agora,0)",p);return id;}
}
