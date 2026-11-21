package br.com.flinformatica.sistema_controle_equipamentos.models.requests;
import jakarta.validation.constraints.*;
public record AbrirChamadoRequest(@NotBlank @Size(max=5000) String descricao,@NotBlank @Pattern(regexp="[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}") String chave_abertura, @Size(max=120) String titulo) {}
