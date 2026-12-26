package br.com.flinformatica.sistema_controle_equipamentos.controllers;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.OpcaoProduto;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.FichaProdutoRequest;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarProdutoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarProdutoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ProdutoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.services.ProdutoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/produtos")
@RequiredArgsConstructor
@Tag(name = "Produtos", description = "Endpoints de cadastro e consulta de produtos")
public class ProdutoController {

	private final ProdutoService produtoService;

	@PostMapping("/cadastrar")
	@Operation(summary = "Cadastra um produto")
	public ResponseEntity<Integer> cadastrar(@jakarta.validation.Valid @RequestBody CadastrarProdutoRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(produtoService.cadastrar(request));
	}

	@GetMapping("/listar")
	@Operation(summary = "Lista produtos paginados")
	public ResponseEntity<Map<String, Object>> listar(@RequestParam int limit, @RequestParam int page,
			@RequestParam(defaultValue = "") String pesquisa) {
		return ResponseEntity.status(HttpStatus.OK).body(produtoService.listarPorPagina(limit, page, pesquisa.trim()));
	}

	@GetMapping("/listar-ativos")
	@Operation(summary = "Lista produtos ativos")
	public ResponseEntity<List<ProdutoResponse>> listarAtivos() {
		return ResponseEntity.status(HttpStatus.OK).body(produtoService.listarAtivos());
	}

	@GetMapping("/listar-em-falta")
	@Operation(summary = "Lista produtos em falta")
	public ResponseEntity<List<ProdutoResponse>> listarEmFalta() {
		return ResponseEntity.status(HttpStatus.OK).body(produtoService.listarEmFalta());
	}

	@GetMapping({"/buscar-por-codigo/{id}", "/buscar-por-id/{id}"})
	@Operation(summary = "Busca um produto por id")
	public ResponseEntity<ProdutoResponse> buscarPorId(@PathVariable int id) {
		return ResponseEntity.status(HttpStatus.OK).body(produtoService.buscarPorId(id));
	}

	@PutMapping("/atualizar")
	@Operation(summary = "Atualiza um produto")
	public ResponseEntity<Void> atualizar(@jakarta.validation.Valid @RequestBody AtualizarProdutoRequest request) {
		produtoService.atualizar(request);
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
	}

	@DeleteMapping("/excluir/{id}")
	@Operation(summary = "Exclui um produto")
	public ResponseEntity<Void> excluir(@PathVariable int id) {
		produtoService.excluir(id);
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
	}

    @GetMapping("/categorias")
    public List<String> categorias() {
        return produtoService.listarOpcoes(OpcaoProduto.CATEGORIA);
    }

    @GetMapping("/marcas")
    public List<String> marcas() {
        return produtoService.listarOpcoes(OpcaoProduto.MARCA);
    }

    @GetMapping("/fornecedores")
    public List<String> fornecedores() {
        return produtoService.listarFornecedores();
    }

    public record NomeOpcao(String nome) {}

    @PostMapping("/categorias")
    public NomeOpcao criarCategoria(@RequestBody NomeOpcao opcao) {
        return new NomeOpcao(produtoService.criarOpcao(OpcaoProduto.CATEGORIA, opcao.nome()));
    }

    @PostMapping("/marcas")
    public NomeOpcao criarMarca(@RequestBody NomeOpcao opcao) {
        return new NomeOpcao(produtoService.criarOpcao(OpcaoProduto.MARCA, opcao.nome()));
    }

    @PutMapping("/{id}/ficha")
    public ResponseEntity<Void> salvarFicha(@PathVariable int id,
            @jakarta.validation.Valid @RequestBody FichaProdutoRequest ficha) {
        produtoService.salvarFicha(id, ficha);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/codigos")
    public ResponseEntity<Void> salvarCodigos(@PathVariable int id, @RequestBody List<String> codigos,
            @RequestParam(required = false) String ncm) {
        produtoService.salvarCodigos(id, codigos, ncm);
        return ResponseEntity.noContent().build();
    }
}
