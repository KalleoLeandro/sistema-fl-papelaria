import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '@environments/environment';
import { DadosComerciaisPdf, PdfExportService } from './pdf-export.service';

beforeEach(() => TestBed.configureTestingModule({
  providers: [provideHttpClient(), provideHttpClientTesting()]
}));

it('usa a data da compra na reimpressão e a de emissão no orçamento', () => {
  const service = TestBed.inject(PdfExportService);
  const dados: DadosComerciaisPdf = {
    venda: true, dataVenda: '2026-12-27T21:37:12.123456', cliente: { codigo: 6, nome: 'Cliente' },
    itens: [], desconto: 0, acrescimo: 0, total: 0, pagamentos: []
  };
  const empresa = 'CNPJ 00.000.000/0001-00\nRua da Papelaria, 10';
  const cabecalho = () => service['createPdfHeader']('', 'Documento', '30/12/2026, 12:00', dados, empresa);
  const horario = () => cabecalho().querySelector('time')?.textContent;
  expect(cabecalho().querySelector('.pdf-render-brand')?.textContent).toContain(empresa);
  expect(horario()).toBe('27/12/2026, 21:37');
  dados.dataVenda = '2026-12-28T00:37:12Z';
  expect(horario()).toBe('27/12/2026, 21:37');
  dados.venda = false;
  expect(horario()).toBe('30/12/2026, 12:00');
});

describe('Impressao da OS com venda vinculada', () => {
  it('lista itens e totais sem formas de pagamento no laudo técnico', () => {
    const source = document.createElement('div');
    source.id = 'avulso-detalhes-pdf';
    source.innerHTML = '<div class="tab-pane active"><div><label>Tipo de Atendimento</label><h6>Oficina</h6></div><div><label>Status do Atendimento</label><h6>CONCLUÍDO</h6></div></div>';
    source.insertAdjacentHTML('beforeend', '<div><label>Histórico</label>Registro interno</div>');
    for (const [tipo, nome] of Object.entries({descricao: 'Descrição da solicitação', laudo: 'Laudo técnico', solucao: 'Solução do problema', observacoes: 'Observações'})) {
      source.insertAdjacentHTML('beforeend', '<div data-os-texto="' + tipo + '"><label>' + nome + '</label><div class="details-richtext"><p>Texto de ' + nome + '</p></div></div>');
    }
    const service = TestBed.inject(PdfExportService);
    const documento = service['buildPdfContent'](source, {
      ordem: { via: 'saida', previsto: true }, venda: false, cliente: { codigo: 451, nome: 'Cliente teste' },
      itens: [{ tipo_item: 'SERVICO', descricao: 'Reparo da placa', quantidade: 2, valor_unitario: 75 }],
      desconto: 0, acrescimo: 0, total: 150, pagamentos: [{ forma: 'PIX', valor: 150 }]
    });
    expect(documento.textContent).toContain('Código');
    expect(documento.textContent).toContain('000451');
    expect(documento.textContent).toContain('451');
    expect(documento.textContent).toContain('Cliente Teste');
    expect(documento.textContent).toContain('Reparo da placa');
    expect(documento.textContent).toContain('Dados do cliente');
    expect(documento.textContent).not.toContain('Período de execução');
    expect(documento.textContent).not.toContain('Registro interno');
    expect(documento.textContent).not.toContain('Observações');
    for (const nome of ['Descrição da solicitação', 'Laudo técnico', 'Solução do problema']) {
      expect(documento.textContent).toContain('Texto de ' + nome);
    }
    expect(documento.textContent).not.toContain('Status do Atendimento');
    expect(documento.textContent).not.toContain('CONCLUÍDO');
    expect(documento.textContent).toContain('Produtos e serviços');
    expect(documento.textContent).not.toContain('Venda #');
    expect(documento.querySelectorAll('.pdf-commercial-item-field').length).toBe(4);
    expect(documento.textContent).not.toContain('PIX');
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
      expect(campos.map(c => c.style.gridColumn)).toEqual([1,4,3,2,2,5,4,3].map(n => 'span ' + n));
      expect(new Set(campos.map(c => c.offsetTop)).size).toBe(2);
      expect(campos[4].offsetTop).toBe(campos[0].offsetTop);
      expect(campos[6].offsetTop).toBe(campos[5].offsetTop);
      for (const campo of campos) expect(campo.scrollWidth).toBeLessThanOrEqual(campo.clientWidth + 1);
      expect(campos[0].querySelector('label')!.offsetHeight).toBe(campos[1].querySelector('label')!.offsetHeight);
    } finally {
      host.remove();
    }
  });

  it('capitaliza o nome apenas no PDF e mantém as preposições em minúsculas', () => {
    const service = TestBed.inject(PdfExportService);
    const cliente = { codigo: 1, nome: 'JOÃO DA SILVA E SÁ' };
    expect(service['dadosClientePdf'](cliente).textContent).toContain('João da Silva e Sá');
    expect(cliente.nome).toBe('JOÃO DA SILVA E SÁ');
    expect(service['dadosClientePdf'](dados.cliente).textContent).toContain('Consumidor Final');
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

  const montar = async (documento: DadosComerciaisPdf, texto: Record<string, string>, source = document.createElement('div')) => {
    const service = TestBed.inject(PdfExportService);
    if (!jasmine.isSpy(service['imageToBase64'])) spyOn<any>(service, 'imageToBase64').and.resolveTo('');
    const render = service['buildRenderHost'](source, service['nomeArquivoComercial'](documento), documento);
    TestBed.inject(HttpTestingController).expectOne(environment.apiUrl + '/config/textos-pdf').flush(texto);
    return render;
  };

  it('capitaliza a descrição dos itens sem alterar siglas e códigos', () => {
    const service = TestBed.inject(PdfExportService);
    expect(service['descricaoItemPdf']('INSTALAÇÃO DE HD / SSD')).toBe('Instalação de HD / SSD');
    expect(service['descricaoItemPdf']('PENTE DE MEMÓRIA RAM DDR4')).toBe('Pente de memória RAM DDR4');
  });

  it('mantém os itens sem grade interna e com a fonte dos campos do documento', async () => {
    for (const documento of [{...dados, venda: false}, dados, {...dados, venda: false, ordem: {via: 'saida' as const, previsto: false}}]) {
      const host = await montar({...documento, cliente: {...dados.cliente, endereco: 'Rua Central'}, itens: [...dados.itens, ...dados.itens]}, {});
      try {
        const tipografia = (el: Element) => {
          const estilo = getComputedStyle(el);
          return [estilo.fontSize, estilo.fontFamily, estilo.fontWeight, estilo.lineHeight, estilo.color];
        };
        const cliente = host.querySelectorAll('.pdf-dados-cliente h6');
        const nome = tipografia(cliente[1]);
        expect(tipografia(cliente[2])).toEqual(nome);
        const campos = host.querySelectorAll('.pdf-commercial-item-field');
        expect(campos.length).toBe(8);
        campos.forEach(campo => {
          expect(getComputedStyle(campo).borderWidth).toBe('0px');
          expect(getComputedStyle(campo).paddingTop).toBe('2px');
          expect(tipografia(campo.querySelector('h6')!)).toEqual(nome);
        });
        expect(getComputedStyle(host.querySelector('.pdf-commercial-item-row-compact')!).borderTopWidth).toBe('0px');
      } finally { host.remove(); }
    }
  });

  it('repete empresa, número e data no cabeçalho do orçamento sem os campos da OS', async () => {
    const host = await montar({...dados, venda: false}, {
      EMPRESA_OS: 'CNPJ 123\nRua Central', ORCAMENTO: 'Condições comerciais. '.repeat(600)
    });
    try {
      const paginas = host.querySelectorAll('.pdf-page-section');
      expect(paginas.length).toBeGreaterThan(1);
      paginas.forEach(pagina => {
        const header = pagina.querySelector('.pdf-orcamento-header')!;
        expect(header.textContent).toContain('Rua Central');
        expect(header.textContent).toContain('Orçamento Nº 000024');
        expect(header.querySelector('time')?.textContent).toBeTruthy();
        expect(header.textContent).not.toContain('Responsável técnico');
      });
    } finally { host.remove(); }
  });

  it('emite as duas vias de entrada com cabeçalho completo na mesma folha', async () => {
    const source = document.createElement('div');
    source.innerHTML = '<div data-os-texto="descricao"><label>Solicitação</label><div class="details-richtext">Limpeza</div></div>';
    const host = await montar({...dados, venda: false, ordem: {
      via: 'entrada', previsto: false, entrada: '01/01/2026 10:20', saida: '02/01/2026'
    }}, {EMPRESA_OS: 'Rua Central', ORDEM_SERVICO: 'Condições', GARANTIA_OS: 'Garantia exclusiva'}, source);
    try {
      expect(host.textContent).toContain('Via interna');
      expect(host.querySelector('.pdf-os-header')?.textContent).toContain('Via do cliente');
      const interna = host.querySelector('hr + .pdf-via-interna')!;
      expect(host.querySelectorAll('.pdf-os-header').length).toBe(2);
      const cabecalho = interna.querySelector('.pdf-os-header')!;
      expect(cabecalho.textContent).toContain('Entrada · Via interna');
      expect(cabecalho.textContent).toContain('Rua Central');
      expect(cabecalho.textContent).toContain('01/01/2026 10:20');
      expect(interna.querySelector('.pdf-texto-final + .pdf-assinaturas')).not.toBeNull();
      expect(interna.querySelector('.pdf-texto-final')?.textContent).toBe('Condições');
      expect(interna.textContent).toContain('000024');
      expect(host.querySelectorAll('.pdf-dados-cliente').length).toBe(2);
      expect(host.textContent?.match(/Limpeza/g)?.length).toBe(2);
      expect(host.querySelectorAll('.pdf-page-section').length).toBe(1);
      expect(host.querySelector('.pdf-texto-final + hr')).not.toBeNull();
      expect(interna.lastElementChild?.classList).toContain('pdf-assinaturas');
      expect(interna.querySelectorAll('.pdf-assinaturas span').length).toBe(1);
      expect(interna.querySelector('.pdf-assinaturas')?.textContent).toBe('Assinatura do cliente');
      expect(host.textContent).not.toContain('02/01/2026');
      expect(host.textContent).not.toContain('Garantia exclusiva');
      expect(host.querySelectorAll('.pdf-texto-final').length).toBe(2);
      expect(host.querySelectorAll('.pdf-assinaturas').length).toBe(1);
      expect(host.querySelector('.pdf-commercial-closing, .pdf-commercial-items')).toBeNull();
    } finally { host.remove(); }
  });

  it('lista produtos e serviços apenas no laudo técnico, com os subtotais registrados', async () => {
    for (const via of ['entrada', 'saida', 'cliente'] as const) {
      const host = await montar({...dados, venda: false, ordem: {via, previsto: false}, total: 125,
        itens: [
          {tipo_item: 'PRODUTO', descricao: 'Cabo USB', quantidade: 2, valor_unitario: 12.5},
          {tipo_item: 'SERVICO', descricao: 'Formatação', quantidade: 1, valor_unitario: 100}
        ]}, {GARANTIA_OS: 'Garantia da loja'});
      try {
        const linhas = host.querySelectorAll('.pdf-commercial-item-row');
        expect(linhas.length).toBe(via === 'saida' ? 2 : 0);
        if (via === 'saida') {
          expect(host.textContent).toContain('Produtos e serviços');
          expect(linhas[0].textContent).toContain('Cabo USB');
          expect(linhas[0].textContent).toContain('25,00');
          expect(linhas[1].textContent).toContain('Formatação');
          expect(host.textContent).not.toContain('Garantia da loja');
        }
      } finally { host.remove(); }
    }
  });

  it('mostra a forma de pagamento apenas na via do cliente da OS', async () => {
    for (const via of ['entrada', 'saida', 'cliente'] as const) {
      const host = await montar({...dados, venda: false, ordem: {via, previsto: false},
        pagamentos: [{ forma: 'PIX', valor: 150 }]}, {});
      try {
        expect(host.textContent?.includes('Forma de pagamento')).toBe(via === 'cliente');
        expect(host.textContent?.includes('PIX')).toBe(via === 'cliente');
      } finally { host.remove(); }
    }
  });

  it('omite a situação nos cabeçalhos de todas as vias da OS', async () => {
    for (const via of ['entrada', 'saida', 'cliente'] as const) {
      const ordem = { via, previsto: false, status: 'EM ATENDIMENTO', responsavel: 'Ana' };
      const host = await montar({...dados, venda: false, ordem}, {});
      try {
        const headers = host.querySelectorAll('.pdf-os-header');
        expect(headers.length).toBeGreaterThan(0);
        headers.forEach(header => {
          expect(header.textContent).toContain('Responsável técnico: Ana');
          expect(header.textContent).not.toContain('Situação');
          expect(header.textContent).not.toContain('EM ATENDIMENTO');
        });
      } finally { host.remove(); }
    }
  });

  it('divide o cabeçalho da OS e só imprime a saída quando informada', async () => {
    for (const saida of [undefined, '29/12/2026 14:30']) {
      const host = await montar({...dados, venda: false, ordem: {
        via: 'saida', previsto: false, pendente: !saida, responsavel: 'Ana', entrada: '28/12/2026 10:00', saida, tipo: 'Oficina'
      }}, {EMPRESA_OS: 'CNPJ 123\nRua Central'});
      try {
        const cabecalho = host.querySelector<HTMLElement>('.pdf-os-header')!;
        const empresa = cabecalho.querySelector<HTMLElement>('.pdf-render-brand')!;
        const atendimento = cabecalho.querySelector<HTMLElement>('.pdf-os-atendimento')!;
        expect(empresa.textContent).toContain('Rua Central');
        expect(empresa.offsetWidth).toBeLessThanOrEqual(cabecalho.offsetWidth / 2);
        expect(atendimento.textContent).toContain('Ordem de Serviço Nº 000024');
        expect(atendimento.querySelector('.pdf-os-via')?.textContent).toBe('Laudo técnico');
        expect(atendimento.textContent).toContain('Responsável técnico: Ana');
        expect(atendimento.textContent).toContain('Entrada: 28/12/2026 10:00');
        expect(atendimento.textContent?.includes('Saída:')).toBe(!!saida);
        expect(atendimento.textContent).toContain('Oficina');
        const bloco = host.querySelector<HTMLElement>('.pdf-assinaturas')!;
        expect(bloco.querySelectorAll('span').length).toBe(1);
        expect(bloco.querySelector('span')?.textContent).toBe('Assinatura do cliente');
        expect(getComputedStyle(bloco).borderTopWidth).toBe('0px');
        expect(bloco.textContent?.includes('Aprovo o orçamento')).toBe(!saida);
      } finally { host.remove(); }
    }
  });

  it('acrescenta ao final o texto do tipo de documento', async () => {
    const textos = {GARANTIA_OS: 'Texto OS', VENDA: 'Texto venda', ORCAMENTO: 'Linha 1\n\n<b>Linha 2</b>'};
    const casos: [DadosComerciaisPdf, string][] = [
      [dados, textos.VENDA],
      [{...dados, venda: false}, textos.ORCAMENTO],
      [{...dados, venda: false, ordem: {via: 'cliente', previsto: false}}, 'TERMO DE GARANTIA\n' + textos.GARANTIA_OS]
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
    const host = await montar({...dados, venda: false, ordem: {via: 'cliente', previsto: true}}, {GARANTIA_OS: 'Termos e condições. '.repeat(600)});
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
