package br.com.flinformatica.sistema_controle_equipamentos.models.dto;
import jakarta.validation.constraints.*;
import lombok.Data;
@Data
public class Fornecedor {
    private Integer id;
    @NotBlank
    @Size(max = 1)
    @Pattern(regexp = "[fj]")
    private String tipo_pessoa;
    /** Opcional: nem todo fornecedor tem o CPF ou CNPJ informado. */
    @Size(max = 18)
    private String documento;
    @Size(max = 120)
    private String nome_fantasia;
    @NotBlank
    @Size(max = 120)
    private String razao_social;
    @Size(max = 14)
    private String inscricao_estadual;
    @Size(max = 15)
    private String inscricao_municipal;
    @Size(max = 8)
    private String cep;
    @Size(max = 120)
    private String endereco;
    @Size(max = 60)
    private String numero;
    @Size(max = 120)
    private String complemento;
    @Size(max = 60)
    private String bairro;
    @Size(max = 60)
    private String cidade;
    @Size(max = 2)
    private String uf;
    @Size(max = 20)
    private String telefone;
    @Size(max = 20)
    private String celular;
    @Size(max = 254)
    @Email
    private String email;
    @Size(max = 120)
    private String contato;
    private java.time.LocalDateTime criado_em;
    private java.time.LocalDateTime atualizado_em;
}
