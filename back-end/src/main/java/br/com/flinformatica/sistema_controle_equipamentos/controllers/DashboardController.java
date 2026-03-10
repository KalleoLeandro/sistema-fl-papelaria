package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.flinformatica.sistema_controle_equipamentos.models.dto.LucroDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.TipoAtendimentoDTO;
import br.com.flinformatica.sistema_controle_equipamentos.services.DashboardService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
public class DashboardController {

	private final DashboardService dashboardService;
	
	@GetMapping("/retornar-lucro-mes")
	public ResponseEntity<Map<String, Object>> retornarLucrosDoMes(){		
		return ResponseEntity.status(HttpStatus.OK).body(dashboardService.retornarLucrosMes());
	}
	
	@GetMapping("/retornar-lucro-ano")
	public ResponseEntity<Map<String, Object>> retornarLucrosDoAno(){		
		return ResponseEntity.status(HttpStatus.OK).body(dashboardService.retornarLucrosAno());
	}
	
	@GetMapping("/retornar-contratos-acabando")
	public ResponseEntity<Map<String, Object>> retornarContratosEncerrando(){		
		return ResponseEntity.status(HttpStatus.OK).body(dashboardService.retornarContratosEncerrando());
	}
	
	@GetMapping("/retornar-chamados-cancelados")
	public ResponseEntity<Map<String, Object>> retornarChamadosCancelados(){		
		return ResponseEntity.status(HttpStatus.OK).body(dashboardService.retornarTotalChamadosCancelados());
	}

	@GetMapping("/retornar-total-chamados-mes")
	public ResponseEntity<Map<String, Object>> retornarTotalChamadosMes(){		
		return ResponseEntity.status(HttpStatus.OK).body(dashboardService.retornarTotalChamadosMes());
	}

	@GetMapping("/retornar-chamados-atrasados")
	public ResponseEntity<Map<String, Object>> retornarChamadosAtrasados(){		
		return ResponseEntity.status(HttpStatus.OK).body(dashboardService.retornarTotalChamadosAtrasados());
	}

	@GetMapping("/retornar-chamados-atendidos-por-mim")
	public ResponseEntity<Map<String, Object>> retornarChamadosAtendidosPorMim(){		
		return ResponseEntity.status(HttpStatus.OK).body(dashboardService.retornarTotalChamadosAtendidosPorMim());
	}
	
	@GetMapping("/retornar-por-mes")
	public ResponseEntity<List<LucroDTO>> retornarTotalPorMes(){		
		return ResponseEntity.status(HttpStatus.OK).body(dashboardService.retornarTotalLucrosPorMes());
	}
	
	@GetMapping("/retornar-proporcao-atendimento")
	public ResponseEntity<List<TipoAtendimentoDTO>> retornarProporcaoAtendimento(){		
		return ResponseEntity.status(HttpStatus.OK).body(dashboardService.retornarQuantidadeAtendimentosPorTipo());
	}
	
	
}
