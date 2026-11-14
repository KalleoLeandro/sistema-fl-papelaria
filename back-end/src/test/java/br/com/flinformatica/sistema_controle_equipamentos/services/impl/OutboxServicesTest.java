package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import br.com.flinformatica.sistema_controle_equipamentos.models.dto.OutboxEventoDTO;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.FluxoComercialRepository;

@ExtendWith(MockitoExtension.class)
class OutboxServicesTest {

	@Mock
	private FluxoComercialRepository repository;
	@Mock
	private RabbitTemplate rabbitTemplate;
	@Mock
	private MongoAuditoriaService mongoAuditoriaService;

	private OutboxPublisherService publisherService;

	@BeforeEach
	void setUp() throws Exception {
		publisherService = new OutboxPublisherService(repository, rabbitTemplate);
		setField("exchange", "ex");
		setField("routingKey", "rk");
		setField("batchSize", 10);
	}

	@Test
	void devePublicarPendenciasEMarcarProcessadoOuFalha() {
		OutboxEventoDTO ok = OutboxEventoDTO.builder().id(1).build();
		OutboxEventoDTO erro = OutboxEventoDTO.builder().id(2).build();
		when(repository.listarEventosPendentes(10)).thenReturn(List.of(ok, erro));
		doAnswer(invocation -> {
			if (erro.equals(invocation.getArgument(2))) {
				throw new RuntimeException("rabbit fora");
			}
			return null;
		}).when(rabbitTemplate).convertAndSend(eq("ex"), eq("rk"), any(Object.class));

		publisherService.publicarPendencias();

		verify(rabbitTemplate).convertAndSend("ex", "rk", ok);
		verify(repository).marcarEventoProcessado(1);
		verify(repository).registrarFalhaEvento(2, "rabbit fora");
	}

	@Test
	void deveConsumirEventoComercial() {
		EventoComercialConsumer consumer = new EventoComercialConsumer(mongoAuditoriaService);
		OutboxEventoDTO evento = OutboxEventoDTO.builder().id(3).build();

		consumer.consumir(evento);

		verify(mongoAuditoriaService).processar(evento);
	}

	private void setField(String name, Object value) throws Exception {
		Field field = OutboxPublisherService.class.getDeclaredField(name);
		field.setAccessible(true);
		field.set(publisherService, value);
	}
}
