package br.com.flinformatica.sistema_controle_equipamentos.models;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.ApiError;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.ErrorDetails;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.schemas.DefaultErrorResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.AgendaEventoDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.ContratoCalendarioDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.LoginDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.LoginListaDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.LucroDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.TipoAtendimentoDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAtendimentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarEmpresaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarEquipamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarLoginRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarManutencaoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarStatusRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAtendimentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarEmpresaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarEquipamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarManutencaoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastroLoginRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.LoginRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.StatusRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.AtendimentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.AvulsoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.EmpresaResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.EquipamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ExecutorResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.LoginAtualizacaoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.LoginResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ManutencaoResponse;

class ModelPojoCoverageTest {

	@Test
	void deveCobrirPojoDosModelosEExcecoes() throws Exception {
		List<Class<?>> classes = List.of(
				AgendaEventoDTO.class,
				ContratoCalendarioDTO.class,
				LoginDTO.class,
				LoginListaDTO.class,
				LucroDTO.class,
				TipoAtendimentoDTO.class,
				AtualizarAtendimentoRequest.class,
				AtualizarAvulsoRequest.class,
				AtualizarEmpresaRequest.class,
				AtualizarEquipamentoRequest.class,
				AtualizarLoginRequest.class,
				AtualizarManutencaoRequest.class,
				AtualizarStatusRequest.class,
				CadastrarAtendimentoRequest.class,
				CadastrarAvulsoRequest.class,
				CadastrarEmpresaRequest.class,
				CadastrarEquipamentoRequest.class,
				CadastrarManutencaoRequest.class,
				CadastroLoginRequest.class,
				LoginRequest.class,
				StatusRequest.class,
				AtendimentoResponse.class,
				AvulsoResponse.class,
				EmpresaResponse.class,
				EquipamentoResponse.class,
				ExecutorResponse.class,
				LoginAtualizacaoResponse.class,
				LoginResponse.class,
				ManutencaoResponse.class,
				ApiError.class,
				ErrorDetails.class,
				DefaultErrorResponse.class);

		for (Class<?> clazz : classes) {
			exercisePojo(clazz);
		}
	}

	@Test
	void deveCobrirConstrutorDaDefaultErrorException() {
		DefaultErrorException exception = new DefaultErrorException("falha", HttpStatus.BAD_REQUEST);

		assertEquals("falha", exception.getMessage());
		assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
	}

	private void exercisePojo(Class<?> clazz) throws Exception {
		Constructor<?> noArgsConstructor = clazz.getDeclaredConstructor();
		Object instance = noArgsConstructor.newInstance();

		for (Field field : clazz.getDeclaredFields()) {
			String setterName = "set" + capitalize(field.getName());
			String getterName = resolveGetterName(field);
			Object value = sampleValue(field.getType(), field.getName());

			Method setter = clazz.getMethod(setterName, field.getType());
			Method getter = clazz.getMethod(getterName);
			setter.invoke(instance, value);
			assertEquals(value, getter.invoke(instance));
		}

		Object secondInstance = buildWithAllArgs(clazz);
		Object sameValues = buildWithAllArgs(clazz);

		assertEquals(instance, secondInstance);
		assertEquals(secondInstance, sameValues);
		assertEquals(secondInstance.hashCode(), sameValues.hashCode());
		assertNotEquals(secondInstance, new Object());
		assertNotNull(secondInstance.toString());

		assertDoesNotThrow(() -> invokeBuilderIfPresent(clazz));
	}

	private Object buildWithAllArgs(Class<?> clazz) throws Exception {
		Field[] fields = clazz.getDeclaredFields();
		Constructor<?> constructor = clazz.getDeclaredConstructor(fieldTypes(fields));
		Object[] args = new Object[fields.length];
		for (int i = 0; i < fields.length; i++) {
			args[i] = sampleValue(fields[i].getType(), fields[i].getName());
		}
		return constructor.newInstance(args);
	}

	private Class<?>[] fieldTypes(Field[] fields) {
		Class<?>[] parameterTypes = new Class<?>[fields.length];
		for (int i = 0; i < fields.length; i++) {
			parameterTypes[i] = fields[i].getType();
		}
		return parameterTypes;
	}

	private void invokeBuilderIfPresent(Class<?> clazz) throws Exception {
		Method builderMethod;
		try {
			builderMethod = clazz.getMethod("builder");
		} catch (NoSuchMethodException exception) {
			return;
		}

		Object builder = builderMethod.invoke(null);
		Class<?> builderClass = builder.getClass();

		for (Field field : clazz.getDeclaredFields()) {
			Method fieldMethod = builderClass.getMethod(field.getName(), field.getType());
			fieldMethod.invoke(builder, sampleValue(field.getType(), field.getName()));
		}

		Method buildMethod = builderClass.getMethod("build");
		Object built = buildMethod.invoke(builder);
		assertNotNull(built);
		assertTrue(clazz.isInstance(built));
	}

	private String resolveGetterName(Field field) {
		if (field.getType().equals(boolean.class) || field.getType().equals(Boolean.class)) {
			String booleanGetter = "is" + capitalize(field.getName());
			try {
				field.getDeclaringClass().getMethod(booleanGetter);
				return booleanGetter;
			} catch (NoSuchMethodException exception) {
				return "get" + capitalize(field.getName());
			}
		}
		return "get" + capitalize(field.getName());
	}

	private String capitalize(String value) {
		return Character.toUpperCase(value.charAt(0)) + value.substring(1);
	}

	private Object sampleValue(Class<?> type, String fieldName) {
		if (type.equals(String.class)) {
			return fieldName + "-valor";
		}
		if (type.equals(int.class) || type.equals(Integer.class)) {
			return 7;
		}
		if (type.equals(long.class) || type.equals(Long.class)) {
			return 9L;
		}
		if (type.equals(double.class) || type.equals(Double.class)) {
			return 12.5d;
		}
		if (type.equals(float.class) || type.equals(Float.class)) {
			return 8.5f;
		}
		if (type.equals(boolean.class) || type.equals(Boolean.class)) {
			return true;
		}
		if (type.equals(BigDecimal.class)) {
			return BigDecimal.TEN;
		}
		if (type.equals(LocalDate.class)) {
			return LocalDate.of(2026, 3, 21);
		}
		if (type.equals(LocalDateTime.class)) {
			return LocalDateTime.of(2026, 3, 21, 10, 30);
		}
		if (type.equals(HttpStatus.class)) {
			return HttpStatus.OK;
		}
		if (type.equals(List.class)) {
			return List.of();
		}
		throw new IllegalArgumentException("Tipo nao suportado em teste: " + type);
	}
}
