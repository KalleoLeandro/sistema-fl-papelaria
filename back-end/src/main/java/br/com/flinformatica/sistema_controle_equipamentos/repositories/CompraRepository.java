package br.com.flinformatica.sistema_controle_equipamentos.repositories;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.PeriodoListagem;

import java.util.*;
import java.math.BigDecimal;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CompraRequest;

@Repository @lombok.RequiredArgsConstructor
public class CompraRepository {
 private final NamedParameterJdbcTemplate jdbc;
 private static final String CONSULTA="SELECT c.*, DATE_FORMAT(c.data_compra,'%Y-%m-%d') data_compra, DATE_FORMAT(COALESCE((SELECT t.vencimento FROM financeiro_titulos t WHERE t.id=c.id_titulo_financeiro),c.vencimento),'%Y-%m-%d') vencimento, (SELECT COALESCE(SUM(b.valor),0) FROM financeiro_baixas b WHERE b.id_titulo=c.id_titulo_financeiro AND NOT b.estornado) valor_pago FROM compras c";
 public void bloquearCatalogo(){jdbc.queryForObject("SELECT id FROM compras_catalogo_lock WHERE id=1 FOR UPDATE",new MapSqlParameterSource(),Integer.class);}
 public Map<String,Object> operacao(String chave){var lista=jdbc.queryForList("SELECT id,resumo_requisicao FROM compras WHERE chave_operacao=:chave",new MapSqlParameterSource("chave",chave));return lista.isEmpty()?null:lista.get(0);}
 public boolean existeNfe(String chave){return compraPorNfe(chave)!=null;}
 public Integer compraPorNfe(String chave){
  var ids=jdbc.queryForList("SELECT id FROM compras WHERE chave_nfe=:chave",new MapSqlParameterSource("chave",chave),Integer.class);
  return ids.isEmpty()?null:ids.getFirst();
 }
 public String fornecedor(int id){return jdbc.queryForObject("SELECT COALESCE(NULLIF(nome_fantasia,''),razao_social) FROM fornecedores WHERE id=:id FOR SHARE",new MapSqlParameterSource("id",id),String.class);}
 public Map<String,Object> listar(int page,int limit,String pesquisa,PeriodoListagem periodo){var p=new MapSqlParameterSource("pesquisa","%"+pesquisa+"%").addValue("limit",limit).addValue("offset",(page-1)*limit);String where=" WHERE (c.fornecedor_nome LIKE :pesquisa OR c.numero_documento LIKE :pesquisa OR CAST(c.id AS CHAR) LIKE :pesquisa)" + PeriodoListagem.filtro(periodo,"c.data_compra",p);return Map.of("lista",jdbc.queryForList(CONSULTA+where+ OrdenacaoPagina.COMPRAS.sql() + " LIMIT :limit OFFSET :offset",p),"total",jdbc.queryForObject("SELECT COUNT(*) FROM compras c"+where,p,Long.class));}
 public Map<String,Object> buscar(int id){return jdbc.queryForMap(CONSULTA+" WHERE c.id=:id",new MapSqlParameterSource("id",id));}
 public List<Map<String,Object>> itens(int id){return jdbc.queryForList("SELECT * FROM compra_itens WHERE id_compra=:id ORDER BY id",new MapSqlParameterSource("id",id));}
 public void bloquear(int id){jdbc.queryForObject("SELECT id FROM compras WHERE id=:id FOR UPDATE",new MapSqlParameterSource("id",id),Integer.class);}
 public int cadastrar(CompraRequest r,String fornecedor,BigDecimal subtotal,BigDecimal total,String hash,int usuario){var p=new MapSqlParameterSource("fornecedor",r.getId_fornecedor()).addValue("nome",fornecedor).addValue("data",r.getData_compra()).addValue("vencimento",r.getVencimento()).addValue("documento",r.getNumero_documento()).addValue("nfe",r.getChave_nfe()).addValue("chave",r.getChave_operacao()).addValue("hash",hash).addValue("subtotal",subtotal).addValue("desconto",r.getDesconto()).addValue("frete",r.getFrete()).addValue("outras",r.getOutras_despesas()).addValue("total",total).addValue("observacoes",r.getObservacoes()).addValue("usuario",usuario).addValue("origem",r.getOrigem());var key=new GeneratedKeyHolder();jdbc.update("INSERT INTO compras(origem,id_fornecedor,fornecedor_nome,data_compra,vencimento,numero_documento,chave_nfe,chave_operacao,resumo_requisicao,subtotal,desconto,frete,outras_despesas,total,observacoes,id_usuario_criacao) VALUES(:origem,:fornecedor,:nome,:data,:vencimento,:documento,:nfe,:chave,:hash,:subtotal,:desconto,:frete,:outras,:total,:observacoes,:usuario)",p,key,new String[]{"id"});return Objects.requireNonNull(key.getKey()).intValue();}
 public void vincularTitulo(int compra,int titulo){jdbc.update("UPDATE compras SET id_titulo_financeiro=:titulo WHERE id=:id",new MapSqlParameterSource("id",compra).addValue("titulo",titulo));}
 public void item(int compra,Map<String,Object> produto,CompraRequest.Item item,BigDecimal total){jdbc.update("INSERT INTO compra_itens(id_compra,id_produto,codigo,nome,unidade_medida,quantidade,valor_unitario,valor_total) VALUES(:compra,:produto,:codigo,:nome,:unidade,:quantidade,:valor,:total)",new MapSqlParameterSource("compra",compra).addValue("produto",produto.get("id")).addValue("codigo",produto.get("codigo")).addValue("nome",produto.get("nome")).addValue("unidade",produto.get("unidade_medida")).addValue("quantidade",item.getQuantidade()).addValue("valor",item.getValor_unitario()).addValue("total",total));}

 public List<Map<String,Object>> produtos(String campo, String pesquisa) {
  boolean codigo = campo.equals("codigo");
  String campos = "SELECT p.codigo AS id,LPAD(p.codigo,GREATEST(6,CHAR_LENGTH(p.codigo)),'0') AS codigo,p.ncm,p.nome,p.descricao,p.unidade_medida,p.valor_venda,"
      + "p.estoque_atual,p.estoque_minimo,p.ativo";
  if (!codigo) {
   return jdbc.queryForList(campos + " FROM produtos p WHERE p.nome LIKE :termo "
       + "ORDER BY (p.nome=:exato) DESC,p.nome,p.codigo LIMIT 15",
       Map.of("termo","%"+pesquisa+"%","exato",pesquisa));
  }

  // A leitura deve reconhecer os mesmos GTINs e códigos adicionais que a confirmação.
  var ids = new CodigosProduto(jdbc).buscar(pesquisa);
  if (!ids.isEmpty()) {
   return jdbc.queryForList(campos + ", :codigo AS codigoEncontrado FROM produtos p "
       + "WHERE p.codigo IN (:ids) ORDER BY p.nome,p.codigo",
       Map.of("codigo",pesquisa,"ids",ids));
  }
  return jdbc.queryForList(campos + """
      , c.encontrado AS codigoEncontrado
      FROM produtos p LEFT JOIN (
         SELECT id_produto, MIN(codigo) encontrado FROM produto_codigos
         WHERE codigo LIKE :termo GROUP BY id_produto
      ) c ON c.id_produto=p.codigo
      WHERE LPAD(p.codigo,GREATEST(6,CHAR_LENGTH(p.codigo)),'0') LIKE :termo OR c.id_produto IS NOT NULL
      ORDER BY p.nome,p.codigo LIMIT 15
      """,Map.of("termo","%"+pesquisa+"%"));
 }

 public void vincularCodigos(int id,List<String> codigos) {
  new CodigosProduto(jdbc).vincular(id,codigos,false);
 }

 public Map<String,Object> produto(int id){return jdbc.queryForMap("SELECT codigo AS id, LPAD(codigo,GREATEST(6,CHAR_LENGTH(codigo)),'0') AS codigo, nome, unidade_medida, estoque_atual, ativo, valor_venda, estoque_minimo, ncm FROM produtos WHERE codigo=:id FOR UPDATE",new MapSqlParameterSource("id",id));}
 public List<Integer> procurarExato(String campo,String valor) {
  if ("codigo".equals(campo)) return new CodigosProduto(jdbc).buscar(valor);
  return jdbc.queryForList("SELECT codigo FROM produtos WHERE TRIM(nome)=:valor ORDER BY codigo",Map.of("valor",valor),Integer.class);
 }
 public ProdutoVinculado produtoPorId(int id) {
  return jdbc.queryForObject("""
      SELECT codigo AS id,LPAD(codigo,GREATEST(6,CHAR_LENGTH(codigo)),'0') AS codigo,nome,unidade_medida,estoque_atual,estoque_minimo,valor_venda,ativo FROM produtos WHERE codigo=:id
      """,new MapSqlParameterSource("id",id),(rs,linha)->new ProdutoVinculado(rs.getInt("id"),rs.getString("codigo"),
      rs.getString("nome"),rs.getString("unidade_medida"),rs.getBigDecimal("estoque_atual"),
      rs.getBigDecimal("estoque_minimo"),rs.getBigDecimal("valor_venda"),rs.getBoolean("ativo")));
 }
 public record ProdutoVinculado(int id,String codigo,String nome,String unidade,BigDecimal estoque,
     BigDecimal estoqueMinimo,BigDecimal valorVenda,boolean ativo) {}
 public List<Integer> procurarCodigoBarras(String codigo) {
  return new CodigosProduto(jdbc).buscar(codigo);
 }
 public void somarEstoque(int id, BigDecimal quantidade) {
  jdbc.update("UPDATE produtos SET estoque_atual=estoque_atual+:quantidade WHERE codigo=:id",
      new MapSqlParameterSource("id",id).addValue("quantidade",quantidade));
 }
 public List<Integer> procurarNomeEUnidade(String nome,String unidade) {
  return jdbc.queryForList("SELECT codigo FROM produtos WHERE TRIM(nome)=:nome AND TRIM(unidade_medida)=:unidade ORDER BY codigo",
      new MapSqlParameterSource("nome",nome).addValue("unidade",unidade),Integer.class);
 }
 public int novoProduto(CompraRequest.Item r, int usuario) {
  var key = new GeneratedKeyHolder();
  var params = new MapSqlParameterSource("usuario", usuario)
      .addValue("ncm", r.getNcm()).addValue("nome", r.getNome()).addValue("unidade", r.getUnidade_medida())
      .addValue("venda", Objects.requireNonNullElse(r.getValor_venda(), BigDecimal.ZERO))
      .addValue("minimo", Objects.requireNonNullElse(r.getEstoque_minimo(), BigDecimal.ZERO));
  jdbc.update("""
      INSERT INTO produtos(id_usuario_criacao,ncm,nome,descricao,unidade_medida,valor_venda,
          estoque_atual,estoque_minimo,ativo,categoria,marca,fornecedor_principal,codigo_ref,cest)
      VALUES(:usuario,NULLIF(:ncm,''),:nome,:descricao,:unidade,:venda,0,:minimo,TRUE,
          :categoria,:marca,:fornecedorPrincipal,:codigoRef,:cest)
      """, ProdutoRepository.preencherDetalhes(jdbc,params,r.getDetalhes(),r.getDescricao()),key,new String[]{"codigo"});
  int codigo = Objects.requireNonNull(key.getKey()).intValue();
  if (r.getCodigo()!=null && !r.getCodigo().isBlank()) vincularCodigos(codigo,List.of(r.getCodigo()));
  return codigo;
 }
 public void entrada(int id,CompraRequest.Item r){jdbc.update("UPDATE produtos SET estoque_atual=estoque_atual+:qtd,valor_venda=COALESCE(:venda,valor_venda) WHERE codigo=:id",new MapSqlParameterSource("id",id).addValue("qtd",r.getQuantidade()).addValue("venda",r.getValor_venda()));}
 public void saidaCancelamento(int id,BigDecimal quantidade){jdbc.update("UPDATE produtos SET estoque_atual=estoque_atual-:quantidade WHERE codigo=:id",new MapSqlParameterSource("id",id).addValue("quantidade",quantidade));}
 public void cancelar(int id,String motivo,int usuario){jdbc.update("UPDATE compras SET status='CANCELADA',cancelado_em=NOW(),id_usuario_cancelamento=:usuario,motivo_cancelamento=:motivo WHERE id=:id",new MapSqlParameterSource("id",id).addValue("usuario",usuario).addValue("motivo",motivo));}
}
