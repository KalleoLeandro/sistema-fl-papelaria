package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.data.mongodb.core.MongoTemplate;

import com.mongodb.client.MongoClients;

import br.com.flinformatica.sistema_controle_equipamentos.models.response.ExecutorResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.LoginRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.RegistroAutoriaRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.CurrentUserService;

@EnabledIfEnvironmentVariable(named = "NOTIFICACAO_TEST_MONGO_URI", matches = ".+")
class NotificacaoMongoIntegrationTest {

    @Test
    void geraListaEConfirmaLeituraNoMongoReal() {
        // Banco exclusivo do teste: nenhum registro da aplicação é alterado.
        String database = "notificacao_test_" + UUID.randomUUID().toString().replace("-", "");
        try (var client = MongoClients.create(System.getenv("NOTIFICACAO_TEST_MONGO_URI"))) {
            var mongo = new MongoTemplate(client, database);
            try {
                var currentUser = mock(CurrentUserService.class);
                var autoria = mock(RegistroAutoriaRepository.class);
                var login = mock(LoginRepository.class);
                var service = new NotificacaoServiceImpl(mongo, currentUser, autoria, login);
                when(currentUser.buscarUsuarioAtual()).thenReturn(ExecutorResponse.builder().id(1).nome("Ana").build());
                when(autoria.buscarIdUsuarioCriacao("VENDA", 44)).thenReturn(2);
                when(login.buscarExecutorPorId(2)).thenReturn(ExecutorResponse.builder().id(2).nome("Bruno").build());

                service.notificarAlteracao("VENDA", 44, "atualizou");
                when(currentUser.buscarIdUsuarioAtual()).thenReturn(2);
                var notificacoes = service.listarMinhas(20);
                assertEquals(1, notificacoes.size());
                assertEquals("Ana atualizou venda #44.", notificacoes.get(0).getMensagem());
                assertNotNull(notificacoes.get(0).getCriado_em());
                assertEquals(1, service.contarNaoLidas());

                when(currentUser.buscarIdUsuarioAtual()).thenReturn(1);
                assertTrue(service.listarMinhas(20).isEmpty());
                when(currentUser.buscarIdUsuarioAtual()).thenReturn(2);
                var antigo = new org.bson.Document("tipoRegistroAlterado", "VENDA")
                        .append("referenciaId", 44L).append("lido", false)
                        .append("dataHora", new java.util.Date(1000));
                var recente = new org.bson.Document("tipoRegistroAlterado", "VENDA")
                        .append("referenciaId", 44L).append("lido", false)
                        .append("dataHora", new java.util.Date(2000));
                mongo.getCollection("historico_eventos").insertMany(java.util.List.of(antigo, recente));
                service.marcarComoLida(notificacoes.get(0).getId());
                assertEquals(0, service.contarNaoLidas());
                assertTrue(service.listarMinhas(20).get(0).isLida());
                assertNotNull(service.listarMinhas(20).get(0).getLida_em());
                assertFalse(mongo.getCollection("historico_eventos")
                        .find(new org.bson.Document("_id", antigo.getObjectId("_id"))).first().getBoolean("lido"));
                assertTrue(mongo.getCollection("historico_eventos")
                        .find(new org.bson.Document("_id", recente.getObjectId("_id"))).first().getBoolean("lido"));
                service.notificarAlteracao("VENDA", 44, "atualizou");
                service.marcarTodasComoLidas();
                assertEquals(0, service.contarNaoLidas());
                assertTrue(service.listarMinhas(20).stream().allMatch(item -> item.isLida()));
            } finally {
                client.getDatabase(database).drop();
            }
        }
    }
}
