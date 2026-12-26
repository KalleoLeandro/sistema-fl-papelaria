package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.flinformatica.sistema_controle_equipamentos.models.response.ClienteResponse;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.ClienteRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.EmpresaRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.ClienteService;
import org.springframework.http.HttpStatus;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ClienteServiceImpl implements ClienteService {

	private final ClienteRepository clienteRepository;
	private final EmpresaRepository empresaRepository;

	@Override
	@Transactional(readOnly = true)
	public ClienteResponse buscarPorDocumento(String documento) {
		return buscarPorDocumento(documento, null);
	}

	@Override
	@Transactional(readOnly = true)
	public ClienteResponse buscarPorDocumento(String documento, String tipoPessoa) {
		String documentoNormalizado = normalizarDocumento(documento);
		if (documentoNormalizado == null) {
			return null;
		}
		if ("j".equalsIgnoreCase(tipoPessoa)) {
			return clienteRepository.buscarEmpresaPorDocumentoNormalizado(documentoNormalizado);
		}
		return clienteRepository.buscarPorDocumentoNormalizado(documentoNormalizado);
	}

	@Override
	@Transactional(readOnly = true)
	public ClienteResponse buscarPorId(int id) {
		return clienteRepository.buscarPorId(id);
	}

	@Override
	@Transactional(readOnly = true)
	public List<ClienteResponse> buscarPorNomeOuDocumento(String termo) {
		return buscarPorNomeOuDocumento(termo, null);
	}

	@Override
	@Transactional(readOnly = true)
	public List<ClienteResponse> buscarPorNomeOuDocumento(String termo, String tipoPessoa) {
		String valor = blankToNull(termo);
		if (valor == null) {
			return Collections.emptyList();
		}

		String documentoNormalizado = normalizarDocumento(valor);
		if (documentoNormalizado != null) {
			ClienteResponse clientePorDocumento = "j".equalsIgnoreCase(tipoPessoa)
					? clienteRepository.buscarEmpresaPorDocumentoNormalizado(documentoNormalizado)
					: clienteRepository.buscarPorDocumentoNormalizado(documentoNormalizado);
			if (clientePorDocumento != null) {
				return List.of(clientePorDocumento);
			}
		}

		List<ClienteResponse> resultados = clienteRepository.buscarPorNome(valor);
		if ("j".equalsIgnoreCase(tipoPessoa)) {
			return resultados.stream().filter(cliente -> cliente.getId() < 0).toList();
		}
		if ("f".equalsIgnoreCase(tipoPessoa)) {
			return resultados.stream().filter(cliente -> cliente.getId() > 0).toList();
		}
		return resultados;
	}

	@Override
	@Transactional
	public void cadastrar(ClienteResponse cliente) {
		salvar(cliente, true);
	}

	@Override
	@Transactional
	public void salvarOuAtualizar(ClienteResponse cliente) {
		salvar(cliente, false);
	}

	private void salvar(ClienteResponse cliente, boolean impedirDocumentoDuplicado) {
		String nomeNormalizado = cliente == null ? null : blankToNull(cliente.getNome());
		String documentoOriginal = cliente == null ? null : blankToNull(cliente.getDocumento());
		String documentoNormalizado = normalizarDocumento(documentoOriginal);
		// Sem CPF, o UPSERT não encontra o cadastro padrão e inseriria uma cópia a cada operação.
        if (!impedirDocumentoDuplicado && documentoNormalizado == null && "CONSUMIDOR FINAL".equalsIgnoreCase(nomeNormalizado)) {
            return;
        }
        if (nomeNormalizado == null) {
			return;
		}
		if (impedirDocumentoDuplicado && clienteRepository.existeDocumentoCadastrado(documentoNormalizado)) {
			throw new DefaultErrorException("CPF ou CNPJ já cadastrado.", HttpStatus.CONFLICT);
		}
		ClienteResponse dados = ClienteResponse.builder()
				.nome(nomeNormalizado)
				.documento(documentoOriginal)
				.cep(cliente.getCep())
				.endereco(blankToNull(cliente.getEndereco()))
				.numero(cliente.getNumero())
				.complemento(blankToNull(cliente.getComplemento()))
				.bairro(blankToNull(cliente.getBairro()))
				.cidade(blankToNull(cliente.getCidade()))
				.uf(blankToNull(cliente.getUf()))
				.telefone(blankToNull(cliente.getTelefone()))
				.celular(blankToNull(cliente.getCelular()))
				.email(blankToNull(cliente.getEmail()))
				.contato(blankToNull(cliente.getContato()))
				.build();
		if (impedirDocumentoDuplicado) {
			clienteRepository.cadastrar(dados, documentoNormalizado);
		} else {
			clienteRepository.salvarOuAtualizar(dados, documentoNormalizado);
		}
	}

	@Override
	@Transactional
	public void atualizar(ClienteResponse cliente) {
		if (cliente == null || cliente.getId() <= 0 || blankToNull(cliente.getNome()) == null) {
			return;
		}
		cliente.setNome(cliente.getNome().trim());
		clienteRepository.atualizar(cliente, normalizarDocumento(cliente.getDocumento()));
	}

	private String blankToNull(String valor) {
		if (valor == null || valor.trim().isEmpty()) {
			return null;
		}
		return valor.trim();
	}

	private String normalizarDocumento(String documento) {
		String valor = blankToNull(documento);
		if (valor == null) {
			return null;
		}
		String apenasDigitos = valor.replaceAll("\\D", "");
		return apenasDigitos.isEmpty() ? null : apenasDigitos;
	}
}
