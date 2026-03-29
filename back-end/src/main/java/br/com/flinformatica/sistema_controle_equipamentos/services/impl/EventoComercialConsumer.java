package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

import br.com.flinformatica.sistema_controle_equipamentos.models.dto.OutboxEventoDTO;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EventoComercialConsumer {

	private final MongoAuditoriaService mongoAuditoriaService;

	@RabbitListener(queues = "${app.comercial.queue}")
	public void consumir(OutboxEventoDTO evento) {
		mongoAuditoriaService.processar(evento);
	}
}
