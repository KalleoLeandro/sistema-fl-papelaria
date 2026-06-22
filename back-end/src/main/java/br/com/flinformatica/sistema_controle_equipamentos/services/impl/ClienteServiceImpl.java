package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.flinformatica.sistema_controle_equipamentos.models.response.ClienteResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.ClienteRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.EmpresaRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.ClienteService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ClienteServiceImpl implements ClienteService {

	private final ClienteRepository clienteRepository;
	private final EmpresaRepository empresaRepository;

	@Override
	@Transactional(readOnly = true)
	public ClienteResponse buscarPorDocumento(String documento) {
		String documentoNormalizado = normalizarDocumento(documento);
		if (documentoNormalizado == null) {
			return null;
		}
		ClienteResponse cliente = clienteRepository.buscarPorDocumentoNormalizado(documentoNormalizado);
		if (cliente != null) {
			return cliente;
		}
		return empresaRepository.buscarClienteParceiroPorDocumentoNormalizado(documentoNormalizado);
	}

	@Override
	@Transactional(readOnly = true)
	public List<ClienteResponse> buscarPorNomeOuDocumento(String termo) {
		String valor = blankToNull(termo);
		if (valor == null) {
			return Collections.emptyList();
		}

		String documentoNormalizado = normalizarDocumento(valor);
		if (documentoNormalizado != null) {
			ClienteResponse clientePorDocumento = clienteRepository.buscarPorDocumentoNormalizado(documentoNormalizado);
			ClienteResponse empresaPorDocumento = empresaRepository.buscarClienteParceiroPorDocumentoNormalizado(documentoNormalizado);
			List<ClienteResponse> encontradosPorDocumento = Stream.of(clientePorDocumento, empresaPorDocumento)
					.filter(cliente -> cliente != null)
					.toList();
			if (!encontradosPorDocumento.isEmpty()) {
				return encontradosPorDocumento;
			}
		}

		return Stream.concat(
				clienteRepository.buscarPorNome(valor).stream(),
				empresaRepository.buscarClientesParceirosPorNome(valor).stream())
				.toList();
	}

	@Override
	@Transactional
	public void salvarOuAtualizar(ClienteResponse cliente) {
		String nomeNormalizado = cliente == null ? null : blankToNull(cliente.getNome());
		String documentoOriginal = cliente == null ? null : blankToNull(cliente.getDocumento());
		String documentoNormalizado = normalizarDocumento(documentoOriginal);
		if (nomeNormalizado == null) {
			return;
		}
		clienteRepository.salvarOuAtualizar(ClienteResponse.builder()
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
				.build(), documentoNormalizado);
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
