package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;

import org.bson.types.Binary;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.mongo.ImagemDocumento;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ImagemResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.AtendimentoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.AvulsoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.ManutencaoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.ProdutoRepository;

@ExtendWith(MockitoExtension.class)
class ImagemServiceImplTest {

	@Mock
	private MongoTemplate mongoTemplate;
	@Mock
	private ProdutoRepository produtoRepository;
	@Mock
	private AtendimentoRepository atendimentoRepository;
	@Mock
	private ManutencaoRepository manutencaoRepository;
	@Mock
	private AvulsoRepository avulsoRepository;

	private ImagemServiceImpl service;

	@BeforeEach
	void setUp() {
		service = new ImagemServiceImpl(mongoTemplate, produtoRepository, atendimentoRepository, manutencaoRepository,
				avulsoRepository, org.mockito.Mockito.mock(br.com.flinformatica.sistema_controle_equipamentos.services.AtualizacoesService.class));
	}

	@Test
	void deveSalvarImagemDeProdutoRedimensionandoEForcandoPrincipal() throws Exception {
		MockMultipartFile arquivo = imagem("foto.jpg", "image/jpeg", 500, 400);
		when(mongoTemplate.save(any(ImagemDocumento.class))).thenAnswer(invocation -> {
			ImagemDocumento documento = invocation.getArgument(0);
			documento.setId("img-1");
			return documento;
		});

		ImagemResponse response = service.salvar(" produto ", 10, " produto_exibicao ", false, arquivo);

		assertEquals("img-1", response.getId());
		assertEquals("PRODUTO", response.getEntityType());
		assertEquals("PRODUTO_EXIBICAO", response.getCategoria());
		assertTrue(response.getPrincipal());
		assertTrue(response.getTamanhoBytes() < arquivo.getSize());
		verify(produtoRepository).buscarPorId(10);
		verify(mongoTemplate).remove(any(Query.class), eq(ImagemDocumento.class));
	}

	@Test
	void deveSalvarImagemDeAtendimentoSemRedimensionar() throws Exception {
		MockMultipartFile arquivo = imagem("foto.png", "image/png", 20, 20);
		when(mongoTemplate.save(any(ImagemDocumento.class))).thenAnswer(invocation -> {
			ImagemDocumento documento = invocation.getArgument(0);
			documento.setId("img-2");
			return documento;
		});

		ImagemResponse response = service.salvar("ATENDIMENTO", 11, "evidencia", true, arquivo);

		assertEquals("ATENDIMENTO", response.getEntityType());
		assertEquals("EVIDENCIA", response.getCategoria());
		assertTrue(response.getPrincipal());
		verify(atendimentoRepository).buscarPorId(11);
	}

	@Test
	void deveListarBuscarEExcluirImagens() {
		ImagemDocumento documento = documento(3, "a", true, LocalDateTime.of(2026, 4, 6, 10, 0));
		when(mongoTemplate.find(any(Query.class), eq(ImagemDocumento.class))).thenReturn(List.of(documento));
		when(mongoTemplate.findById("a", ImagemDocumento.class)).thenReturn(documento);

		List<ImagemResponse> lista = service.listar("AVULSO", 3, "vistoria");
		ImagemDocumento conteudo = service.buscarConteudo("a");
		service.excluir("a");

		assertEquals("a", lista.get(0).getId());
		assertEquals(documento, conteudo);
		verify(avulsoRepository).buscarPorId(3);
		verify(mongoTemplate).remove(documento);
	}

	@Test
	void deveMapearImagemDeExibicaoPorProdutoRemovendoIdsInvalidosEDuplicados() {
		ImagemDocumento maisAntiga = documento(5, "img-antiga", false, LocalDateTime.of(2026, 4, 6, 9, 0));
		ImagemDocumento maisNova = documento(5, "img-nova", true, LocalDateTime.of(2026, 4, 6, 10, 0));
		when(mongoTemplate.find(any(Query.class), eq(ImagemDocumento.class))).thenReturn(List.of(maisNova, maisAntiga));

		Map<Integer, String> imagens = service.buscarIdsImagemExibicaoProduto(Arrays.asList(5, 5, null, -1));

		assertEquals("img-antiga", imagens.get(5));
		assertTrue(service.buscarIdsImagemExibicaoProduto(List.of()).isEmpty());
	}

	@Test
	void deveValidarParametrosEArquivo() {
		assertThrows(DefaultErrorException.class, () -> service.salvar(" ", 1, "CAT", true, imagemVazia()));
		assertThrows(DefaultErrorException.class, () -> service.salvar("PRODUTO", 0, "CAT", true, imagemVazia()));
		assertThrows(DefaultErrorException.class, () -> service.salvar("DESCONHECIDO", 1, "CAT", true, imagemVazia()));
		assertThrows(DefaultErrorException.class, () -> service.salvar("PRODUTO", 1, "CAT", true, null));
		assertThrows(DefaultErrorException.class, () -> service.salvar("PRODUTO", 1, "CAT", true,
				new MockMultipartFile("arquivo", "texto.txt", "text/plain", "abc".getBytes())));
		assertThrows(DefaultErrorException.class, () -> service.buscarConteudo("nao-existe"));
	}

	@Test
	void deveValidarImagemNaoProcessavel() {
		MultipartFile arquivo = new MockMultipartFile("arquivo", "quebrada.png", "image/png", "abc".getBytes());

		assertThrows(DefaultErrorException.class, () -> service.salvar("PRODUTO", 1, "PRODUTO_EXIBICAO", true, arquivo));
	}

	@Test
	void deveAceitarVinculosDeManutencaoEImagemPequenaDeProduto() throws Exception {
		MockMultipartFile arquivo = imagem("foto.png", "image/png", 20, 20);
		when(mongoTemplate.save(any(ImagemDocumento.class))).thenAnswer(invocation -> {
			ImagemDocumento documento = invocation.getArgument(0);
			documento.setId("img-3");
			return documento;
		});

		ImagemResponse manutencao = service.salvar("MANUTENCAO", 9, "laudo", false, arquivo);
		ImagemResponse produtoControle = service.salvar("PRODUTO", 12, "PRODUTO_CONTROLE", false, arquivo);

		assertEquals("MANUTENCAO", manutencao.getEntityType());
		assertFalse(produtoControle.getPrincipal());
		verify(manutencaoRepository).buscarPorId(9);
		verify(produtoRepository).buscarPorId(12);
	}

	private MockMultipartFile imagem(String nome, String contentType, int largura, int altura) throws Exception {
		BufferedImage image = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB);
		image.getGraphics().setColor(Color.BLUE);
		try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
			ImageIO.write(image, contentType.endsWith("png") ? "png" : "jpg", output);
			return new MockMultipartFile("arquivo", nome, contentType, output.toByteArray());
		}
	}

	private MockMultipartFile imagemVazia() {
		return new MockMultipartFile("arquivo", "foto.png", "image/png", new byte[0]);
	}

	private ImagemDocumento documento(int entityId, String id, boolean principal, LocalDateTime criadoEm) {
		return ImagemDocumento.builder()
				.id(id)
				.entityType("PRODUTO")
				.entityId(entityId)
				.categoria("PRODUTO_EXIBICAO")
				.nomeArquivo("foto.png")
				.contentType("image/png")
				.tamanhoBytes(10L)
				.principal(principal)
				.criadoEm(criadoEm)
				.conteudo(new Binary(new byte[] { 1 }))
				.build();
	}
}
