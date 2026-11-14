package br.com.flinformatica.sistema_controle_equipamentos.utils;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
class ExecutoresUtilsTest {
 private static final String LEGADO="[{\"id\":1,\"nome\":\"Ana\"},{\"id\":2,\"nome\":\"Bia\"}]";
 @Test void primeiroLegadoViraPrincipalSemPerderSecundarios(){var lista=ExecutoresUtils.ler(LEGADO);assertTrue(lista.get(0).path("principal").asBoolean());assertFalse(lista.get(1).path("principal").asBoolean());assertEquals(2,lista.size());}
 @Test void naoSobrescrevePrincipalAoMoverNovamente(){assertEquals(ExecutoresUtils.cadastrar(LEGADO),ExecutoresUtils.atribuirPrincipal(LEGADO,9,"Outro"));}
 @Test void atribuiSemApagarSecundariosEPromoveSemDuplicar(){var lista=ExecutoresUtils.ler(ExecutoresUtils.atribuirPrincipal("[{\"id\":2,\"nome\":\"Bia\",\"principal\":false}]",2,"Bia"));assertEquals(1,lista.size());assertTrue(lista.get(0).path("principal").asBoolean());}
 @Test void atribuiFuncionarioEPreservaOutrosSecundarios(){var lista=ExecutoresUtils.ler(ExecutoresUtils.atribuirPrincipal("[{\"id\":2,\"nome\":\"Bia\",\"principal\":false}]",9,"Outro"));assertEquals(2,lista.size());assertEquals(9,lista.get(0).path("id").asInt());assertFalse(lista.get(1).path("principal").asBoolean());}
 @Test void permiteAlterarSomenteSecundarios(){var resultado=ExecutoresUtils.ler(ExecutoresUtils.atualizar(LEGADO,"[{\"id\":1,\"nome\":\"Ana\",\"principal\":true},{\"id\":3,\"nome\":\"Caio\",\"principal\":false}]"));assertEquals(3,resultado.get(1).path("id").asInt());}
 @Test void rejeitaTrocaRemocaoOuInclusaoDePrincipalPelaEdicao(){assertThrows(DefaultErrorException.class,()->ExecutoresUtils.atualizar(LEGADO,"[]"));assertThrows(DefaultErrorException.class,()->ExecutoresUtils.atualizar(LEGADO,"[{\"id\":2,\"nome\":\"Bia\"}]"));assertThrows(DefaultErrorException.class,()->ExecutoresUtils.atualizar("[]",LEGADO));}
 @Test void rejeitaDuplicadosMultiplosPrincipaisEJsonInvalido(){for(String json:new String[]{"nao-json","{}","[{\"id\":1,\"nome\":\"Ana\",\"principal\":true},{\"id\":2,\"nome\":\"Bia\",\"principal\":true}]","[{\"id\":1,\"nome\":\"Ana\"},{\"id\":1,\"nome\":\"Ana\"}]"})assertThrows(DefaultErrorException.class,()->ExecutoresUtils.cadastrar(json));}
}
