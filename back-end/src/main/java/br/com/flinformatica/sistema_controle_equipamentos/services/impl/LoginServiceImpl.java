package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.LoginDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarLoginRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastroLoginRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.LoginRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ExecutorResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.LoginAtualizacaoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.LoginResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.LoginRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.LoginService;
import br.com.flinformatica.sistema_controle_equipamentos.utils.GeralUtils;
import br.com.flinformatica.sistema_controle_equipamentos.utils.JwtUtils;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class LoginServiceImpl implements LoginService {

	private final LoginRepository repository;
	private final GeralUtils geralUtils;
	private final JwtUtils jwtUtils;

	@Override
	@Transactional
	public LoginResponse validarLogin(LoginRequest request) {
		LoginDTO dto = repository.buscarPorLoginESenha(request.getLogin(), request.getSenha());
		LoginResponse response = new LoginResponse();
		if (dto != null) {
			response.setStatus(HttpStatus.OK);
			response.setUserName(dto.getNome());
			response.setPerfil(dto.getPerfil());
			response.setToken(jwtUtils.generateAccessToken(response.getUserName(), request.getLogin(), dto.getPerfil()));
			try {
				response.setExpiration(geralUtils.converterData(jwtUtils.getExpirationDateFromToken(response.getToken())));
			} catch (Exception e) {
				throw new DefaultErrorException("Erro ao gerar o token", HttpStatus.INTERNAL_SERVER_ERROR);
			}
			return response;
		}

		throw new DefaultErrorException("Login e/ou senha invalidos", HttpStatus.UNAUTHORIZED);
	}

	@Override
	@Transactional
	public LoginResponse atualizarToken(String refreshToken) {
		try {
			if (refreshToken == null || refreshToken.isBlank() || !jwtUtils.validateRefreshToken(refreshToken)) {
				throw new DefaultErrorException("Refresh token invalido ou expirado.", HttpStatus.UNAUTHORIZED);
			}

			String login = jwtUtils.getLoginFromToken(refreshToken);
			String userName = jwtUtils.getUsernameFromToken(refreshToken);
			String perfil = jwtUtils.getRolesFromToken(refreshToken);

			LoginResponse response = new LoginResponse();
			response.setStatus(HttpStatus.OK);
			response.setUserName(userName);
			response.setPerfil(perfil);
			response.setToken(jwtUtils.generateAccessToken(userName, login, perfil));
			response.setExpiration(geralUtils.converterData(jwtUtils.getExpirationDateFromToken(response.getToken())));
			return response;
		} catch (DefaultErrorException e) {
			throw e;
		} catch (Exception e) {
			throw new DefaultErrorException("Erro ao atualizar o token.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@Override
	@Transactional
	public boolean validarToken(String token) {
		try {
			if (token == null || token.isBlank()) {
				Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
				return authentication != null && authentication.isAuthenticated();
			}
			return jwtUtils.validateAccessToken(token);
		} catch (Exception e) {
			throw new DefaultErrorException("Erro na execucao da validacao do token", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@Override
	@Transactional
	public void cadastrar(CadastroLoginRequest request) {
		repository.cadastrarLogin(request);
	}

	@Override
	@Transactional
	public Map<String, Object> listarPorPagina(int limit, int page) {
		return repository.listarPorPagina(limit, page);
	}

	@Override
	@Transactional
	public void excluir(int id) {
		repository.excluir(id);
	}

	@Override
	@Transactional
	public LoginAtualizacaoResponse buscarPorId(int id) {
		return repository.buscarPorId(id);
	}

	@Override
	public List<ExecutorResponse> buscarPorNome(String nome) {
		return repository.buscarPorNome(nome);
	}

	@Override
	@Transactional
	public void atualizar(AtualizarLoginRequest request) {
		repository.atualizar(request);
	}

	@Override
	public Map<String, String> retornarPerfil() {
		try {
			Map<String, String> map = new HashMap<>();
			Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
			String role = authentication.getAuthorities().stream()
					.findFirst()
					.map(authority -> authority.getAuthority().replace("ROLE_", ""))
					.orElse("");
			map.put("role", role);
			return map;
		} catch (Exception e) {
			throw new DefaultErrorException("Erro ao retornar os papeis", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@Override
	public ExecutorResponse buscarPorToken() {
		try {
			String login = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
			return repository.buscarPorLogin(login);
		} catch (Exception e) {
			throw new DefaultErrorException("Erro ao retornar o executor logado", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@Override
	public List<ExecutorResponse> listarTodos() {
		return repository.listarTodos();
	}
}
