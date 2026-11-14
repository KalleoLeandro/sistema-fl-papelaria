package br.com.flinformatica.sistema_controle_equipamentos.exceptions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.schemas.DefaultErrorResponse;

class GlobalExceptionHandlerTest {

	@Test
	void deveTransformarDefaultErrorExceptionEmResponseEntity() {
		GlobalExceptionHandler handler = new GlobalExceptionHandler();

		var response = handler.handleDefaultError(new DefaultErrorException("nao encontrado", HttpStatus.NOT_FOUND));
		DefaultErrorResponse body = response.getBody();

		assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
		assertNotNull(body);
		assertEquals("nao encontrado", body.getMessage());
		assertEquals(404, body.getStatus());
		assertNotNull(body.getTimestamp());
	}

	@Test
	void deveConsolidarErrosDeValidacao() {
		GlobalExceptionHandler handler = new GlobalExceptionHandler();
		MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
		BindingResult bindingResult = mock(BindingResult.class);

		when(ex.getBindingResult()).thenReturn(bindingResult);
		when(bindingResult.getFieldErrors()).thenReturn(List.of(
				new FieldError("request", "nome", "obrigatorio"),
				new FieldError("request", "email", "invalido")));

		var response = handler.handleValidationExceptions(ex);

		assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
		assertEquals(400, response.getBody().getStatus());
		assertEquals("Bad Request", response.getBody().getError());
		assertTrue(response.getBody().getMessage().contains("nome: obrigatorio"));
		assertTrue(response.getBody().getMessage().contains("email: invalido"));
		assertNotNull(response.getBody().getTimestamp());
	}
}
