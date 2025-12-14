package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.CadastroHistoricoAlteracaoDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.LoginDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarLoginRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastroLoginRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.LoginRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ExecutorResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.LoginAtualizacaoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.LoginResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.HistoricoAlteracoesRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.LoginRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.LoginService;
import br.com.flinformatica.sistema_controle_equipamentos.utils.GeralUtils;
import br.com.flinformatica.sistema_controle_equipamentos.utils.JwtUtils;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class LoginServiceImpl implements LoginService {

	private final LoginRepository repository;
	private final HistoricoAlteracoesRepository historicoRepository;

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
			response.setToken(jwtUtils.generateToken(response.getUserName(), request.getLogin(), dto.getPerfil()));
			try {
				response.setExpiration(
						geralUtils.converterData(jwtUtils.getExpirationDateFromToken(response.getToken())));
			} catch (Exception e) {
				throw new DefaultErrorException("Erro ao gerar o token", HttpStatus.INTERNAL_SERVER_ERROR);
			}
			return response;
		} else {
			response.setStatus(HttpStatus.UNAUTHORIZED);
			return response;
		}
	}

	@Override
	@Transactional
	public boolean validarToken(String token) {
		try {
			if (token.equalsIgnoreCase(""))
				return false;
			return jwtUtils.validateToken(token) ? true : false;
		} catch (Exception e) {
			throw new DefaultErrorException("Erro na execução da validação do token", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@Override
	@Transactional
	public void cadastrar(CadastroLoginRequest request, String token) {
		CadastroHistoricoAlteracaoDTO cadastro;
		try {
			int id = repository.cadastrarLogin(request);
			cadastro = geralUtils.retornaObjeto(token, "login", "cadastro");
			cadastro.setId_tabela(id);
		} catch (Exception e) {
			throw new DefaultErrorException(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
		}
		historicoRepository.cadastrar(cadastro);
	}

	@Override
	@Transactional
	public Map<String, Object> listarPorPagina(int limit, int page) {
		return repository.listarPorPagina(limit, page);
	}

	@Override
	@Transactional
	public void excluir(int id, String token) {
		CadastroHistoricoAlteracaoDTO cadastro;
		try {
			repository.excluir(id);
			cadastro = geralUtils.retornaObjeto(token, "login", "exclusão");
			cadastro.setId_tabela(id);
		} catch (Exception e) {
			throw new DefaultErrorException(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
		}
		historicoRepository.cadastrar(cadastro);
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
	public void atualizar(AtualizarLoginRequest request, String token) {
		CadastroHistoricoAlteracaoDTO cadastro = new CadastroHistoricoAlteracaoDTO();
		try {
			repository.atualizar(request);
			cadastro = geralUtils.retornaObjeto(token, "login", "atualização");
			cadastro.setId_tabela(request.getId());
		} catch (Exception e) {
			throw new DefaultErrorException(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
		}
		historicoRepository.cadastrar(cadastro);

	}

	@Override
	public Map<String, String> retornarPerfil(String token) {
		try {
			Map<String, String> map = new HashMap<String, String>();
			map.put("role", jwtUtils.getRolesFromToken(token));
			return map;
		} catch (Exception e) {
			throw new DefaultErrorException("Erro ao retornar os papéis", HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@Override
	public ExecutorResponse buscarPorToken(String token) {
		try {
			String login = jwtUtils.getLoginFromToken(token);
			return repository.buscarPorLogin(login);
		} catch (Exception e) {
			throw new DefaultErrorException("Erro ao retornar os papéis", HttpStatus.INTERNAL_SERVER_ERROR);
		}		
	}

	@Override
	public List<ExecutorResponse> listarTodos() {		
		return repository.listarTodos();
	}

}
