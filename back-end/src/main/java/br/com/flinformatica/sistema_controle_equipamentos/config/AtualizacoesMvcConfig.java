package br.com.flinformatica.sistema_controle_equipamentos.config;

import java.util.Set;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import br.com.flinformatica.sistema_controle_equipamentos.services.AtualizacoesService;
import lombok.RequiredArgsConstructor;

@Configuration(proxyBeanMethods = false)
@RequiredArgsConstructor
public class AtualizacoesMvcConfig implements WebMvcConfigurer {
    private static final Set<String> ESCRITAS = Set.of("POST", "PUT", "PATCH", "DELETE");
    private static final Set<String> MODULOS = Set.of("agendamento", "atendimento", "avulso", "caixa",
            "clientes", "compras", "empresa", "financeiro", "equipamento", "imagens", "fornecedores",
            "manutencao", "vendas", "servicos", "produtos", "orcamentos", "portal");
    private static final Set<String> USUARIOS = Set.of("/login/cadastrar", "/login/atualizar", "/login/excluir/{id}");
    private final ObjectProvider<AtualizacoesService> atualizacoes;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                    Object handler, Exception erro) {
                if (!ESCRITAS.contains(request.getMethod()) || erro != null
                        || response.getStatus() < 200 || response.getStatus() >= 300) return;
                if (request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE) instanceof String rota) {
                    String modulo = rota.split("/", 3)[1];
                    if (USUARIOS.contains(rota)) {
                        atualizacoes.ifAvailable(servico -> servico.equipe("usuarios"));
                        return;
                    }
                    if ("/importacoes-xml/confirmar".equals(rota)) {
                        atualizacoes.ifAvailable(servico -> Set.of("compras", "financeiro", "produtos", "clientes", "fornecedores")
                                .forEach(servico::equipe));
                    } else if ("/importacoes-xml/cadastros/{tipo}/confirmar".equals(rota)) {
                        atualizacoes.ifAvailable(servico -> Set.of("clientes", "fornecedores").forEach(servico::equipe));
                    } else if (MODULOS.contains(modulo)) {
                        atualizacoes.ifAvailable(servico -> servico.equipe(modulo));
                    }
                }
            }
        });
    }
}
