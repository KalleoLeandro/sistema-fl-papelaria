import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '@environments/environment';
import { DadosComerciaisPdf, PdfExportService } from './pdf-export.service';

beforeEach(() => TestBed.configureTestingModule({
  providers: [provideHttpClient(), provideHttpClientTesting()]
}));

describe('Impressao da OS com venda vinculada', () => {
  it('inclui os itens e o total do rascunho no documento entregue ao cliente', () => {
    const source = document.createElement('div');
    source.id = 'avulso-detalhes-pdf';
    source.innerHTML = '<div class="tab-pane active"><div><label>Tipo de Atendimento</label><h6>Oficina</h6></div><div><label>Status do Atendimento</label><h6>CONCLUÍDO</h6></div></div>';
    source.insertAdjacentHTML('beforeend', '<div><label>Histórico</label>Registro interno</div>');
    for (const nome of ['Descrição do defeito', 'Laudo técnico', 'Solução do problema', 'Observações']) {
      source.insertAdjacentHTML('beforeend', '<div data-os-texto><label>' + nome + '</label><div class="details-richtext"><p>Texto de ' + nome + '</p></div></div>');
    }
    const service = TestBed.inject(PdfExportService);
    const documento = service['buildPdfContent'](source, {
      ordem: { previsto: true }, venda: false, cliente: { codigo: 451, nome: 'Cliente teste' },
      itens: [{ descricao: 'Reparo da placa', quantidade: 2, valor_unitario: 75 }],
      desconto: 0, acrescimo: 0, total: 150, pagamentos: []
    });
    expect(documento.textContent).toContain('Código');
    expect(documento.textContent).toContain('000451');
    expect(documento.textContent).toContain('451');
    expect(documento.textContent).toContain('Cliente teste');
    expect(documento.textContent).toContain('Reparo da placa');
    expect(documento.textContent).toContain('Dados do cliente');
    expect(documento.textContent).toContain('Oficina');
    expect(documento.textContent).not.toContain('Registro interno');
    for (const nome of ['Descrição do defeito', 'Laudo técnico', 'Solução do problema', 'Observações']) {
      expect(documento.textContent).toContain('Texto de ' + nome);
    }
    expect(documento.textContent).not.toContain('Status do Atendimento');
    expect(documento.textContent).not.toContain('CONCLUÍDO');
    expect(documento.querySelector('.pdf-commercial-items')?.previousElementSibling?.textContent).toBe('Serviços e peças');
    expect(documento.textContent).not.toContain('Venda #');
    expect(documento.querySelectorAll('.pdf-commercial-item-field').length).toBe(4);
    expect(documento.textContent).toContain('Totais');
    expect(documento.textContent).not.toContain('Pagamento');
    expect(documento.textContent).not.toContain('orçamento');
    expect(documento.textContent).toContain('Total previsto');
    expect(documento.textContent).toContain('150,00');
    expect(source.querySelector('label')).not.toBeNull();
  });
});

describe('PDF comercial', () => {
  const dados = {
    cliente: { codigo: 6, nome: 'CONSUMIDOR FINAL' },
    venda: true, codigo: 24, desconto: 1, acrescimo: 0, total: 6,
    itens: [{descricao: 'Borracha', quantidade: 2, valor_unitario: 3.5}],
    pagamentos: [{forma: 'PIX', valor: 4}, {forma: 'Dinheiro', valor: 2}]
  };

  it('limita o resumo ao cliente e omite os campos vazios', () => {
    const service = TestBed.inject(PdfExportService);
    const source = document.createElement('div');
    source.innerHTML = '<div class="summary-card"><span>Total atual</span><strong>6</strong></div>';
    const resumo = (cliente: typeof dados.cliente & {endereco?: string; telefone?: string}) =>
      service['buildPdfContent'](source, {...dados, cliente}).querySelector('.pdf-section-heading')!;
    const simples = resumo(dados.cliente);
    expect(Array.from(simples.querySelectorAll('label'), el => el.textContent)).toEqual(['Código', 'Nome']);
    const completo = resumo({...dados.cliente, endereco: 'Rua A, 42', telefone: '12345678'});
    expect(completo.querySelector('.pdf-dados-cliente')?.textContent).toContain('Rua A, 42');
    expect(completo.textContent).toContain('12345678');
    expect(completo.textContent).not.toContain('Total atual');
    expect(completo.textContent).not.toContain('E-mail');
  });

  it('distribui o cadastro em 12 colunas e formata CPF e CNPJ', () => {
    const service = TestBed.inject(PdfExportService);
    const cliente = {
      codigo: 42, nome: 'CLIENTE '.repeat(18), documento: '12345678901',
      endereco: 'Rua A, 42, Centro, São Paulo, SP, CEP 01001-000',
      contato: 'Ana', telefone: '1133334444', celular: '11999998888',
      email: 'atendimento'.repeat(7) + '@exemplo.com'
    };
    const bloco = service['dadosClientePdf'](cliente);
    expect(bloco.textContent).toContain('Dados do cliente');
    expect(bloco.textContent).toContain('123.456.789-01');
    expect(service['dadosClientePdf']({...cliente, documento: '12345678000199'}).textContent)
      .toContain('12.345.678/0001-99');
    const host = document.createElement('div');
    host.className = 'pdf-render-content';
    host.appendChild(bloco);
    document.body.appendChild(host);
    try {
      service['applyRenderStyles'](host);
      const campos = Array.from(bloco.querySelectorAll<HTMLElement>('.pdf-field-static'));
      expect(campos.map(c => c.style.gridColumn)).toEqual([1,8,3,12,3,3,6,12].map(n => 'span ' + n));
      for (const campo of campos) expect(campo.scrollWidth).toBeLessThanOrEqual(campo.clientWidth + 1);
      expect(campos[0].querySelector('label')!.offsetHeight).toBe(campos[1].querySelector('label')!.offsetHeight);
    } finally {
      host.remove();
    }
  });

  it('exibe Totais sem formas de pagamento no orçamento', () => {
    const host = TestBed.inject(PdfExportService)['buildPdfContent'](document.createElement('div'), {...dados, venda: false});
    const bloco = host.querySelector('.pdf-commercial-closing')!;
    expect(bloco.querySelector('.pdf-section-kicker')?.textContent).toBe('Totais');
    expect(bloco.textContent).toContain('Total do orçamento');
    expect(bloco.querySelector('.pdf-pagamentos')).toBeNull();
  });

  it('monta quatro colunas e mantém desconto e pagamentos no fechamento', () => {
    const service = TestBed.inject(PdfExportService);
    const host = service['buildPdfContent'](document.createElement('div'), dados);
    const campos = host.querySelectorAll('.pdf-commercial-item-field');
    expect(campos.length).toBe(4);
    expect(campos[3].textContent).toContain('7,00');
    expect(host.textContent).toContain('Itens da venda');
    const fechamento = host.querySelector('.pdf-commercial-closing')!;
    expect(fechamento.querySelector('.pdf-section-kicker')?.textContent).toBe('Pagamento');
    expect(fechamento.textContent).not.toContain('Subtotal dos itens');
    expect(fechamento.textContent).toContain('Desconto');
    document.body.appendChild(host);
    try {
      host.classList.add('pdf-render-content');
      service['applyRenderStyles'](host);
      const tabela = fechamento.querySelector('table')!.getBoundingClientRect();
      const valores = fechamento.querySelector('.row')!.getBoundingClientRect();
      expect(tabela.width / fechamento.clientWidth).toBeCloseTo(0.65, 2);
      expect(tabela.top - valores.bottom).toBeGreaterThanOrEqual(23);
    } finally {
      host.remove();
    }
    expect(fechamento.textContent).toContain('1,00');
    const linhas = fechamento.querySelectorAll('tbody tr');
    expect(linhas.length).toBe(2);
    expect(linhas[0].textContent).toContain('4,00');
    const dinheiro = linhas[1].querySelectorAll('td');
    expect(fechamento.textContent).not.toContain('Valor entregue');
    expect(fechamento.textContent).not.toContain('Troco');
    expect(dinheiro.length).toBe(2);
    expect(dinheiro[1].textContent).toContain('2,00');
    const totais = fechamento.querySelectorAll('tfoot td');
    expect(totais.length).toBe(2);
    expect(totais[1].textContent).toContain('6,00');
  });

  it('abre o PDF em nova aba sem disparar download', async () => {
    const service = TestBed.inject(PdfExportService);
    const source = document.createElement('div');
    source.innerHTML = '<article class="summary-card"><span>Cliente</span><strong>JOÃO SILVA</strong></article>';
    const host = document.createElement('div');
    host.style.cssText = 'width:200px;height:100px;background:white';
    host.appendChild(source);
    document.body.appendChild(host);
    spyOn<any>(service, 'buildRenderHost').and.resolveTo(host);
    const aba = document.createElement('iframe');
    document.body.appendChild(aba);
    try {
      const abrir = spyOn(window, 'open').and.returnValue(aba.contentWindow);
      const url = spyOn(aba.contentDocument!.defaultView!.URL, 'createObjectURL').and.returnValue('about:blank');
      const gerar = service.exportarComercial(source, dados);
      expect(abrir).toHaveBeenCalledWith('', '_blank');
      await gerar;
      const arquivo = url.calls.mostRecent().args[0] as File;
      expect(arquivo.name).toBe('Venda 000024.pdf');
      expect(arquivo.type).toBe('application/pdf');
      expect(aba.contentDocument!.querySelector('iframe')?.title).toBe('Venda 000024');
    } finally {
      aba.remove();
    }
  });

  it('avisa quando o navegador bloqueia a aba', async () => {
    spyOn(window, 'open').and.returnValue(null);
    const service = TestBed.inject(PdfExportService);
    await expectAsync(service.exportElementToPdf(document.createElement('div'), 'Relatório'))
      .toBeRejectedWithError(/pop-ups/);
  });

  it('usa somente o tipo e o número no arquivo', () => {
    const service = TestBed.inject(PdfExportService);
    expect(service['nomeArquivoComercial'](dados)).toBe('Venda 000024');
    expect(service['nomeArquivoComercial']({...dados, venda: false})).toBe('Orçamento 000024');
    expect(service['nomeArquivoComercial']({...dados, codigo: 0})).toBe('Venda');
  });

  const montar = async (documento: DadosComerciaisPdf, texto: Record<string, string>) => {
    const service = TestBed.inject(PdfExportService);
    spyOn<any>(service, 'imageToBase64').and.resolveTo('');
    const render = service['buildRenderHost'](document.createElement('div'), 'Documento', documento);
    TestBed.inject(HttpTestingController).expectOne(environment.apiUrl + '/config/textos-pdf').flush(texto);
    return render;
  };

  it('acrescenta ao final o texto do tipo de documento', async () => {
    const textos = {ORDEM_SERVICO: 'Texto OS', VENDA: 'Texto venda', ORCAMENTO: 'Linha 1\n\n<b>Linha 2</b>'};
    const casos: [DadosComerciaisPdf, string][] = [
      [dados, textos.VENDA],
      [{...dados, venda: false}, textos.ORCAMENTO],
      [{...dados, venda: false, ordem: {previsto: false}}, textos.ORDEM_SERVICO]
    ];
    for (const [documento, esperado] of casos) {
      const host = await montar(documento, textos);
      try {
        const blocos = host.querySelectorAll('.pdf-texto-final');
        expect(blocos.length).toBe(1);
        expect(blocos[0].textContent).toBe(esperado);
        expect(host.querySelector('.pdf-assinaturas')).toBe(documento.ordem ? blocos[0].nextElementSibling : null);
        expect(host.querySelectorAll('.pdf-assinaturas span').length).toBe(documento.ordem ? 2 : 0);
        expect(blocos[0].querySelector('label, .pdf-section-kicker')).toBeNull();
        expect(blocos[0].previousElementSibling?.classList).toContain('pdf-commercial-closing');
      } finally {
        host.remove();
      }
      TestBed.resetTestingModule();
      TestBed.configureTestingModule({providers: [provideHttpClient(), provideHttpClientTesting()]});
    }
  });

  it('mantém as assinaturas juntas no fim da OS com várias páginas', async () => {
    const host = await montar({...dados, venda: false, ordem: {previsto: true}}, {ORDEM_SERVICO: 'Termos e condições. '.repeat(600)});
    try {
      const paginas = host.querySelectorAll<HTMLElement>('.pdf-page-section');
      expect(paginas.length).toBeGreaterThan(1);
      const ultima = paginas[paginas.length - 1];
      expect(ultima.lastElementChild?.classList).toContain('pdf-assinaturas');
      expect(ultima.offsetHeight).toBeLessThanOrEqual(parseFloat(getComputedStyle(ultima).minHeight));
      expect(host.querySelectorAll('.pdf-assinaturas').length).toBe(1);
      expect(ultima.textContent).toContain('Assinatura do cliente');
      expect(ultima.textContent).toContain('Assinatura do técnico');
    } finally { host.remove(); }
  });

  it('não cria bloco quando o texto está vazio', async () => {
    const host = await montar(dados, {VENDA: ' \n '});
    expect(host.querySelector('.pdf-texto-final')).toBeNull();
    host.remove();
  });

  it('continua textos longos em novas páginas sem perder nem cortar palavras', async () => {
    const texto = Array.from({length: 4000}, (_, i) => 'palavra' + i).join(' ') + ' ' + 'x'.repeat(20000);
    const host = await montar(dados, {VENDA: texto});
    try {
      const paginas = Array.from(host.querySelectorAll<HTMLElement>('.pdf-page-section'));
      expect(paginas.length).toBeGreaterThan(2);
      for (const pagina of paginas) {
        expect(pagina.offsetHeight).toBeLessThanOrEqual(parseFloat(getComputedStyle(pagina).minHeight));
        expect(pagina.querySelector('.pdf-render-header')).not.toBeNull();
      }
      const partes = Array.from(host.querySelectorAll('.pdf-texto-final'), el => el.textContent!);
      const palavras = partes.join(' ').split(' ');
      expect(palavras.slice(0, 4000)).toEqual(texto.split(' ').slice(0, 4000));
      expect(partes.join('').replace(/\s/g, '')).toBe(texto.replace(/\s/g, ''));
    } finally {
      host.remove();
    }
  });

  it('interrompe a exportação quando não consegue carregar o texto', async () => {
    const exportacao = TestBed.inject(PdfExportService).exportarComercial(document.createElement('div'), dados);
    TestBed.inject(HttpTestingController).expectOne(environment.apiUrl + '/config/textos-pdf')
      .flush(null, {status: 500, statusText: 'Erro'});
    await expectAsync(exportacao).toBeRejected();
  });
});
