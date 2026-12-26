package br.com.flinformatica.sistema_controle_equipamentos.repositories;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.*;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.*;
@Repository @lombok.RequiredArgsConstructor
public class FinanceiroRepository {
 private final NamedParameterJdbcTemplate jdbc;
 public record Categoria(String codigo,String nome,String grupo) {}

 public List<Categoria> categorias(String tipo) {
  return jdbc.query("SELECT codigo,nome,grupo FROM financeiro_categorias WHERE tipo=:tipo ORDER BY nome",
    Map.of("tipo",tipo),(rs,i)->new Categoria(rs.getString(1),rs.getString(2),rs.getString(3)));
 }

 public Categoria criarCategoria(String tipo,String nome,String grupo) {
  var categoria=new Categoria("CAT_"+UUID.randomUUID(),nome,grupo);
  jdbc.update("INSERT INTO financeiro_categorias(codigo,tipo,nome,grupo) VALUES (:codigo,:tipo,:nome,:grupo)",
    Map.of("codigo",categoria.codigo(),"tipo",tipo,"nome",nome,"grupo",grupo));
  return categoria;
 }

 public boolean categoriaValida(String tipo,String codigo) {
  return categoriaValida(tipo,codigo,null);
 }

 public boolean categoriaValida(String tipo,String codigo,String grupo) {
  return codigo!=null && jdbc.queryForObject(
    "SELECT COUNT(*) FROM financeiro_categorias WHERE tipo=:tipo AND BINARY codigo=:codigo AND (:grupo IS NULL OR grupo=:grupo)",
    new MapSqlParameterSource("tipo",tipo).addValue("codigo",codigo).addValue("grupo",grupo),Integer.class)>0;
 }

 private static final BeanPropertyRowMapper<FinanceiroConta> CONTA=BeanPropertyRowMapper.newInstance(FinanceiroConta.class);
 private static final BeanPropertyRowMapper<FinanceiroMovimento> MOVIMENTO=BeanPropertyRowMapper.newInstance(FinanceiroMovimento.class);
 private static final String COLUNA_RECEBIMENTO_OS = """
  , (financeiro_contas.origem_tipo='OS' AND EXISTS (
      SELECT 1 FROM os_preparacoes op WHERE op.id_os=financeiro_contas.origem_id
        AND JSON_UNQUOTE(JSON_EXTRACT(op.dados,'$.status'))='FINALIZADA'
  )) AS servicos_os_recebiveis
  """;
 public Map<String,Object> contas(String tipo,LocalDate inicio,LocalDate fim,String pesquisa,String situacao,int page,int limit,LocalDate hoje) {
  String where=" WHERE tipo=:tipo AND vencimento BETWEEN :inicio AND :fim AND (descricao LIKE :pesquisa OR entidade_nome LIKE :pesquisa)";
  var p=new MapSqlParameterSource("tipo",tipo).addValue("inicio",inicio).addValue("fim",fim).addValue("pesquisa","%"+pesquisa+"%")
   .addValue("hoje",hoje).addValue("limit",limit).addValue("offset",(page-1)*limit);
  var resumo=jdbc.queryForMap("SELECT COALESCE(SUM(IF(NOT cancelado,valor,0)),0) total,COALESCE(SUM(IF(NOT cancelado AND vencimento<:hoje,saldo,0)),0) vencidos,COALESCE(SUM(IF(NOT cancelado AND vencimento=:hoje,saldo,0)),0) vencem_hoje,COALESCE(SUM(IF(NOT cancelado AND vencimento>:hoje,saldo,0)),0) a_vencer,COALESCE(SUM(IF(NOT cancelado,valor_baixado,0)),0) baixado FROM financeiro_contas"+where,p);
  String status=switch(situacao){case "VENCIDO"->" AND NOT cancelado AND saldo>0 AND vencimento<:hoje";case "HOJE"->" AND NOT cancelado AND saldo>0 AND vencimento=:hoje";case "A_VENCER"->" AND NOT cancelado AND saldo>0 AND vencimento>:hoje";case "PENDENTE"->" AND NOT cancelado AND saldo>0";case "QUITADO","PARCIAL","CANCELADO","ABERTO"->" AND situacao=:situacao";default->"";};
  p.addValue("situacao",situacao);
  var lista=jdbc.query("SELECT financeiro_contas.*, (SELECT c.id FROM compras c WHERE financeiro_contas.origem_tipo='MANUAL' AND c.id_titulo_financeiro=financeiro_contas.origem_id LIMIT 1) AS id_compra"+COLUNA_RECEBIMENTO_OS+" FROM financeiro_contas"+where+status+ OrdenacaoPagina.CONTAS.sql() + " LIMIT :limit OFFSET :offset",p,CONTA);
  Long total=jdbc.queryForObject("SELECT COUNT(*) FROM financeiro_contas"+where+status,p,Long.class);
  return Map.of("lista",lista,"total",total==null?0:total,"resumo",resumo,"hoje",hoje);
 }
 public FinanceiroConta buscar(String origem,int id) {return jdbc.queryForObject("SELECT financeiro_contas.*, (SELECT c.id FROM compras c WHERE financeiro_contas.origem_tipo='MANUAL' AND c.id_titulo_financeiro=financeiro_contas.origem_id LIMIT 1) AS id_compra"+COLUNA_RECEBIMENTO_OS+" FROM financeiro_contas WHERE origem_tipo=:origem AND origem_id=:id",new MapSqlParameterSource("origem",origem).addValue("id",id),CONTA);}
 public void bloquear(String origem,int id) {
  String tabela=switch(origem){case "MANUAL"->"financeiro_titulos";case "VENDA"->"vendas";case "OS"->"ordens_servico";default->throw new IllegalArgumentException("Origem invalida");};
  jdbc.queryForObject("SELECT id FROM "+tabela+" WHERE id=:id FOR UPDATE",new MapSqlParameterSource("id",id),Integer.class);
 }
 public Map<String,Object> detalhe(String origem,int id) {
  var p=new MapSqlParameterSource("origem",origem).addValue("id",id);
  var conta=buscar(origem,id);
  var pagamentos=jdbc.query("SELECT * FROM financeiro_movimentos WHERE origem_tipo=:origem AND origem_id=:id ORDER BY data_movimento DESC",p,MOVIMENTO);
  var dados=origem.equals("MANUAL") ? jdbc.queryForMap("SELECT observacoes FROM financeiro_titulos WHERE id=:id",p) : new HashMap<String,Object>();
  var historico=origem.equals("MANUAL") ? jdbc.queryForList("SELECT id,data_pagamento,valor,forma_pagamento,estornado,motivo_estorno FROM financeiro_baixas WHERE id_titulo=:id ORDER BY data_pagamento DESC,id DESC",p) : List.of();
  return Map.of("conta",conta,"pagamentos",pagamentos,"observacoes",Objects.toString(dados.get("observacoes"),""),"historico_baixas",historico);
 }
 public String fornecedor(int id) {return jdbc.queryForObject("SELECT COALESCE(NULLIF(nome_fantasia,''),razao_social) FROM fornecedores WHERE id=:id",new MapSqlParameterSource("id",id),String.class);}
 public int salvar(Integer id,FinanceiroTituloRequest r,int usuario) {
  var p=new BeanPropertySqlParameterSource(r);
  if(id==null){var key=new GeneratedKeyHolder();var params=new MapSqlParameterSource();for(String nome:p.getReadablePropertyNames())if(!nome.equals("class"))params.addValue(nome,p.getValue(nome));params.addValue("usuario",usuario);
   jdbc.update("INSERT INTO financeiro_titulos(tipo,descricao,entidade_nome,id_fornecedor,categoria,competencia,vencimento,valor,observacoes,id_usuario_criacao) VALUES(:tipo,:descricao,:entidade_nome,:id_fornecedor,:categoria,:competencia,:vencimento,:valor,:observacoes,:usuario)",params,key,new String[]{"id"});return Objects.requireNonNull(key.getKey()).intValue();}
  var params=new MapSqlParameterSource("id",id);for(String nome:p.getReadablePropertyNames())if(!nome.equals("class"))params.addValue(nome,p.getValue(nome));
  jdbc.update("UPDATE financeiro_titulos SET tipo=:tipo,descricao=:descricao,entidade_nome=:entidade_nome,id_fornecedor=:id_fornecedor,categoria=:categoria,competencia=:competencia,vencimento=:vencimento,valor=:valor,observacoes=:observacoes WHERE id=:id",params);return id;
 }
 public void vencimento(String origem,int id,LocalDate vencimento) {
  var p=new MapSqlParameterSource("origem",origem).addValue("id",id).addValue("vencimento",vencimento);
  if(origem.equals("MANUAL"))jdbc.update("UPDATE financeiro_titulos SET vencimento=:vencimento WHERE id=:id",p);
  else jdbc.update("INSERT INTO financeiro_vencimentos(origem_tipo,origem_id,vencimento) VALUES(:origem,:id,:vencimento) ON DUPLICATE KEY UPDATE vencimento=:vencimento",p);
 }
 public void cancelar(int id){jdbc.update("UPDATE financeiro_titulos SET cancelado=TRUE WHERE id=:id",new MapSqlParameterSource("id",id));}
 public boolean herdouPagamentosOs(int id) {return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM financeiro_documentos d JOIN ordem_servico_pagamentos p ON p.id_ordem_servico=d.id_os WHERE d.origem_tipo='VENDA' AND d.origem_id=:id AND NOT EXISTS(SELECT 1 FROM pagamentos p2 WHERE p2.id_venda=:id))",new MapSqlParameterSource("id",id),Boolean.class));}
 public void baixar(String origem,int id,FinanceiroBaixaRequest r,int usuario) {
  var p=new MapSqlParameterSource("id",id).addValue("valor",r.getValor()).addValue("data",r.getData_pagamento()).addValue("forma",r.getForma_pagamento()).addValue("observacoes",r.getObservacoes()).addValue("usuario",usuario);
  if(origem.equals("VENDA"))jdbc.update("INSERT INTO pagamentos(id_venda,data_pagamento,forma_pagamento,valor_pago,troco,observacoes) VALUES(:id,TIMESTAMP(:data,'12:00:00'),:forma,:valor,0,:observacoes)",p);
  else if(origem.equals("OS"))jdbc.update("INSERT INTO ordem_servico_pagamentos(id_ordem_servico,data_pagamento,forma_pagamento,valor_pago,troco,observacoes) VALUES(:id,TIMESTAMP(:data,'12:00:00'),:forma,:valor,0,:observacoes)",p);
  else jdbc.update("INSERT INTO financeiro_baixas(id_titulo,data_pagamento,valor,forma_pagamento,observacoes,id_usuario_criacao) VALUES(:id,:data,:valor,:forma,:observacoes,:usuario)",p);
 }
 public int tituloDaBaixa(int baixa){return jdbc.queryForObject("SELECT id_titulo FROM financeiro_baixas WHERE id=:id",new MapSqlParameterSource("id",baixa),Integer.class);}
 public void estornar(int baixa,String motivo){jdbc.update("UPDATE financeiro_baixas SET estornado=TRUE,motivo_estorno=:motivo,estornado_em=NOW() WHERE id=:id AND estornado=FALSE",new MapSqlParameterSource("id",baixa).addValue("motivo",motivo));}
 public Map<String,Object> fluxo(LocalDate inicio,LocalDate fim,int page,int limit) {
  var p=new MapSqlParameterSource("inicio",inicio).addValue("fim",fim).addValue("limit",limit).addValue("offset",(page-1)*limit);
  BigDecimal anterior=jdbc.queryForObject("SELECT COALESCE(SUM(IF(tipo='RECEBER',valor,-valor)),0) FROM financeiro_movimentos WHERE data_movimento<:inicio",p,BigDecimal.class);
  var realizado=jdbc.queryForList("SELECT data_movimento AS data, SUM(IF(tipo='RECEBER',valor,0)) entradas,SUM(IF(tipo='PAGAR',valor,0)) saidas FROM financeiro_movimentos WHERE data_movimento BETWEEN :inicio AND :fim GROUP BY data_movimento ORDER BY data_movimento",p);
  var previstos=jdbc.queryForList("SELECT GREATEST(vencimento,:inicio) AS data,SUM(IF(tipo='RECEBER',saldo,0)) entradas,SUM(IF(tipo='PAGAR',saldo,0)) saidas FROM financeiro_contas WHERE NOT cancelado AND saldo>0 AND vencimento<=:fim GROUP BY GREATEST(vencimento,:inicio)",p);
  var movimentos=jdbc.query("SELECT * FROM financeiro_movimentos WHERE data_movimento BETWEEN :inicio AND :fim" + OrdenacaoPagina.MOVIMENTOS.sql() + " LIMIT :limit OFFSET :offset",p,MOVIMENTO);
  Long total=jdbc.queryForObject("SELECT COUNT(*) FROM financeiro_movimentos WHERE data_movimento BETWEEN :inicio AND :fim",p,Long.class);
  return Map.of("saldo_anterior",anterior==null?BigDecimal.ZERO:anterior,"realizado",realizado,"previstos",previstos,"movimentos",movimentos,"total",total==null?0:total);
 }
 public List<Map<String,Object>> dreReceitas(LocalDate inicio,LocalDate fim){return jdbc.queryForList("SELECT DATE_FORMAT(competencia,'%Y-%m') mes,origem_tipo,COALESCE(c.grupo,d.categoria) categoria,SUM(valor_bruto) bruto,SUM(desconto) desconto,SUM(valor) liquido FROM financeiro_documentos d LEFT JOIN financeiro_categorias c ON c.codigo=d.categoria WHERE NOT cancelado AND competencia BETWEEN :inicio AND :fim GROUP BY DATE_FORMAT(competencia,'%Y-%m'),origem_tipo,COALESCE(c.grupo,d.categoria)",new MapSqlParameterSource("inicio",inicio).addValue("fim",fim));}
 public List<Map<String,Object>> dreCustos(LocalDate inicio,LocalDate fim) {return jdbc.queryForList("SELECT DATE_FORMAT(v.data_venda,'%Y-%m') mes,SUM(i.quantidade*COALESCE(i.valor_custo_unitario,0)) custo,0 estimados,SUM(IF(i.valor_custo_unitario IS NULL,1,0)) sem_custo FROM venda_itens i JOIN vendas v ON v.id=i.id_venda WHERE v.status='FINALIZADA' AND i.tipo_item='PRODUTO' AND DATE(v.data_venda) BETWEEN :inicio AND :fim GROUP BY DATE_FORMAT(v.data_venda,'%Y-%m')",new MapSqlParameterSource("inicio",inicio).addValue("fim",fim));}
 public boolean compraVinculada(int titulo){return jdbc.queryForObject("SELECT COUNT(*) FROM compras WHERE id_titulo_financeiro=:titulo AND status='CONFIRMADA'",new MapSqlParameterSource("titulo",titulo),Integer.class)>0;}
}
