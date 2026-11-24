package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import java.util.Map;
import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.springframework.http.HttpStatus;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.services.GoogleCalendarSync;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAgendamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAgendamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.AgendamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.AgendamentoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.AgendamentoService;
import br.com.flinformatica.sistema_controle_equipamentos.services.CurrentUserService;
import br.com.flinformatica.sistema_controle_equipamentos.services.NotificacaoService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AgendamentoServiceImpl implements AgendamentoService {

	private final AgendamentoRepository repository;
	private final GoogleCalendarSync googleCalendar;
	private final CurrentUserService currentUserService;
	private final NotificacaoService notificacaoService;

	@Override
	@Transactional
	public void cadastrar(CadastrarAgendamentoRequest request) {
		Evento evento = validar(request.getTitulo(), request.getTipo_tarefa(), request.getData_agendamento(),
                request.getData_fim(), request.getFuso_horario(), request.getDia_inteiro(), request.getLocal_evento());
        request.setData_fim(evento.fim());
        request.setFuso_horario(evento.fuso());
        request.setDia_inteiro(evento.diaInteiro());
        validarCor(request.getCor_google());
        int id = repository.cadastrar(request, currentUserService.buscarIdUsuarioAtual());
        googleCalendar.pendente(repository.buscarPorId(id).getGoogle_event_id(), false);
	}

	@Override
	public Map<String, Object> listarPorPagina(int limit, int page) {
		googleCalendar.consultar();
		return repository.listarPorPagina(limit, page);
	}

	@Override
	public AgendamentoResponse buscarPorId(int id) {
		googleCalendar.consultar();
		return repository.buscarPorId(id);
	}

	@Override
	@Transactional
	public void atualizar(AtualizarAgendamentoRequest request) {
		AgendamentoResponse atual = repository.bloquear(request.getId());
        Evento evento = validar(request.getTitulo(), request.getTipo_tarefa(), request.getData_agendamento(),
                request.getData_fim(), request.getFuso_horario() == null ? atual.getFuso_horario() : request.getFuso_horario(),
                request.getDia_inteiro() == null ? atual.getDia_inteiro() : request.getDia_inteiro(), request.getLocal_evento());
        request.setData_fim(evento.fim());
        request.setFuso_horario(evento.fuso());
        request.setDia_inteiro(evento.diaInteiro());
        if (request.getCor_google() == null) {
            request.setCor_google(atual.getCor_google());
        }
        validarCor(request.getCor_google());
		repository.atualizar(request);
        googleCalendar.pendente(atual.getGoogle_event_id(), false);
		notificacaoService.notificarAlteracao("AGENDAMENTO", request.getId(), "atualizou");
	}

	@Override
	@Transactional
	public void excluir(int id) {
		AgendamentoResponse atual = repository.bloquear(id);
		repository.excluir(id);
        googleCalendar.pendente(atual.getGoogle_event_id(), true);
	}

    private void validarCor(String cor) {
        if (cor != null && !cor.isEmpty() && !cor.matches("[1-9]|1[01]")) {
            throw new DefaultErrorException("Cor de agendamento invalida.", HttpStatus.BAD_REQUEST);
        }
    }

    private Evento validar(String titulo, String tipo, LocalDateTime inicio, LocalDateTime fim,
            String fuso, Boolean diaInteiro, String local) {
        if (titulo == null || titulo.isBlank() || titulo.length() > 150 || tipo == null || tipo.isBlank()
                || tipo.length() > 100 || inicio == null || local != null && local.length() > 255) {
            throw new DefaultErrorException("Informe titulo, tipo e inicio validos.", HttpStatus.BAD_REQUEST);
        }
        boolean dia = Boolean.TRUE.equals(diaInteiro);
        LocalDateTime termino = fim == null ? (dia ? inicio.plusDays(1) : inicio.plusHours(1)) : fim;
        String zona = fuso == null || fuso.isBlank() ? GoogleCalendarSync.FUSO_PADRAO : fuso;
        try {
            ZoneId zoneId = ZoneId.of(zona);
            if (!ZoneId.getAvailableZoneIds().contains(zona) || zona.length() > 80 || !termino.isAfter(inicio)
                    || (dia && (!inicio.toLocalTime().equals(java.time.LocalTime.MIDNIGHT)
                            || !termino.toLocalTime().equals(java.time.LocalTime.MIDNIGHT)))
                    || (!dia && (zoneId.getRules().getValidOffsets(inicio).isEmpty()
                            || zoneId.getRules().getValidOffsets(termino).isEmpty()))) {
                throw new DateTimeException("Invalid calendar interval");
            }
        } catch (DateTimeException e) {
            throw new DefaultErrorException("Informe um intervalo e fuso horario validos.", HttpStatus.BAD_REQUEST);
        }
        return new Evento(termino, zona, dia);
    }

    private record Evento(LocalDateTime fim, String fuso, boolean diaInteiro) {}
}

