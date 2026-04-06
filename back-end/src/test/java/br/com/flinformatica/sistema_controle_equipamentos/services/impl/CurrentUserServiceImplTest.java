package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ExecutorResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.LoginRepository;

@ExtendWith(MockitoExtension.class)
class CurrentUserServiceImplTest {

	@Mock
	private LoginRepository loginRepository;

	private CurrentUserServiceImpl service;

	@BeforeEach
	void setUp() {
		service = new CurrentUserServiceImpl(loginRepository);
		SecurityContextHolder.clearContext();
	}

	@AfterEach
	void tearDown() {
		SecurityContextHolder.clearContext();
	}

	@Test
	void deveBuscarUsuarioAtualPeloLoginAutenticado() {
		SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("kalleo", "senha"));
		when(loginRepository.buscarPorLogin("kalleo")).thenReturn(ExecutorResponse.builder().id(15).nome("Kalleo").build());

		assertEquals(15, service.buscarUsuarioAtual().getId());
		assertEquals(15, service.buscarIdUsuarioAtual());
	}

	@Test
	void deveBloquearUsuarioAusenteOuAnonimo() {
		assertThrows(DefaultErrorException.class, () -> service.buscarUsuarioAtual());

		SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("anonymousUser", "senha"));
		assertThrows(DefaultErrorException.class, () -> service.buscarUsuarioAtual());

		SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(new Object(), "senha"));
		assertThrows(DefaultErrorException.class, () -> service.buscarUsuarioAtual());
	}
}
