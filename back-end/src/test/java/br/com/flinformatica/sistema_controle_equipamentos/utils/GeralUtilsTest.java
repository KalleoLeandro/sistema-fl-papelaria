package br.com.flinformatica.sistema_controle_equipamentos.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.Date;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GeralUtilsTest {

	private GeralUtils geralUtils;

	@BeforeEach
	void setUp() {
		geralUtils = new GeralUtils();
	}

	@Test
	void deveValidarCpf() {
		assertFalse(geralUtils.isCpfInvalido("52998224725"));
		assertTrue(geralUtils.isCpfInvalido("12345678900"));
	}

	@Test
	void deveConverterDatas() {
		Date data = Date.from(Instant.parse("2026-03-21T12:00:00Z"));

		assertEquals("21/03/2026", geralUtils.converterData(data));
		assertEquals("21-03-2026", geralUtils.converterDataPorTexto("2026-03-21"));
	}

	@Test
	void deveRetornarVazioQuandoConversaoDeDataFalhar() {
		assertEquals("", geralUtils.converterData(null));
		assertEquals("", geralUtils.converterDataPorTexto(null));
	}

	@Test
	void deveConverterObjetoParaJson() {
		String json = geralUtils.convertToJson(new JsonPayload("valor"));

		assertNotNull(json);
		assertTrue(json.contains("\"campo\":\"valor\""));
	}

	@Test
	void deveLancarExcecaoQuandoFalharAoConverterJson() {
		RuntimeException exception = assertThrows(RuntimeException.class,
				() -> geralUtils.convertToJson(new SelfReference()));

		assertEquals("Erro ao converter objeto para JSON", exception.getMessage());
	}

	private record JsonPayload(String campo) {
	}

	private static final class SelfReference {
		private final SelfReference self = this;

		public SelfReference getSelf() {
			return self;
		}
	}
}
