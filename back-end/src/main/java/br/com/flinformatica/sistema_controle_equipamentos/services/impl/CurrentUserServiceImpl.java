package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ExecutorResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.LoginRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.CurrentUserService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CurrentUserServiceImpl implements CurrentUserService {

	private final LoginRepository loginRepository;

	@Override
	public ExecutorResponse buscarUsuarioAtual() {
		String login = buscarLoginAtual();
		return loginRepository.buscarPorLogin(login);
	}

	@Override
	public Integer buscarIdUsuarioAtual() {
		return buscarUsuarioAtual().getId();
	}

	private String buscarLoginAtual() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || authentication.getPrincipal() == null) {
			throw new DefaultErrorException("Usuario autenticado nao encontrado.", HttpStatus.UNAUTHORIZED);
		}

		Object principal = authentication.getPrincipal();
		if (principal instanceof String login && !login.isBlank() && !"anonymousUser".equalsIgnoreCase(login)) {
			return login;
		}

		throw new DefaultErrorException("Usuario autenticado nao encontrado.", HttpStatus.UNAUTHORIZED);
	}
}
