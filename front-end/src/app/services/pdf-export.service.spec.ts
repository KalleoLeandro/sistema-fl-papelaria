import { PdfExportService } from './pdf-export.service';

describe('Impressao da OS com venda vinculada', () => {
  it('inclui os itens e o total do rascunho no documento entregue ao cliente', () => {
    const source = document.createElement('div');
    source.id = 'avulso-detalhes-pdf';
    source.innerHTML = `<div class="tab-pane active"><div><label>Código</label><h6>451</h6></div><div><label>Nome do Cliente</label><h6>Cliente teste</h6></div><section class="os-venda-itens"><h5>Servicos e pecas</h5><p>Valores previstos - venda em rascunho</p><table><thead><tr><th>Descricao</th><th>Total</th></tr></thead><tbody><tr><td>Reparo da placa</td><td>R$ 150,00</td></tr></tbody></table><strong>Total previsto: R$ 150,00</strong></section></div>`;
    const service = new PdfExportService();
    const documento = (service as any).buildPdfContent(source) as HTMLElement;
    expect(documento.textContent).toContain('Código');
    expect(documento.textContent).toContain('451');
    expect(documento.textContent).toContain('Cliente teste');
    expect(documento.textContent).toContain('Reparo da placa');
    expect(documento.textContent).toContain('Valores previstos - venda em rascunho');
    expect(documento.textContent).toContain('Total previsto: R$ 150,00');
    expect(source.querySelector('table')).not.toBeNull();
  });
});
