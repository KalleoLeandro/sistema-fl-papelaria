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
 public Map<String,Object> listar(int page,int limit,String pesquisa,PeriodoListagem periodo){var p=new MapSqlParameterSource("pesquisa","%"+pesquisa+"%").addValue("limit",limit).addValue("offset",(page-1)*limit);String where=" WHERE (c.fornecedor_nome LIKE :pesquisa OR c.numero_documento LIKE :pesquisa OR CAST(c.id AS CHAR) LIKE :pesquisa)" + PeriodoListagem.filtro(periodo,"c.data_compra",p);return Map.of("lista",jdbc.queryForList(CONSULTA+where+" ORDER BY c.id DESC LIMIT :limit OFFSET :offset",p),"total",jdbc.queryForObject("SELECT COUNT(*) FROM compras c"+where,p,Long.class));}
 public Map<String,Object> buscar(int id){return jdbc.queryForMap(CONSULTA+" WHERE c.id=:id",new MapSqlParameterSource("id",id));}
 public List<Map<String,Object>> itens(int id){return jdbc.queryForList("SELECT * FROM compra_itens WHERE id_compra=:id ORDER BY id",new MapSqlParameterSource("id",id));}
 public void bloquear(int id){jdbc.queryForObject("SELECT id FROM compras WHERE id=:id FOR UPDATE",new MapSqlParameterSource("id",id),Integer.class);}
 public int cadastrar(CompraRequest r,String fornecedor,BigDecimal subtotal,BigDecimal total,String hash,int usuario){var p=new MapSqlParameterSource("fornecedor",r.getId_fornecedor()).addValue("nome",fornecedor).addValue("data",r.getData_compra()).addValue("vencimento",r.getVencimento()).addValue("documento",r.getNumero_documento()).addValue("nfe",r.getChave_nfe()).addValue("chave",r.getChave_operacao()).addValue("hash",hash).addValue("subtotal",subtotal).addValue("desconto",r.getDesconto()).addValue("frete",r.getFrete()).addValue("outras",r.getOutras_despesas()).addValue("total",total).addValue("observacoes",r.getObservacoes()).addValue("usuario",usuario).addValue("origem",r.getOrigem());var key=new GeneratedKeyHolder();jdbc.update("INSERT INTO compras(origem,id_fornecedor,fornecedor_nome,data_compra,vencimento,numero_documento,chave_nfe,chave_operacao,resumo_requisicao,subtotal,desconto,frete,outras_despesas,total,observacoes,id_usuario_criacao) VALUES(:origem,:fornecedor,:nome,:data,:vencimento,:documento,:nfe,:chave,:hash,:subtotal,:desconto,:frete,:outras,:total,:observacoes,:usuario)",p,key,new String[]{"id"});return Objects.requireNonNull(key.getKey()).intValue();}
 public void vincularTitulo(int compra,int titulo){jdbc.update("UPDATE compras SET id_titulo_financeiro=:titulo WHERE id=:id",new MapSqlParameterSource("id",compra).addValue("titulo",titulo));}
 public void item(int compra,Map<String,Object> produto,CompraRequest.Item item,BigDecimal total){jdbc.update("INSERT INTO compra_itens(id_compra,id_produto,codigo,nome,unidade_medida,quantidade,valor_unitario,valor_total) VALUES(:compra,:produto,:codigo,:nome,:unidade,:quantidade,:valor,:total)",new MapSqlParameterSource("compra",compra).addValue("produto",produto.get("id")).addValue("codigo",produto.get("codigo")).addValue("nome",produto.get("nome")).addValue("unidade",produto.get("unidade_medida")).addValue("quantidade",item.getQuantidade()).addValue("valor",item.getValor_unitario()).addValue("total",total));}
 public List<Map<String,Object>> produtos(String campo,String pesquisa){String coluna=campo.equals("codigo")?"codigo":"nome";return jdbc.queryForList("SELECT id,codigo,nome,descricao,unidade_medida,valor_venda,estoque_atual,estoque_minimo,ativo FROM produtos WHERE "+coluna+" LIKE :termo ORDER BY CASE WHEN "+coluna+"=:exato THEN 0 ELSE 1 END,nome,id LIMIT 15",new MapSqlParameterSource("termo","%"+pesquisa+"%").addValue("exato",pesquisa));}
 public Map<String,Object> produto(int id){return jdbc.queryForMap("SELECT * FROM produtos WHERE id=:id FOR UPDATE",new MapSqlParameterSource("id",id));}
 public List<Integer> procurarExato(String campo,String valor){String coluna=campo.equals("codigo")?"codigo":"nome";return jdbc.queryForList("SELECT id FROM produtos WHERE TRIM("+coluna+")=:valor ORDER BY id",new MapSqlParameterSource("valor",valor),Integer.class);}
 public ProdutoVinculado produtoPorId(int id) {
  return jdbc.queryForObject("""
      SELECT id,codigo,nome,unidade_medida,estoque_atual,estoque_minimo,valor_venda,ativo FROM produtos WHERE id=:id
      """,new MapSqlParameterSource("id",id),(rs,linha)->new ProdutoVinculado(rs.getInt("id"),rs.getString("codigo"),
      rs.getString("nome"),rs.getString("unidade_medida"),rs.getBigDecimal("estoque_atual"),
      rs.getBigDecimal("estoque_minimo"),rs.getBigDecimal("valor_venda"),rs.getBoolean("ativo")));
 }
 public record ProdutoVinculado(int id,String codigo,String nome,String unidade,BigDecimal estoque,
     BigDecimal estoqueMinimo,BigDecimal valorVenda,boolean ativo) {}
 public List<Integer> procurarCodigoBarras(String codigo) {
  return jdbc.queryForList("""
      SELECT id FROM produtos
      WHERE CHAR_LENGTH(TRIM(codigo)) IN (8,12,13,14)
        AND LPAD(TRIM(codigo),14,'0')=LPAD(:codigo,14,'0')
      ORDER BY id
      """,new MapSqlParameterSource("codigo",codigo),Integer.class);
 }
 public void somarEstoque(int id, BigDecimal quantidade) {
  jdbc.update("UPDATE produtos SET estoque_atual=estoque_atual+:quantidade WHERE id=:id",
      new MapSqlParameterSource("id",id).addValue("quantidade",quantidade));
 }
 public List<Integer> procurarNomeEUnidade(String nome,String unidade) {
  return jdbc.queryForList("SELECT id FROM produtos WHERE TRIM(nome)=:nome AND TRIM(unidade_medida)=:unidade ORDER BY id",
      new MapSqlParameterSource("nome",nome).addValue("unidade",unidade),Integer.class);
 }
 public int novoProduto(CompraRequest.Item r,int usuario){var key=new GeneratedKeyHolder();jdbc.update("INSERT INTO produtos(id_usuario_criacao,codigo,nome,descricao,unidade_medida,valor_venda,estoque_atual,estoque_minimo,ativo) VALUES(:usuario,:codigo,:nome,:descricao,:unidade,:venda,0,:minimo,TRUE)",new MapSqlParameterSource("usuario",usuario).addValue("codigo",r.getCodigo()).addValue("nome",r.getNome()).addValue("descricao",r.getDescricao()).addValue("unidade",r.getUnidade_medida()).addValue("venda",r.getValor_venda()==null?BigDecimal.ZERO:r.getValor_venda()).addValue("minimo",r.getEstoque_minimo()==null?BigDecimal.ZERO:r.getEstoque_minimo()),key,new String[]{"id"});return Objects.requireNonNull(key.getKey()).intValue();}
 public void entrada(int id,CompraRequest.Item r){jdbc.update("UPDATE produtos SET estoque_atual=estoque_atual+:qtd,valor_venda=COALESCE(:venda,valor_venda) WHERE id=:id",new MapSqlParameterSource("id",id).addValue("qtd",r.getQuantidade()).addValue("venda",r.getValor_venda()));}
 public void saidaCancelamento(int id,BigDecimal quantidade){jdbc.update("UPDATE produtos SET estoque_atual=estoque_atual-:quantidade WHERE id=:id",new MapSqlParameterSource("id",id).addValue("quantidade",quantidade));}
 public void cancelar(int id,String motivo,int usuario){jdbc.update("UPDATE compras SET status='CANCELADA',cancelado_em=NOW(),id_usuario_cancelamento=:usuario,motivo_cancelamento=:motivo WHERE id=:id",new MapSqlParameterSource("id",id).addValue("usuario",usuario).addValue("motivo",motivo));}
}
