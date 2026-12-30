import { formatDate } from '@angular/common';
import { DomSanitizer } from '@angular/platform-browser';
import { SecurityContext } from '@angular/core';
import { normalizarExecutores } from '@components/executores/executores.component';
import { Avulso } from '@models/avulso';
import { Venda } from '@models/venda';
import { TemaSistemaService } from '@services/tema-sistema.service';
import { formatarCodigo } from '@utils/codigo';
import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { environment } from '@environments/environment';
import html2canvas from 'html2canvas';
import jsPDF from 'jspdf';
import { firstValueFrom } from 'rxjs';
import { Empresa } from '@models/empresa';
import { RegistroRelatorioCliente, RelatorioPeriodoClientes } from '@models/relatorio-periodo-clientes';

export type ViaOs = 'entrada' | 'saida' | 'cliente';

export interface DadosComerciaisPdf {
  ordem?: { via: ViaOs; deslocamento?: number; pendente?: boolean; previsto: boolean; responsavel?: string; entrada?: string; saida?: string; tipo?: string };
  codigo?: number;
  cliente: {
    codigo: number | null;
    nome: string;
    documento?: string;
    endereco?: string;
    contato?: string;
    telefone?: string;
    celular?: string;
    email?: string;
  };
  venda: boolean;
  dataVenda?: string;
  itens: { tipo_item?: string; id_produto?: number | null; codigo_servico?: number | null; valor_desconto?: number; descricao: string; valor_unitario: number; quantidade: number }[];
  desconto: number;
  acrescimo: number;
  total: number;
  pagamentos: { forma: string; valor: number }[];
}

@Injectable({
  providedIn: 'root'
})
export class PdfExportService {
  private readonly http = inject(HttpClient);
  private readonly identidade = inject(TemaSistemaService).atual;

  public async exportCompanyPeriodReport(
    empresa: Empresa,
    dataInicial: string,
    dataFinal: string,
    relatorio: RelatorioPeriodoClientes,
    aba?: Window
  ): Promise<void> {
    const source = document.createElement('div');
    const groups: Array<{ title: string; singular: string; records: RegistroRelatorioCliente[]; kind: string }> = [
      { title: 'Atendimentos', singular: 'Atendimento', records: relatorio.chamados || [], kind: 'atendimento' },
      { title: 'Manutenções', singular: 'Manutenção', records: relatorio.manutencoes || [], kind: 'manutencao' },
      { title: 'Ordens de serviço', singular: 'Ordem de serviço', records: relatorio.ordensServico || [], kind: 'ordem' }
    ];
    const total = groups.reduce((sum, group) => sum + group.records.reduce(
      (groupSum, record) => groupSum + Number(group.kind === 'ordem' ? record.total || 0 : record.valor_servico || 0), 0
    ), 0);

    source.appendChild(this.buildPeriodExecutiveSummary(empresa, dataInicial, dataFinal, groups, total));

    groups.forEach(group => {
      // Cada registro recebe uma folha exclusiva para que o conteúdo de um
      // atendimento, manutenção ou ordem de serviço não seja dividido.
      const pages = this.chunk(group.records, 1);
      pages.forEach((records) => {
        const section = document.createElement('section');
        section.className = 'pdf-render-shell pdf-page-section pdf-period-report-page';
        this.setPeriodHeaderData(section, empresa, dataInicial, dataFinal);
        const title = document.createElement('h2');
        title.className = 'pdf-section-title';
        title.textContent = records.length
          ? `${group.singular} nº ${formatarCodigo(records[0].id)}`
          : group.title;
        section.appendChild(title);

        records.forEach(record => section.appendChild(this.buildReportRecord(record, group.kind)));
        source.appendChild(section);
      });
    });

    try {
      await this.exportElementToPdf(source, `Relatório do período - ${empresa.nome_fantasia}`, aba);
    } finally {
      source.remove();
    }
  }

  private buildReportRecord(record: RegistroRelatorioCliente, kind: string): HTMLElement {
    const block = document.createElement('div');
    block.className = 'pdf-section-heading';
    const values = [
      ['Número', formatarCodigo(record.id)],
      ['Início', this.formatReportDateTime(record.data_inicio)],
      ['Fim', this.formatReportDateTime(record.data_fim)],
      ['Tipo de atendimento', record.tipo_atendimento || '—'],
      ['Status', this.reportStatus(record.status_atendimento)],
      ...(kind === 'atendimento' ? [['Solicitante', record.solicitante || '—'], ['Valor', this.reportCurrency(record.valor_servico)]] : []),
      ...(kind === 'manutencao' ? [['Equipamento', record.equipamento || '—'], ['Setor', record.setor || '—'], ['Tipo de serviço', record.tipo_servico || '—'], ['Valor', this.reportCurrency(record.valor_servico)]] : []),
      ...(kind === 'ordem' ? [['Forma de pagamento', record.forma_pagamento || '—'], ['Valor', this.reportCurrency(record.total)]] : []),
      ['Executores', this.reportExecutors(record.executores)]
    ];
    const fieldsGrid = document.createElement('div');
    fieldsGrid.className = 'pdf-period-fields-grid';
    values.forEach(([label, value]) => fieldsGrid.appendChild(this.reportHeading(label, value)));
    block.appendChild(fieldsGrid);
    const description = this.reportRichHeading('Descrição do serviço', record.descricao);
    description.classList.add('pdf-period-description-box');
    block.appendChild(description);
    return block;
  }

  private buildPeriodExecutiveSummary(
    empresa: Empresa,
    dataInicial: string,
    dataFinal: string,
    groups: Array<{ title: string; records: RegistroRelatorioCliente[]; kind: string }>,
    total: number
  ): HTMLElement {
    const section = document.createElement('section');
    section.className = 'pdf-render-shell pdf-page-section pdf-period-report-page pdf-period-executive-page';
    this.setPeriodHeaderData(section, empresa, dataInicial, dataFinal);

    const title = document.createElement('h2');
    title.className = 'pdf-section-title pdf-executive-title';
    title.textContent = 'Resumo executivo';
    section.appendChild(title);

    const totalRecords = groups.reduce((sum, group) => sum + group.records.length, 0);
    const kpiGrid = document.createElement('div');
    kpiGrid.className = 'pdf-executive-kpi-grid';
    [
      ['Total de registros', totalRecords],
      ['Atendimentos', groups[0]?.records.length || 0],
      ['Manutenções', groups[1]?.records.length || 0],
      ['Ordens de serviço', groups[2]?.records.length || 0]
    ].forEach(([label, value]) => {
      const card = document.createElement('div');
      card.className = 'pdf-executive-kpi';
      card.appendChild(this.reportHeading(String(label), String(value)));
      kpiGrid.appendChild(card);
    });
    section.appendChild(kpiGrid);

    const valueBand = document.createElement('div');
    valueBand.className = 'pdf-executive-value-band';
    const valueLabel = document.createElement('span');
    valueLabel.textContent = 'Valor total dos serviços no período';
    const value = document.createElement('strong');
    value.textContent = this.reportCurrency(total);
    valueBand.append(valueLabel, value);
    section.appendChild(valueBand);

    const panels = document.createElement('div');
    panels.className = 'pdf-executive-panels';
    const allRecords = groups.flatMap(group => group.records);
    const attendanceCategories = this.countReportCategories(allRecords.map(record => record.tipo_atendimento));
    if (attendanceCategories.length) {
      panels.appendChild(this.buildReportDistributionPanel('Atendimentos por categoria', attendanceCategories));
    }
    const maintenanceTypes = this.countReportCategories((groups[1]?.records || []).map(record => record.tipo_servico));
    if (maintenanceTypes.length) {
      panels.appendChild(this.buildReportDistributionPanel('Manutenções por tipo', maintenanceTypes));
    }
    if (panels.children.length) {
      section.appendChild(panels);
    }
    return section;
  }

  private countReportCategories(values: Array<string | undefined>): Array<{ label: string; count: number; percentage: number }> {
    const counts = new Map<string, number>();
    values.map(value => value?.trim()).filter((value): value is string => Boolean(value)).forEach(value => {
      counts.set(value, (counts.get(value) || 0) + 1);
    });
    const total = Array.from(counts.values()).reduce((sum, count) => sum + count, 0);
    return Array.from(counts.entries())
      .map(([label, count]) => ({ label, count, percentage: total ? Math.round((count / total) * 100) : 0 }))
      .sort((a, b) => b.count - a.count || a.label.localeCompare(b.label, 'pt-BR'))
      .slice(0, 6);
  }

  private buildReportDistributionPanel(
    title: string,
    categories: Array<{ label: string; count: number; percentage: number }>
  ): HTMLElement {
    const panel = document.createElement('div');
    panel.className = 'pdf-executive-panel';
    const heading = document.createElement('h3');
    heading.textContent = title;
    panel.appendChild(heading);
    categories.forEach(category => {
      const row = document.createElement('div');
      row.className = 'pdf-executive-bar-row';
      const label = document.createElement('span');
      label.className = 'pdf-executive-bar-label';
      label.textContent = category.label;
      const track = document.createElement('div');
      track.className = 'pdf-executive-bar-track';
      const fill = document.createElement('div');
      fill.className = 'pdf-executive-bar-fill';
      fill.style.width = `${category.percentage}%`;
      track.appendChild(fill);
      const percentage = document.createElement('span');
      percentage.className = 'pdf-executive-bar-percentage';
      percentage.textContent = `${category.percentage}%`;
      row.append(label, track, percentage);
      panel.appendChild(row);
    });
    return panel;
  }

  private reportHeading(label: string, value: string): HTMLElement {
    const field = document.createElement('div');
    const labelElement = document.createElement('label');
    const valueElement = document.createElement('p');
    labelElement.textContent = label;
    valueElement.textContent = value;
    field.append(labelElement, valueElement);
    return field;
  }

  private chunk<T>(records: T[], size: number): T[][] {
    return Array.from({ length: Math.ceil(records.length / size) }, (_, index) => records.slice(index * size, (index + 1) * size));
  }

  private setPeriodHeaderData(section: HTMLElement, empresa: Empresa, dataInicial: string, dataFinal: string): void {
    if (empresa.id) section.dataset['periodClientCode'] = formatarCodigo(empresa.id);
    section.dataset['periodClientName'] = empresa.nome_fantasia || 'Cliente';
    section.dataset['periodDocumentLabel'] = empresa.tipo_pessoa === 'f' ? 'CPF' : 'CNPJ';
    section.dataset['periodDocument'] = empresa.cnpj || '—';
    section.dataset['periodInterval'] = `${this.formatReportDate(dataInicial)} - ${this.formatReportDate(dataFinal)}`;
  }

  private formatReportDate(value: string): string {
    const [year, month, day] = value.split('-');
    return `${day}/${month}/${year}`;
  }

  private formatReportDateTime(value: string | Date | null): string {
    if (!value) return '—';
    return new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' }).format(new Date(value));
  }

  private reportStatus(status?: number): string {
    return ({ 1: 'Aguardando atendimento', 2: 'Em atendimento', 3: 'Finalizado', 4: 'Cancelado' } as Record<number, string>)[status || 0] || '—';
  }

  private reportExecutors(value?: string): string {
    if (!value) return '—';
    try {
      const parsed = JSON.parse(value);
      return Array.isArray(parsed) ? parsed.map(item => item.nome || item.name || item).join(', ') : value;
    } catch { return value; }
  }

  private reportCurrency(value?: number): string {
    return value == null ? '—' : new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(value);
  }

  private reportRichHeading(label: string, html?: string): HTMLElement {
    const field = document.createElement('div');
    const labelElement = document.createElement('label');
    const content = document.createElement('div');
    labelElement.textContent = label;
    content.className = 'details-richtext';
    content.innerHTML = this.sanitizeReportRichText(html);
    if (!content.textContent?.trim()) {
      content.textContent = '—';
    }
    field.append(labelElement, content);
    return field;
  }

  private sanitizeReportRichText(html?: string): string {
    if (!html) return '';
    const template = document.createElement('template');
    template.innerHTML = html;
    template.content.querySelectorAll('script, style, iframe, object, embed').forEach(element => element.remove());
    template.content.querySelectorAll('*').forEach(element => {
      Array.from(element.attributes).forEach(attribute => {
        const name = attribute.name.toLowerCase();
        const value = attribute.value.trim().toLowerCase();
        if (name.startsWith('on') || ((name === 'href' || name === 'src') && value.startsWith('javascript:'))) {
          element.removeAttribute(attribute.name);
        }
      });
    });
    return template.innerHTML;
  }

  public abrirAbaPdf(): Window {
    const aba = window.open('', '_blank');
    if (!aba) throw new Error('Permita pop-ups para este site e tente abrir o PDF novamente.');
    aba.opener = null;
    aba.document.title = 'Gerando PDF…';
    aba.document.body.textContent = 'Gerando PDF…';
    return aba;
  }

  private readonly sanitizer = inject(DomSanitizer);

  public async exportarOrdem(os: Avulso, via: ViaOs, venda: Venda | null,
                             formaPagamento: (forma?: string | null) => string, aba?: Window): Promise<void> {
    const entrada = os.data_entrada || os.data_inicio;
    if (!entrada) throw new Error('A ordem de serviço não possui data de entrada.');
    const elemento = document.createElement('div');
    const campos = [
      ['descricao', 'Descrição da solicitação', os.descricao],
      ['laudo', 'Laudo técnico', os.laudo_tecnico],
      ['solucao', 'Solução do problema', os.solucao_problema]
    ] as const;
    for (const [tipo, titulo, html] of campos) {
      if (!html || (via === 'entrada' && tipo !== 'descricao')) continue;
      const bloco = document.createElement('div');
      bloco.setAttribute('data-os-texto', tipo);
      const label = document.createElement('label');
      label.textContent = titulo;
      const texto = document.createElement('div');
      texto.className = 'details-richtext';
      texto.innerHTML = this.sanitizer.sanitize(SecurityContext.HTML, html) ?? '';
      bloco.append(label, texto);
      elemento.appendChild(bloco);
    }
    const endereco = [os.endereco, os.numero, os.complemento, os.bairro, os.cidade, os.uf,
      os.cep ? 'CEP ' + os.cep : ''].filter(Boolean).join(', ');
    return this.exportarComercial(elemento, {
      codigo: os.id,
      ordem: {
        via,
        previsto: false,
        responsavel: normalizarExecutores(JSON.parse(os.executores || '[]')).find(e => e.principal)?.nome,
        entrada: formatDate(entrada, 'dd/MM/yyyy HH:mm', 'en-US'),
        saida: via !== 'entrada' && os.data_fim ? formatDate(os.data_fim, 'dd/MM/yyyy HH:mm', 'en-US') : undefined,
        tipo: os.tipo_atendimento
      },
      cliente: {
        codigo: os.codigo_cliente ?? null, nome: os.nome_cliente || os.razao_social,
        documento: os.cpf_cnpj, endereco, contato: os.contato,
        telefone: os.telefone, celular: os.celular, email: os.email
      },
      venda: false,
      itens: venda?.itens ?? [],
      desconto: venda?.total_desconto ?? 0,
      acrescimo: venda?.total_acrescimo ?? 0,
      total: venda?.total_geral ?? 0,
      pagamentos: venda?.pagamentos?.filter(p => p.valor_pago > 0)
        .map(p => ({ forma: formaPagamento(p.forma_pagamento), valor: p.valor_pago })) ?? []
    }, aba);
  }

  public exportarComercial(source: HTMLElement | null, dados: DadosComerciaisPdf, aba?: Window): Promise<void> {
    const nome = this.nomeArquivoComercial(dados);
    return this.gerarPdf(source, nome, nome + '.pdf', dados, aba);
  }

  public exportElementToPdf(source: HTMLElement | null, title: string, aba?: Window): Promise<void> {
    return this.gerarPdf(source, title, this.toSafeFileName(title) + '.pdf', undefined, aba);
  }

  private async gerarPdf(source: HTMLElement | null, title: string, arquivo: string, comercial?: DadosComerciaisPdf, aba?: Window): Promise<void> {
    if (!source) {
      return;
    }

    const destino = aba ?? this.abrirAbaPdf();
    let renderHost: HTMLElement | null = null;

    try {
      renderHost = await this.buildRenderHost(source, title, comercial);
      const pdf = new jsPDF('p', 'mm', 'a4');
      const pageSections = Array.from(renderHost.querySelectorAll('.pdf-page-section')) as HTMLElement[];

      if (pageSections.length) {
        for (const [index, section] of pageSections.entries()) {
          if (index > 0) {
            pdf.addPage();
          }

          const canvas = await html2canvas(section, {
            backgroundColor: '#ffffff',
            scale: 2.8,
            useCORS: true,
            logging: false
          });

          this.addCanvasToPdf(pdf, canvas, comercial?.ordem?.via === 'entrada');
        }
      } else {
        const canvas = await html2canvas(renderHost, {
          backgroundColor: '#ffffff',
          scale: 2.8,
          useCORS: true,
          logging: false
        });

        this.addCanvasToPdf(pdf, canvas);
      }

      if (destino.closed) return;
      pdf.setProperties({ title });
      const documento = destino.document;
      const arquivoPdf = new File([pdf.output('blob')], arquivo, { type: 'application/pdf' });
      const visor = documento.createElement('iframe');
      visor.title = title;
      visor.style.cssText = 'position:fixed;inset:0;width:100%;height:100%;border:0';
      // A URL pertence à aba do visualizador e é liberada quando ela fecha.
      visor.src = documento.defaultView!.URL.createObjectURL(arquivoPdf);
      documento.title = title;
      documento.body.replaceChildren(visor);
    } catch (erro) {
      destino.close();
      throw erro;
    } finally {
      renderHost?.remove();
    }
  }

  private async buildRenderHost(source: HTMLElement, title: string, comercial?: DadosComerciaisPdf): Promise<HTMLElement> {
    const clone = this.buildPdfContent(source, comercial);
    const textos = comercial ? await this.buscarTextos(comercial) : { final: '', empresa: '' };
    const host = document.createElement('div');
    let logoBase64 = '';
    try {
      const logoUrl = new URL('/fl.png', window.location.origin).href;
      logoBase64 = this.identidade().logoPdf || this.identidade().logo || await this.imageToBase64(logoUrl);
    } catch {
      logoBase64 = '';
    }
    const generatedAt = new Intl.DateTimeFormat('pt-BR', {
      dateStyle: 'short',
      timeStyle: 'short',
      timeZone: 'America/Sao_Paulo'
    }).format(new Date());

    host.className = comercial?.ordem ? 'pdf-render-host pdf-os' : 'pdf-render-host';
    const titulo = comercial?.codigo ? title.replace(/ (\d+)$/, ' Nº $1') : title;
    const pageSections = Array.from(clone.querySelectorAll('.pdf-page-section')) as HTMLElement[];

    if (pageSections.length) {
      clone.classList.add('pdf-render-content');
      pageSections.forEach((section) => {
        section.prepend(section.classList.contains('pdf-period-report-page')
          ? this.createPeriodPdfHeader(section, logoBase64, generatedAt)
          : this.createPdfHeader(logoBase64, titulo, generatedAt, comercial, textos.empresa));
      });
      host.appendChild(clone);
    } else {
      const shell = document.createElement('div');
      shell.className = 'pdf-render-shell';
      clone.classList.add('pdf-render-content');
      shell.append(this.createPdfHeader(logoBase64, titulo, generatedAt, comercial, textos.empresa), clone);
      host.appendChild(shell);
    }

    document.body.appendChild(host);
    this.applyRenderStyles(host);
    this.rebalanceCommercialItemPages(host);
    const ordem = comercial?.ordem;
    if (ordem?.via === 'entrada') {
      this.adicionarViaInterna(host, source, comercial!, textos.final.trim());
    } else if (ordem?.via === 'cliente' && textos.final.trim()) {
      this.adicionarTextoFinal(host, 'TERMO DE GARANTIA\n' + textos.final);
    } else {
      this.adicionarTextoFinal(host, textos.final);
    }
    if (ordem) {
      this.adicionarAssinaturas(host, comercial!);
    }
    this.normalizeColorsForCanvas(host);
    return host;
  }

  private buildPdfContent(source: HTMLElement, comercial?: DadosComerciaisPdf): HTMLElement {
    if (source.id === 'empresa-detalhes-pdf') {
      return this.buildEmpresaPdfContent(source);
    }

    if (source.id === 'atendimento-detalhes-pdf') {
      return this.buildAtendimentoPdfContent(source);
    }

    if (source.id === 'manutencao-detalhes-pdf') {
      return this.buildManutencaoPdfContent(source);
    }

    if (comercial) {
      return this.buildComercialSelectedPdfContent(source, comercial);
    }



    if (
      source.id === 'equipamento-detalhes-pdf'
    ) {
      const activeTabPane = source.querySelector('.tab-pane.show.active, .tab-pane.active') as HTMLElement | null;
      const genericClone = (activeTabPane ?? source).cloneNode(true) as HTMLElement;
      this.prepareClone(genericClone);
      this.replaceTablesWithContent(genericClone);
      return genericClone;
    }

    if (source.id === 'equipamento-detalhes-pdf') {
      return this.buildTabbedSemanticPdfContent(source, [
        { paneId: '#home' },
        { paneId: '#profile', title: 'Manutenções', tablesOnly: true }
      ]);
    }

    if (source.id === 'atendimento-detalhes-pdf' || source.id === 'manutencao-detalhes-pdf' || source.id === 'avulso-detalhes-pdf') {
      return this.buildTabbedSemanticPdfContent(source, [
        { paneId: '#home' }
      ]);
    }

    if (source.id === 'comercial-detalhes-pdf') {
      return this.buildComercialPdfContent(source);
    }

    const activePane = source.querySelector('.tab-pane.show.active, .tab-pane.active') as HTMLElement | null;
    const clone = (activePane ?? source).cloneNode(true) as HTMLElement;
    this.prepareClone(clone);
    this.replaceTablesWithContent(clone);
    return clone;
  }

  private buildAtendimentoPdfContent(source: HTMLElement): HTMLElement {
    return this.buildTabbedSemanticPdfContent(source, [
      { paneId: '#home' }
    ]);
  }

  private buildManutencaoPdfContent(source: HTMLElement): HTMLElement {
    return this.buildTabbedSemanticPdfContent(source, [
      { paneId: '#home' }
    ]);
  }

  private buildComercialSelectedPdfContent(source: HTMLElement, dados: DadosComerciaisPdf): HTMLElement {
    const wrapper = document.createElement('div');
    const isVenda = dados.venda;
    const firstSection = document.createElement('section');
    firstSection.className = 'pdf-render-shell pdf-page-section';

    firstSection.appendChild(this.dadosClientePdf(dados.cliente));

    const via = dados.ordem?.via;
    if (via && via !== 'cliente') this.adicionarDadosOrdem(source, firstSection, via);
    if (via === 'entrada') {
      // A entrada é dimensionada como uma única imagem na folha A4.
      firstSection.style.minHeight = '0';
      wrapper.appendChild(firstSection);
      return wrapper;
    }
    const configFields = via ? null : this.buildFieldGridFromEntries(
      this.extractCommercialConfigEntries(source, isVenda),
      isVenda ? 'Dados da venda' : 'Dados do orçamento'
    );
    if (configFields) {
      firstSection.appendChild(configFields);
    }

    const subtotais = dados.itens.map(item => Math.round(item.valor_unitario * item.quantidade * 100));
    const itemsPages = via === 'cliente' ? [] : this.paginasItens(dados, subtotais);
    if (itemsPages.length) {
      const firstItemsBlock = itemsPages.shift();
      if (firstItemsBlock) {
        if (via === 'saida') {
          const titulo = firstItemsBlock.querySelector('.pdf-section-kicker');
          if (titulo) titulo.textContent = 'Produtos e serviços';
        }
        firstSection.appendChild(firstItemsBlock);
      }
    }

    const valores = [];
    if (dados.ordem) {
      for (const [tipo, label] of [['PRODUTO', 'Produtos'], ['SERVICO', 'Serviços']]) {
        const soma = subtotais.reduce((total, valor, i) => total + (dados.itens[i].tipo_item === tipo ? valor : 0), 0);
        if (soma || via === 'cliente') valores.push({ label, value: this.reportCurrency(soma / 100) });
      }
      if (dados.ordem.deslocamento || via === 'cliente') {
        valores.push({ label: 'Deslocamento', value: this.reportCurrency(dados.ordem.deslocamento || 0) });
      }
    }
    const closingBlock = this.buildFieldGridFromEntries(
      [
        ...valores,
        { label: 'Desconto', value: this.reportCurrency(dados.desconto) },
        ...(dados.acrescimo ? [{ label: 'Acréscimo', value: this.reportCurrency(dados.acrescimo) }] : []),
        { label: dados.ordem ? (dados.ordem.previsto ? 'Total previsto' : 'Total da OS') : isVenda ? 'Total da venda' : 'Total do orçamento', value: this.reportCurrency(dados.total) }
      ],
      isVenda ? 'Pagamento' : 'Totais'
    );
    if (closingBlock) {
      closingBlock.classList.add('pdf-commercial-closing');
      if (isVenda && !dados.ordem && dados.pagamentos.length) {
        const tabela = document.createElement('table');
        tabela.className = 'pdf-pagamentos';
        tabela.innerHTML = '<thead><tr><th>Forma de pagamento</th><th>Valor pago</th></tr></thead>';
        const adicionarLinha = (secao: HTMLTableSectionElement, forma: string, pago: number) => {
          const linha = secao.insertRow();
          linha.insertCell().textContent = forma;
          linha.insertCell().textContent = this.reportCurrency(pago);
        };
        const corpo = tabela.createTBody();
        for (const { forma, valor } of dados.pagamentos) {
          adicionarLinha(corpo, forma, valor);
        }
        if (dados.pagamentos.length > 1) {
          adicionarLinha(tabela.createTFoot(), 'Total',
            dados.pagamentos.reduce((soma, p) => soma + p.valor, 0));
        }
        const formas = document.createElement('div');
        formas.className = 'pdf-formas-pagamento';
        formas.appendChild(tabela);
        closingBlock.appendChild(formas);
      }
      const finalItemsPage = itemsPages[itemsPages.length - 1];
      (finalItemsPage ?? firstSection).appendChild(closingBlock);
    }

    const linkedSaleFields = via ? null : this.buildFieldGridFromEntries(
      this.extractCommercialLinkedSaleEntries(source),
      'Venda gerada'
    );
    if (linkedSaleFields) {
      linkedSaleFields.classList.add('pdf-commercial-closing');
      const finalTarget = itemsPages[itemsPages.length - 1] ?? firstSection;
      finalTarget.appendChild(linkedSaleFields);
    }

    wrapper.appendChild(firstSection);
    itemsPages.forEach((itemsPage) => wrapper.appendChild(itemsPage));
    return wrapper;
  }

  private adicionarDadosOrdem(source: HTMLElement, section: HTMLElement, via: ViaOs): void {
    source.querySelectorAll('[data-os-texto]').forEach(campo => {
      const tipo = campo.getAttribute('data-os-texto') ?? '';
      if (tipo !== 'descricao' && !(via === 'saida' && ['laudo', 'solucao'].includes(tipo))) return;
      const conteudo = campo.querySelector('.details-richtext');
      if (!conteudo?.textContent?.trim() && !conteudo?.querySelector('img')) return;
      const bloco = document.createElement('div');
      bloco.className = 'pdf-section-heading';
      const titulo = document.createElement('p');
      titulo.className = 'pdf-section-kicker';
      titulo.textContent = campo.querySelector('label')?.textContent ?? '';
      bloco.append(titulo, conteudo.cloneNode(true));
      section.appendChild(bloco);
    });
  }

  private replaceTablesWithContent(root: HTMLElement): void {
    Array.from(root.querySelectorAll('table')).forEach((tableElement) => {
      const table = tableElement as HTMLTableElement;
      table.replaceWith(this.buildTableContent(table));
    });
  }

  private removeVendaGeradaTables(root: HTMLElement): void {
    Array.from(root.querySelectorAll('table')).forEach((tableElement) => {
      const headers = Array.from(tableElement.querySelectorAll('thead th'))
        .map((cell) => this.normalizeTableHeader(cell.textContent || ''));

      const isInstallmentTable =
        headers.includes('parcela') &&
        headers.includes('vencimento') &&
        headers.includes('status') &&
        headers.includes('previsto') &&
        headers.includes('pago') &&
        headers.includes('saldo');

      if (!isInstallmentTable) {
        return;
      }

      const container =
        (tableElement.closest('.table-responsive') as HTMLElement | null) ??
        (tableElement.closest('.editor-card') as HTMLElement | null) ??
        tableElement;

      if (container.classList.contains('editor-card')) {
        tableElement.remove();
      } else {
        container.remove();
      }
    });
  }

  private moveCommercialItemsToEnd(root: HTMLElement): void {
    const itemsSection = Array.from(root.querySelectorAll('.editor-card, section'))
      .find((element) => element.querySelector('h3')?.textContent?.trim().toLowerCase().startsWith('itens do'));

    if (!itemsSection || !itemsSection.parentElement) {
      return;
    }

    itemsSection.parentElement.appendChild(itemsSection);
  }

  private buildCommercialItemsPages(clone: HTMLElement, isVenda: boolean): HTMLElement[] {
    const itemsSection = Array.from(clone.querySelectorAll('.editor-card, section'))
      .find((element) => element.querySelector('h3')?.textContent?.trim().toLowerCase().startsWith('itens do'));
    const table = itemsSection?.querySelector('table') as HTMLTableElement | null;
    if (!table) {
      return [];
    }

    const headerCells = Array.from(table.querySelectorAll('thead th'))
      .map((cell) => cell.textContent?.trim() || '');
    const commercialColumns = this.resolveCommercialTableColumns(headerCells);
    if (!commercialColumns?.length) {
      return [];
    }

    const rows = Array.from(table.querySelectorAll('tbody tr'))
      .map((row) => this.extractCommercialItemRow(row, commercialColumns))
      .filter((row): row is Array<{ label: string; value: string }> => row.length > 0);

    if (!rows.length) {
      return [];
    }

    const pages: HTMLElement[] = [];
    const firstPageItems = 10;
    const nextPageItems = 10;
    let index = 0;

    const firstRows = rows.slice(0, firstPageItems);
    if (firstRows.length) {
      pages.push(this.createCommercialItemsBlock(firstRows, false, isVenda));
      index = firstPageItems;
    }

    while (index < rows.length) {
      const pageRows = rows.slice(index, index + nextPageItems);
      const page = document.createElement('section');
      page.className = 'pdf-render-shell pdf-page-section';
      page.appendChild(this.createCommercialItemsBlock(pageRows, true, isVenda));
      pages.push(page);
      index += nextPageItems;
    }

    return pages;
  }

  private rebalanceCommercialItemPages(host: HTMLElement): void {
    const pageSections = Array.from(host.querySelectorAll('.pdf-page-section')) as HTMLElement[];
    const itemSections = pageSections.filter((section) => section.querySelector('.pdf-commercial-items'));
    if (!itemSections.length) {
      return;
    }

    const firstSection = itemSections[0];
    const firstBlock =
      (Array.from(firstSection.querySelectorAll('.pdf-section-heading')).find((element) =>
        element.querySelector('.pdf-commercial-items')
      ) as HTMLElement | undefined) ?? null;
    const firstList = firstSection.querySelector('.pdf-commercial-items') as HTMLElement | null;
    if (!firstBlock || !firstList) {
      return;
    }

    const closingBlocks = itemSections.flatMap((section) =>
      Array.from(section.querySelectorAll(':scope > .pdf-commercial-closing')) as HTMLElement[]
    );
    const headerTemplate = firstSection.querySelector('.pdf-render-header')?.cloneNode(true) as HTMLElement | null;
    const allRows = itemSections.flatMap((section) =>
      Array.from(section.querySelectorAll('.pdf-commercial-item-row')) as HTMLElement[]
    );

    closingBlocks.forEach((block) => block.remove());
    itemSections.slice(1).forEach((section) => section.remove());
    firstList.replaceChildren();

    let rowIndex = this.fillCommercialItemsSection(firstSection, firstList, allRows, 0);

    if (!firstList.children.length) {
      firstBlock.remove();
    }

    let insertAfter: HTMLElement = firstSection;
    while (rowIndex < allRows.length) {
      const nextSection = document.createElement('section');
      nextSection.className = 'pdf-render-shell pdf-page-section';

      if (headerTemplate) {
        nextSection.appendChild(headerTemplate.cloneNode(true));
      }

      const itemsBlock = document.createElement('div');
      itemsBlock.className = 'pdf-section-heading';
      const titulo = document.createElement('p');
      titulo.className = 'pdf-section-kicker';
      titulo.textContent = host.classList.contains('pdf-os') ? 'Produtos e serviços (continuação)' : 'Itens (continuação)';
      itemsBlock.appendChild(titulo);

      const itemsList = document.createElement('div');
      itemsList.className = 'pdf-commercial-items';
      itemsBlock.appendChild(itemsList);
      nextSection.appendChild(itemsBlock);

      insertAfter.insertAdjacentElement('afterend', nextSection);
      insertAfter = nextSection;

      rowIndex = this.fillCommercialItemsSection(nextSection, itemsList, allRows, rowIndex);
      if (!itemsList.children.length && rowIndex < allRows.length) {
        itemsList.appendChild(allRows[rowIndex]);
        rowIndex += 1;
      }
    }

    const lastSection = (Array.from(host.querySelectorAll('.pdf-page-section')).pop() as HTMLElement | undefined) ?? firstSection;
    lastSection.append(...closingBlocks);
    if (closingBlocks.length && this.excedePaginaComercial(lastSection)) {
      const final = document.createElement('section');
      final.className = 'pdf-render-shell pdf-page-section';
      if (headerTemplate) final.appendChild(headerTemplate.cloneNode(true));
      final.append(...closingBlocks);
      lastSection.after(final);
    }
  }

  private async buscarTextos(dados: DadosComerciaisPdf) {
    const tipo = dados.ordem ? (dados.ordem.via === 'cliente' ? 'GARANTIA_OS' : 'ORDEM_SERVICO') : dados.venda ? 'VENDA' : 'ORCAMENTO';
    const textos = await firstValueFrom(this.http.get<Record<string, string>>(
      environment.apiUrl + '/config/textos-pdf', { withCredentials: true }
    ));
    return { final: dados.ordem?.via === 'saida' ? '' : textos[tipo] ?? '', empresa: textos['EMPRESA_OS'] ?? '' };
  }

  private adicionarTextoFinal(host: HTMLElement, texto: string): void {
    let restante = texto.trim();
    let section = Array.from(host.querySelectorAll<HTMLElement>('.pdf-page-section')).pop();
    if (!restante || !section) return;
    const cabecalho = section.querySelector('.pdf-render-header');

    let paginaNova = false;
    while (restante) {
      const bloco = document.createElement('div');
      bloco.className = 'pdf-section-heading pdf-texto-final';
      section.appendChild(bloco);

      // Busca o maior trecho que cabe na página atual.
      let cabe = 0;
      let limite = restante.length;
      while (cabe < limite) {
        const meio = Math.ceil((cabe + limite) / 2);
        bloco.textContent = restante.slice(0, meio);
        if (this.excedePaginaComercial(section)) limite = meio - 1;
        else cabe = meio;
      }

      if (cabe < restante.length) {
        // Evita cortar uma palavra, exceto quando ela sozinha não cabe na página.
        let corte = cabe;
        while (corte > 0 && !/\s/.test(restante[corte])) corte--;
        cabe = corte || (paginaNova ? Math.max(cabe, 1) : 0);
      }

      if (cabe) {
        bloco.textContent = restante.slice(0, cabe).trimEnd();
        restante = restante.slice(cabe).trimStart();
      } else {
        bloco.remove();
      }

      if (restante) {
        const proxima = document.createElement('section');
        proxima.className = 'pdf-render-shell pdf-page-section';
        if (cabecalho) proxima.appendChild(cabecalho.cloneNode(true));
        section.after(proxima);
        section = proxima;
        paginaNova = true;
      }
    }
  }

  private adicionarViaInterna(host: HTMLElement, source: HTMLElement, dados: DadosComerciaisPdf, texto: string): void {
    const pagina = host.querySelector('.pdf-page-section');
    if (!pagina) return;
    const corte = document.createElement('hr');
    corte.style.cssText = 'margin: 18px 0 12px; border: 0; border-top: 2px dotted #555; opacity: 1';
    const interna = document.createElement('div');
    interna.className = 'pdf-via-interna';
    const cabecalho = pagina.querySelector('.pdf-os-header')!.cloneNode(true) as HTMLElement;
    cabecalho.querySelector('.pdf-os-via')!.textContent = 'Entrada · Via interna';
    interna.append(cabecalho, this.dadosClientePdf(dados.cliente));
    this.adicionarDadosOrdem(source, interna, 'entrada');
    if (texto) {
      const condicoes = document.createElement('div');
      condicoes.className = 'pdf-section-heading pdf-texto-final';
      condicoes.textContent = texto;
      pagina.appendChild(condicoes);
      interna.appendChild(condicoes.cloneNode(true));
    }
    pagina.append(corte, interna);
  }

  private adicionarAssinaturas(host: HTMLElement, dados: DadosComerciaisPdf): void {
    const pagina = Array.from(host.querySelectorAll<HTMLElement>('.pdf-page-section')).pop();
    if (!pagina) return;
    const bloco = document.createElement('div');
    bloco.className = 'pdf-assinaturas';
    const ordem = dados.ordem;
    bloco.innerHTML = '<span>Assinatura do cliente</span>';
    if (ordem?.via === 'cliente') {
      bloco.insertAdjacentHTML('beforeend', '<span>Assinatura do técnico</span>');
    } else {
      bloco.classList.add('pdf-assinatura-unica');
    }
    if (ordem?.via === 'cliente' || (ordem?.via === 'saida' && ordem.pendente)) {
      const campos = document.createElement('div');
      campos.style.cssText = 'grid-column: 1 / -1; font-size: 12px; white-space: pre-wrap';
      const formas = dados.pagamentos.map(p => p.forma).join(', ');
      campos.textContent = ordem.via === 'saida'
        ? '(  ) Aprovo o orçamento       (  ) Não aprovo o orçamento       Data ____/____/________'
        : (ordem.saida ? '' : 'Saída ____/____/________   Hora ____:____      ')
          + 'Forma de pagamento: ' + (formas || '____________________')
          + '\n(  ) Via do cliente       (  ) Via da empresa';
      if (ordem.via === 'cliente') {
        bloco.style.cssText = 'display: grid; grid-template-columns: 1fr 1fr; padding-top: 12px';
      }
      bloco.prepend(campos);
    }
    if (ordem?.via === 'entrada') {
      pagina.querySelector('.pdf-via-interna')?.appendChild(bloco);
      return;
    }
    pagina.appendChild(bloco);
    if (!this.excedePaginaComercial(pagina)) return;

    const final = document.createElement('section');
    final.className = 'pdf-render-shell pdf-page-section';
    const cabecalho = pagina.querySelector('.pdf-render-header');
    if (cabecalho) final.appendChild(cabecalho.cloneNode(true));
    pagina.after(final);
    final.appendChild(bloco);
    const texto = pagina.querySelector('.pdf-texto-final');
    if (texto && pagina.querySelector('.pdf-commercial-closing')) {
      final.insertBefore(texto, bloco);
      if (this.excedePaginaComercial(final)) pagina.appendChild(texto);
    }
  }

  private excedePaginaComercial(section: HTMLElement): boolean {
    const limite = parseFloat(getComputedStyle(section).minHeight);
    return limite > 0 && section.offsetHeight > limite;
  }

  private fillCommercialItemsSection(
    section: HTMLElement,
    list: HTMLElement,
    rows: HTMLElement[],
    startIndex: number
  ): number {
    let index = startIndex;

    while (index < rows.length) {
      const row = rows[index];
      list.appendChild(row);

      if (this.excedePaginaComercial(section)) {
        list.removeChild(row);
        break;
      }

      index += 1;
    }

    return index;
  }

  private createCommercialItemsBlock(
    rows: Array<Array<{ label: string; value: string }>>,
    continuation: boolean,
    isVenda: boolean
  ): HTMLElement {
    const block = document.createElement('div');
    block.className = 'pdf-section-heading';
    const sectionTitle = continuation
      ? `Itens ${isVenda ? 'da venda' : 'do orçamento'} continuacao`
      : `Itens ${isVenda ? 'da venda' : 'do orçamento'}`;
    block.innerHTML = `<p class="pdf-section-kicker">${sectionTitle}</p>`;

    const list = document.createElement('div');
    list.className = 'pdf-commercial-items';

    rows.forEach((row, rowIndex) => {
      const itemRow = document.createElement('div');
      itemRow.className = 'pdf-commercial-item-row';
      if (rowIndex > 0 || continuation) {
        itemRow.classList.add('pdf-commercial-item-row-compact');
      }

      row.forEach((fieldData) => {
        const field = document.createElement('div');
        field.className = 'pdf-commercial-item-field';

        if (rowIndex === 0 && !continuation) {
          const label = document.createElement('label');
          label.textContent = fieldData.label;
          field.appendChild(label);
        }

        const value = document.createElement('h6');
        value.textContent = fieldData.value;
        field.appendChild(value);
        itemRow.appendChild(field);
      });

      list.appendChild(itemRow);
    });

    block.appendChild(list);
    return block;
  }

  private buildCommercialClosingBlock(clone: HTMLElement, isVenda: boolean): HTMLElement | null {
    const fieldGroups = isVenda
      ? [
          ['Total', 'Total atual'],
          ['Forma de pagamento']
        ]
      : [
          ['Validade'],
          ['Total atual', 'Total']
        ];

    const closingBlock = this.buildFieldGridFromLabels(clone, fieldGroups, isVenda ? 'Pagamento' : 'Totais');
    if (!closingBlock) {
      return null;
    }

    closingBlock.classList.add('pdf-commercial-closing');
    return closingBlock;
  }

  private extractCommercialItemRow(
    row: Element,
    columns: Array<{ index: number; label: string }>
  ): Array<{ label: string; value: string }> {
    const cells = Array.from(row.querySelectorAll('td, th'));
    if (!cells.length) {
      return [];
    }

    return columns
      .map((column) => ({
        label: column.label,
        value: this.extractTableCellValue(cells[column.index], {
          excludeSmall: column.label === 'Catalogo'
        })
      }))
      .filter((field) => !!field.value);
  }

  private buildFieldGridFromLabels(
    scope: HTMLElement | null,
    labelGroups: string[][],
    title: string,
    displayLabels?: string[]
  ): HTMLElement | null {
    if (!scope) {
      return null;
    }

    const entries = labelGroups
      .map((group, index) => {
        const field = this.findFieldByLabel(scope, group);
        if (!field) {
          return null;
        }

        return {
          label: displayLabels?.[index] || field.label,
          value: field.value,
          rich: field.rich
        };
      })
      .filter((entry): entry is { label: string; value: string; rich: boolean } => !!entry);

    if (!entries.length) {
      return null;
    }

    const wrapper = document.createElement('div');
    wrapper.className = 'pdf-section-heading';
    wrapper.innerHTML = `<p class="pdf-section-kicker">${title}</p>`;

    const grid = document.createElement('div');
    grid.className = 'row g-3';

    entries.forEach((entry) => {
      const field = document.createElement('div');
      field.className = entry.rich ? 'col-12 pdf-full-row' : 'col-lg-4 col-md-6 col-12';
      field.appendChild(this.createStaticPdfField(entry.label, entry.value, entry.rich));
      grid.appendChild(field);
    });

    wrapper.appendChild(grid);
    return wrapper;
  }

  private buildFieldGridFromEntries(
    entries: Array<{ label: string; value: string; rich?: boolean }>,
    title: string
  ): HTMLElement | null {
    const normalizedEntries = entries.filter((entry) => !!entry.label && !!entry.value && entry.value !== '-');
    if (!normalizedEntries.length) {
      return null;
    }

    const wrapper = document.createElement('div');
    wrapper.className = 'pdf-section-heading';
    wrapper.innerHTML = `<p class="pdf-section-kicker">${title}</p>`;

    const grid = document.createElement('div');
    grid.className = 'row g-3';

    normalizedEntries.forEach((entry) => {
      const field = document.createElement('div');
      field.className = entry.rich ? 'col-12 pdf-full-row' : 'col-lg-4 col-md-6 col-12';
      field.appendChild(this.createStaticPdfField(entry.label, entry.value, !!entry.rich));
      grid.appendChild(field);
    });

    wrapper.appendChild(grid);
    return wrapper;
  }

  private dadosClientePdf(cliente: DadosComerciaisPdf['cliente']): HTMLElement {
    const bloco = document.createElement('div');
    bloco.className = 'pdf-section-heading';
    bloco.innerHTML = '<p class="pdf-section-kicker">Dados do cliente</p>';
    const grade = document.createElement('div');
    grade.className = 'pdf-dados-cliente';
    const campo = (rotulo: string, valor: string | undefined, colunas: number) => {
      const texto = valor?.trim();
      if (!texto || texto === '-') return;
      const elemento = this.createStaticPdfField(rotulo, texto);
      elemento.style.gridColumn = 'span ' + colunas;
      grade.appendChild(elemento);
    };

    const documento = (cliente.documento || '').replace(/[.\s/\-]/g, '').toUpperCase();
    const formatado = documento
      .replace(/^(\d{3})(\d{3})(\d{3})(\d{2})$/, '$1.$2.$3-$4')
      .replace(/^([A-Z0-9]{2})([A-Z0-9]{3})([A-Z0-9]{3})([A-Z0-9]{4})(\d{2})$/, '$1.$2.$3/$4-$5');
    const largura = (valor: string | undefined, colunas: number) =>
      valor?.trim() && valor.trim() !== '-' ? colunas : 0;
    const codigo = formatarCodigo(cliente.codigo);
    const telefone = largura(cliente.telefone, 2);
    const celular = largura(cliente.celular, 2);
    campo('Código', codigo, 1);
    const nome = (cliente.nome ?? '').trim().toLocaleLowerCase('pt-BR')
      .replace(/\p{L}+/gu, (palavra, indice) =>
        indice > 0 && ['da', 'das', 'de', 'do', 'dos', 'e'].includes(palavra)
          ? palavra
          : palavra.charAt(0).toLocaleUpperCase('pt-BR') + palavra.slice(1));
    campo('Nome', nome, 12 - largura(codigo, 1) - largura(formatado, 3) - telefone - celular);
    campo('CPF/CNPJ', formatado, 3);
    campo('Telefone', cliente.telefone, telefone);
    campo('Celular', cliente.celular, celular);

    const contato = largura(cliente.contato, 3);
    const email = largura(cliente.email, 4);
    campo('Endereço', cliente.endereco, 12 - email - contato);
    campo('E-mail', cliente.email, largura(cliente.endereco, 1) ? email : 12 - contato);
    campo('Contato', cliente.contato, largura(cliente.endereco, 1) || email ? contato : 12);
    bloco.appendChild(grade);
    return bloco;
  }

  private extractCommercialConfigEntries(
    source: HTMLElement,
    isVenda: boolean
  ): Array<{ label: string; value: string; rich?: boolean }> {
    const entries: Array<{ label: string; value: string; rich?: boolean }> = [];

    if (!isVenda) {
      const configScope = source.querySelector('.pdv-config-section') as HTMLElement | null;
      if (configScope) {
        const simpleEntries = [
          { label: 'Validade', value: this.findControlValueByLabel(configScope, ['Validade']) },
          { label: 'Desconto financeiro', value: this.findControlValueByLabel(configScope, ['Desconto financeiro', 'Desconto']) },
          { label: 'Acrescimo financeiro', value: this.findControlValueByLabel(configScope, ['Acrescimo financeiro']) },
          { label: 'Motivo da rejeicao', value: this.findControlValueByLabel(configScope, ['Motivo da rejeicao']) }
        ];
        entries.push(...simpleEntries.filter((entry) => !!entry.value && entry.value !== '-'));
      }
    }

    return entries;
  }

  private extractCommercialLinkedSaleEntries(source: HTMLElement): Array<{ label: string; value: string }> {
    const scope = source.querySelector('.pdv-linked-sale') as HTMLElement | null;
    if (!scope) {
      return [];
    }

    return Array.from(scope.querySelectorAll('.summary-card'))
      .map((card) => ({
        label: card.querySelector('span')?.textContent?.trim() || '',
        value: card.querySelector('strong')?.textContent?.trim() || ''
      }))
      .filter((entry) => !!entry.label && !!entry.value);
  }

  private descricaoItemPdf(descricao: string): string {
    const texto = (descricao ?? '').trim();
    if (/\p{Ll}/u.test(texto)) return texto.replace(/\p{L}/u, letra => letra.toUpperCase());
    const siglas = /^(HD|HDD|SSD|RAM|USB|CPU|GPU|PC|LCD|LED|HDMI|VGA|DVD|CD|GB|MB|TB|DDR|NVME|RGB|RJ|HP|LG|AMD|ATX|SATA|AC|DC|UPS|PDF|AUX|PVA|EVA|PVC|BIC|HB|MM|CM|ML|KG|UN)$/;
    return texto.replace(/[\p{L}\d]+/gu, (palavra, indice) => {
      if (/\d/.test(palavra) || siglas.test(palavra)) return palavra;
      const minuscula = palavra.toLocaleLowerCase('pt-BR');
      return indice === 0 ? palavra[0] + minuscula.slice(1) : minuscula;
    });
  }

  private paginasItens(dados: DadosComerciaisPdf, subtotais: number[]): HTMLElement[] {
    const isVenda = dados.venda;
    const rows = dados.itens.map((item, i) => [
      { label: 'Item', value: this.descricaoItemPdf(item.descricao) },
      { label: 'Valor unitário', value: this.reportCurrency(item.valor_unitario) },
      { label: 'Quantidade', value: item.quantidade.toLocaleString('pt-BR') },
      { label: 'Subtotal', value: this.reportCurrency(subtotais[i] / 100) }
    ]);

    if (!rows.length) {
      return [];
    }

    const pages: HTMLElement[] = [];
    const firstPageItems = 10;
    const nextPageItems = 10;
    let index = 0;

    const firstRows = rows.slice(0, firstPageItems);
    if (firstRows.length) {
      pages.push(this.createCommercialItemsBlock(firstRows, false, isVenda));
      index = firstPageItems;
    }

    while (index < rows.length) {
      const pageRows = rows.slice(index, index + nextPageItems);
      const page = document.createElement('section');
      page.className = 'pdf-render-shell pdf-page-section';
      page.appendChild(this.createCommercialItemsBlock(pageRows, true, isVenda));
      pages.push(page);
      index += nextPageItems;
    }

    return pages;
  }

  private findControlValueByLabel(scope: HTMLElement, candidateLabels: string[]): string {
    const normalizedCandidates = candidateLabels.map((label) => this.normalizeTableHeader(label));
    const containers = Array.from(scope.querySelectorAll('mat-form-field, .mat-mdc-form-field, .pdf-field-static, .totals-panel > div'));

    for (const container of containers) {
      const label = container.querySelector('mat-label, .mdc-floating-label, label, span')?.textContent?.trim() || '';
      if (!normalizedCandidates.includes(this.normalizeTableHeader(label))) {
        continue;
      }

      const input = container.querySelector('input, textarea, select') as HTMLInputElement | HTMLTextAreaElement | HTMLSelectElement | null;
      const value =
        input?.value?.trim()
        || container.querySelector('h6, strong, p, .mat-mdc-select-value-text, .mat-select-value-text')?.textContent?.trim()
        || '';

      if (value) {
        return this.normalizePrintedDateValue(value);
      }
    }

    return '';
  }

  private findSectionByTitle(root: HTMLElement, titles: string[]): HTMLElement | null {
    const normalizedTitles = titles.map((title) => this.normalizeTableHeader(title));

    return (
      Array.from(root.querySelectorAll('.editor-card, section, .col-12, .form-sections > div')).find((element) => {
        const title = element.querySelector('h3')?.textContent?.trim() || '';
        return normalizedTitles.includes(this.normalizeTableHeader(title));
      }) as HTMLElement | undefined
    ) ?? null;
  }

  private findFieldByLabel(
    scope: HTMLElement,
    candidateLabels: string[]
  ): { label: string; value: string; rich: boolean } | null {
    const normalizedCandidates = candidateLabels.map((label) => this.normalizeTableHeader(label));
    const labels = Array.from(scope.querySelectorAll('label'));

    for (const labelElement of labels) {
      const normalizedLabel = this.normalizeTableHeader(labelElement.textContent || '');
      if (!normalizedCandidates.includes(normalizedLabel)) {
        continue;
      }

      const wrapper =
        (labelElement.closest('.pdf-field-static') as HTMLElement | null) ??
        (labelElement.closest('[class*="col-"]') as HTMLElement | null) ??
        labelElement.parentElement;

      if (!wrapper) {
        continue;
      }

      const richText = wrapper.querySelector('.details-richtext, .details-observacoes, .ql-editor') as HTMLElement | null;
      const valueCandidates = Array.from(wrapper.querySelectorAll('h6, .pdf-field-static h6, strong, p'))
        .map((element) => element.textContent?.replace(/\s+/g, ' ').trim() || '')
        .filter(Boolean);

      const value = richText?.textContent?.replace(/\s+/g, ' ').trim() || valueCandidates[0] || '';
      if (!value) {
        continue;
      }

      return {
        label: labelElement.textContent?.trim() || candidateLabels[0],
        value: this.normalizePrintedDateValue(value),
        rich: !!richText
      };
    }

    return null;
  }

  private filterCommercialSections(clone: HTMLElement, source: HTMLElement): void {
    const sourceText = source.textContent?.toLowerCase() || '';
    const isVenda = sourceText.includes('pdv') || sourceText.includes('venda gerada');

    Array.from(clone.querySelectorAll('.editor-card, section')).forEach((sectionElement) => {
      const title = sectionElement.querySelector('h3')?.textContent?.trim().toLowerCase() || '';

      if (isVenda && title === 'acoes do orçamento') {
        sectionElement.remove();
      }

      if (!isVenda && title === 'venda gerada') {
        sectionElement.remove();
      }
    });
  }

  private buildTableContent(table: HTMLTableElement): HTMLElement {
    const wrapper = document.createElement('div');
    wrapper.className = 'pdf-table-content';

    const headerCells = Array.from(table.querySelectorAll('thead th'))
      .map((cell) => cell.textContent?.trim() || '');
    const commercialColumns = this.resolveCommercialTableColumns(headerCells);

    const bodyRows = Array.from(table.querySelectorAll('tbody tr'));
    const rows = bodyRows.length ? bodyRows : Array.from(table.querySelectorAll('tr'));

    rows.forEach((row) => {
      const cells = Array.from(row.querySelectorAll('td, th'));
      if (!cells.length) {
        return;
      }

      const rowBlock = document.createElement('div');
      rowBlock.className = 'pdf-table-row';

      cells.forEach((cell, index) => {
        if (commercialColumns && !commercialColumns.some((column) => column.index === index)) {
          return;
        }

        const value = this.extractTableCellValue(cell);
        if (!value) {
          return;
        }

        const field = document.createElement('div');
        field.className = 'pdf-table-field';

        const labelText = commercialColumns?.find((column) => column.index === index)?.label || headerCells[index]?.trim();
        if (labelText) {
          const label = document.createElement('label');
          label.textContent = labelText;
          field.appendChild(label);
        }

        const content = document.createElement('p');
        content.textContent = this.normalizePrintedDateValue(value);
        field.appendChild(content);
        rowBlock.appendChild(field);
      });

      if (rowBlock.children.length) {
        wrapper.appendChild(rowBlock);
      }
    });

    if (!wrapper.children.length) {
      const empty = document.createElement('p');
      empty.textContent = table.textContent?.replace(/\s+/g, ' ').trim() || 'Nenhum registro encontrado.';
      wrapper.appendChild(empty);
    }

    return wrapper;
  }

  private extractTableCellValue(cell: Element, options?: { excludeSmall?: boolean }): string {
    const selector = options?.excludeSmall
      ? 'h6, .pdf-value-stack p, .pdf-field-static h6, strong, span'
      : 'h6, .pdf-value-stack p, .pdf-field-static h6, strong, small, span';

    const semanticValues = Array.from(
      cell.querySelectorAll(selector)
    )
      .map((element) => element.textContent?.replace(/\s+/g, ' ').trim() || '')
      .filter(Boolean);

      if (semanticValues.length) {
        if (semanticValues.length === 1) {
        return this.normalizePrintedDateValue(semanticValues[0]);
      }

      return this.normalizePrintedDateValue(semanticValues.join(': '));
    }

    return this.normalizePrintedDateValue(cell.textContent?.replace(/\s+/g, ' ').trim() || '');
  }

  private normalizePrintedDateValue(value: string): string {
    const trimmed = value.trim();
    if (!trimmed) {
      return '';
    }

    const exactDateMatch = trimmed.match(/^(\d{4})-(\d{2})-(\d{2})$/);
    if (exactDateMatch) {
      const [, year, month, day] = exactDateMatch;
      return `${day}/${month}/${year}`;
    }

    const isoDateMatch = trimmed.match(/^(\d{4})-(\d{2})-(\d{2})T/);
    if (isoDateMatch) {
      const [, year, month, day] = isoDateMatch;
      return `${day}/${month}/${year}`;
    }

    return trimmed;
  }

  private resolveCommercialTableColumns(headers: string[]): Array<{ index: number; label: string }> | null {
    const normalizedHeaders = headers.map((header) => this.normalizeTableHeader(header));
    const catalogIndex = normalizedHeaders.indexOf('catalogo');

    if (catalogIndex === -1) {
      return null;
    }

    const quantityIndex = normalizedHeaders.findIndex((header) => header === 'qtd' || header === 'quantidade');
    const unitValueIndex = normalizedHeaders.findIndex((header) => header === 'vlr unit' || header === 'valor unitario');
    const discountValueIndex = normalizedHeaders.findIndex((header) => header === 'vlr desc' || header === 'valor desconto');
    const discountPercentIndex = normalizedHeaders.findIndex((header) => header === 'desc' || header === 'percent desc');
    const totalIndex = normalizedHeaders.indexOf('total');

    const allowedColumns = [
      { index: catalogIndex, label: 'Catalogo' },
      { index: quantityIndex, label: 'Quantidade' },
      { index: unitValueIndex, label: 'Valor unitario' },
      { index: discountValueIndex !== -1 ? discountValueIndex : discountPercentIndex, label: 'Desconto' },
      { index: totalIndex, label: 'Total' }
    ].filter((column) => column.index !== -1);

    return allowedColumns.length ? allowedColumns : null;
  }

  private normalizeTableHeader(value: string): string {
    return value
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .replace(/[^a-zA-Z0-9]+/g, ' ')
      .trim()
      .toLowerCase();
  }

  private buildEmpresaPdfContent(source: HTMLElement): HTMLElement {
    const wrapper = document.createElement('div');
    const dadosBasicos = source.querySelector('#home') as HTMLElement | null;
    const equipamentos = source.querySelector('#profile') as HTMLElement | null;

    if (dadosBasicos) {
      const basicsSection = document.createElement('section');
      basicsSection.className = 'pdf-render-shell pdf-page-section';
      basicsSection.appendChild(this.buildEmpresaBasicsSection(dadosBasicos));
      wrapper.appendChild(basicsSection);
    }

    if (equipamentos) {
      const heading = document.createElement('div');
      heading.className = 'pdf-section-heading';
      heading.innerHTML = `
        <p class="pdf-section-kicker">Equipamentos</p>
      `;

      const equipmentSection = document.createElement('section');
      equipmentSection.className = 'pdf-render-shell pdf-page-section';
      equipmentSection.appendChild(heading);
      equipmentSection.appendChild(this.buildEmpresaEquipmentSection(equipamentos));
      wrapper.appendChild(equipmentSection);
    }

    return wrapper;
  }

  private buildEmpresaBasicsSection(source: HTMLElement): HTMLElement {
    const content = document.createElement('div');
    const grid = document.createElement('div');
    grid.className = 'row g-3';

    const fieldWrappers = Array.from(source.querySelectorAll('label'))
      .map((label) => label.parentElement as HTMLElement | null)
      .filter((element, index, items): element is HTMLElement => !!element && items.indexOf(element) === index);

    fieldWrappers.forEach((fieldWrapper) => {
      const label = fieldWrapper.querySelector('label')?.textContent?.trim();
      const richText = fieldWrapper.querySelector('.ql-editor, .details-richtext') as HTMLElement | null;
      const headingValue = fieldWrapper.querySelector('h6')?.textContent?.trim();
      const textValue = richText?.innerHTML?.trim() || richText?.textContent?.trim() || headingValue || '';

      if (!label || !textValue) {
        return;
      }

      const field = document.createElement('div');
      field.className = richText ? 'col-12 pdf-full-row' : 'col-lg-4 col-md-6 col-12';
      field.innerHTML = `<label>${label}</label>`;

      if (richText) {
        const richContainer = document.createElement('div');
        richContainer.className = 'details-richtext';
        richContainer.innerHTML = richText.innerHTML;
        field.appendChild(richContainer);
      } else {
        const value = document.createElement('h6');
        value.textContent = textValue;
        field.appendChild(value);
      }

      grid.appendChild(field);
    });

    content.appendChild(grid);
    return content;
  }

  private buildEmpresaEquipmentSection(source: HTMLElement): HTMLElement {
    const content = document.createElement('div');
    const sourceTable = source.querySelector('table') as HTMLTableElement | null;

    if (!sourceTable) {
      const empty = document.createElement('p');
      empty.textContent = 'Nenhum equipamento encontrado.';
      content.appendChild(empty);
      return content;
    }

    content.appendChild(this.buildTableContent(sourceTable));
    return content;
  }

  private buildTabbedSemanticPdfContent(
    source: HTMLElement,
    panes: Array<{ paneId: string; title?: string; tablesOnly?: boolean }>
  ): HTMLElement {
    const wrapper = document.createElement('div');

    panes.forEach((paneConfig) => {
      const pane = source.querySelector(paneConfig.paneId) as HTMLElement | null;
      if (!pane) {
        return;
      }

      const section = document.createElement('section');
      section.className = 'pdf-render-shell pdf-page-section';

      if (paneConfig.title) {
        const heading = document.createElement('div');
        heading.className = 'pdf-section-heading';
        heading.innerHTML = `<p class="pdf-section-kicker">${paneConfig.title}</p>`;
        section.appendChild(heading);
      }

      section.appendChild(
        paneConfig.tablesOnly
          ? this.buildSemanticTablesOnlyContent(pane)
          : this.buildSemanticDetailsContent(pane)
      );

      wrapper.appendChild(section);
    });

    return wrapper;
  }

  private buildSemanticDetailsContent(source: HTMLElement): HTMLElement {
    const clone = source.cloneNode(true) as HTMLElement;
    this.prepareClone(clone);

    const content = document.createElement('div');
    const grid = document.createElement('div');
    grid.className = 'row g-3';

    const labels = Array.from(clone.querySelectorAll('label'))
      .filter((label) => !label.closest('table'));

    const seen = new Set<HTMLElement>();

    labels.forEach((labelElement) => {
      const wrapper = (labelElement.closest('[class*="col-"]') as HTMLElement | null) ?? labelElement.parentElement;
      if (!wrapper || seen.has(wrapper)) {
        return;
      }

      seen.add(wrapper);
      const label = labelElement.textContent?.trim();
      if (!label) {
        return;
      }

      const richText = wrapper.querySelector('.details-richtext, .details-observacoes, .ql-editor') as HTMLElement | null;
      const values = Array.from(wrapper.querySelectorAll('h6, .pdf-field-static h6, strong'))
        .map((element) => element.textContent?.trim() || '')
        .filter(Boolean);

      if (!richText && !values.length) {
        return;
      }

      const field = document.createElement('div');
      field.className = richText ? 'col-12 pdf-full-row' : this.resolveSemanticColumnClass(wrapper);
      field.innerHTML = `<label>${label}</label>`;

      if (richText) {
        const richContainer = document.createElement('div');
        richContainer.className = 'details-richtext';
        richContainer.innerHTML = richText.innerHTML;
        field.appendChild(richContainer);
      } else {
        const value = document.createElement('div');
        value.className = 'pdf-value-stack';
        values.forEach((item) => {
          const line = document.createElement('p');
          line.textContent = item;
          value.appendChild(line);
        });
        field.appendChild(value);
      }

      grid.appendChild(field);
    });

    if (grid.children.length) {
      content.appendChild(grid);
    }

    Array.from(clone.querySelectorAll('table')).forEach((tableElement) => {
      content.appendChild(this.buildTableContent(tableElement as HTMLTableElement));
    });

    return content;
  }

  private buildSemanticTablesOnlyContent(source: HTMLElement): HTMLElement {
    const clone = source.cloneNode(true) as HTMLElement;
    this.prepareClone(clone);

    const content = document.createElement('div');
    const table = clone.querySelector('table') as HTMLTableElement | null;
    if (!table) {
      const empty = document.createElement('p');
      empty.textContent = 'Nenhum registro encontrado.';
      content.appendChild(empty);
      return content;
    }

    content.appendChild(this.buildTableContent(table));
    return content;
  }

  private buildComercialPdfContent(source: HTMLElement): HTMLElement {
    const wrapper = document.createElement('div');
    const clone = source.cloneNode(true) as HTMLElement;
    this.prepareClone(clone);

    const section = document.createElement('section');
    section.className = 'pdf-render-shell pdf-page-section';

    const content = document.createElement('div');
    const title = clone.querySelector('.comercial-header h2')?.textContent?.trim();
    const subtitle = clone.querySelector('.comercial-header p')?.textContent?.trim();
    if (title) {
      const heading = document.createElement('div');
      heading.className = 'pdf-section-heading';
      heading.innerHTML = `
        <p class="pdf-section-kicker">Comercial</p>
        <h2 class="pdf-section-title">${title}</h2>
        ${subtitle ? `<p>${subtitle}</p>` : ''}
      `;
      content.appendChild(heading);
    }

    const summaryGrid = document.createElement('div');
    summaryGrid.className = 'row g-3';
    clone.querySelectorAll('.summary-card').forEach((card) => {
      const label = card.querySelector('span')?.textContent?.trim();
      const value = card.querySelector('strong')?.textContent?.trim();
      if (!label || !value) {
        return;
      }

      const field = document.createElement('div');
      field.className = 'col-lg-4 col-md-6 col-12';
      field.innerHTML = `<label>${label}</label><div class="pdf-value-stack"><p>${value}</p></div>`;
      summaryGrid.appendChild(field);
    });
    if (summaryGrid.children.length) {
      content.appendChild(summaryGrid);
    }

    clone.querySelectorAll('.editor-card').forEach((card) => {
      const cardSection = document.createElement('div');
      const cardTitle = card.querySelector('h3')?.textContent?.trim();
      if (cardTitle) {
        const heading = document.createElement('div');
        heading.className = 'pdf-section-heading';
        heading.innerHTML = `<p class="pdf-section-kicker">${cardTitle}</p>`;
        cardSection.appendChild(heading);
      }

      const grid = document.createElement('div');
      grid.className = 'row g-3';
      card.querySelectorAll('.form-grid label').forEach((labelElement) => {
        const wrapperElement = labelElement.parentElement as HTMLElement | null;
        const label = labelElement.textContent?.trim();
        const value = wrapperElement?.querySelector('h6')?.textContent?.trim();
        if (!wrapperElement || !label || !value) {
          return;
        }

        const field = document.createElement('div');
        field.className = wrapperElement.classList.contains('full') ? 'col-12' : 'col-lg-4 col-md-6 col-12';
        field.innerHTML = `<label>${label}</label><div class="pdf-value-stack"><p>${value}</p></div>`;
        grid.appendChild(field);
      });

      if (grid.children.length) {
        cardSection.appendChild(grid);
      }

      card.querySelectorAll('.totals-panel').forEach((panel) => {
        const panelGrid = document.createElement('div');
        panelGrid.className = 'row g-3';
        panel.querySelectorAll('div').forEach((item) => {
          const label = item.querySelector('span')?.textContent?.trim();
          const value = item.querySelector('strong')?.textContent?.trim();
          if (!label || !value) {
            return;
          }
          const field = document.createElement('div');
          field.className = 'col-md-6 col-12';
          field.innerHTML = `<label>${label}</label><div class="pdf-value-stack"><p>${value}</p></div>`;
          panelGrid.appendChild(field);
        });
        if (panelGrid.children.length) {
          cardSection.appendChild(panelGrid);
        }
      });

      card.querySelectorAll('table').forEach((table) => {
        const cleanTable = table.cloneNode(true) as HTMLElement;
        cleanTable.querySelectorAll('button').forEach((button) => button.remove());
        cardSection.appendChild(cleanTable);
      });

      if (cardSection.children.length) {
        content.appendChild(cardSection);
      }
    });

    section.appendChild(content);
    wrapper.appendChild(section);
    return wrapper;
  }

  private resolveSemanticColumnClass(wrapper: HTMLElement): string {
    const columnClasses = Array.from(wrapper.classList).filter((className) => className.startsWith('col-'));
    return columnClasses.join(' ') || 'col-lg-4 col-md-6 col-12';
  }

  private addCanvasToPdf(pdf: jsPDF, canvas: HTMLCanvasElement, folhaUnica = false): void {
    const pageWidth = pdf.internal.pageSize.getWidth();
    const pageHeight = pdf.internal.pageSize.getHeight();
    const margin = 10;
    const pageBreakBottomGap = 14;
    const pageBreakTopGap = 12;
    const printableWidth = pageWidth - margin * 2;
    const imageHeight = (canvas.height * printableWidth) / canvas.width;
    const imageData = canvas.toDataURL('image/png');
    const usablePageHeight = pageHeight - margin - pageBreakBottomGap;
    const continuationTopInset = margin + pageBreakTopGap;

    if (folhaUnica) {
      const escala = Math.min(1, usablePageHeight / imageHeight);
      const largura = printableWidth * escala;
      pdf.addImage(imageData, 'PNG', (pageWidth - largura) / 2, margin, largura, imageHeight * escala, undefined, 'FAST');
      return;
    }

    let heightLeft = imageHeight;
    let position = margin;

    pdf.addImage(imageData, 'PNG', margin, position, printableWidth, imageHeight, undefined, 'FAST');
    this.maskPdfPageInsets(pdf, pageWidth, pageHeight, 0, pageBreakBottomGap);
    heightLeft -= usablePageHeight;

    while (heightLeft > 0) {
      position = heightLeft - imageHeight + continuationTopInset;
      pdf.addPage();
      pdf.addImage(imageData, 'PNG', margin, position, printableWidth, imageHeight, undefined, 'FAST');
      this.maskPdfPageInsets(pdf, pageWidth, pageHeight, continuationTopInset, pageBreakBottomGap);
      heightLeft -= usablePageHeight - pageBreakTopGap;
    }
  }

  private maskPdfPageInsets(
    pdf: jsPDF,
    pageWidth: number,
    pageHeight: number,
    topInset: number,
    bottomInset: number
  ): void {
    pdf.setFillColor(255, 255, 255);

    if (topInset > 0) {
      pdf.rect(0, 0, pageWidth, topInset, 'F');
    }

    if (bottomInset > 0) {
      pdf.rect(0, pageHeight - bottomInset, pageWidth, bottomInset, 'F');
    }
  }

  private prepareClone(clone: HTMLElement): void {
    this.normalizeFormFields(clone);
    this.normalizeNativeFields(clone);
    this.normalizeSummaryBlocks(clone);

    clone.querySelectorAll('.pdf-hide, .modal, #modal, button, select, input, textarea, .ql-toolbar, .btn-close')
      .forEach((element) => element.remove());

    clone.querySelectorAll('quill-editor').forEach((element) => {
      const quillHost = element as HTMLElement;
      const editorContent = quillHost.querySelector('.ql-editor');
      const replacement = document.createElement('div');
      replacement.className = 'details-richtext';
      replacement.innerHTML = editorContent?.innerHTML ?? '';
      quillHost.replaceWith(replacement);
    });

    clone.querySelectorAll('.details-richtext, .ql-editor').forEach((element) => {
      const richTextWrapper = (element as HTMLElement).closest('[class*="col-"]') as HTMLElement | null;
      if (richTextWrapper) {
        richTextWrapper.classList.add('pdf-full-row');
        const parentRow = richTextWrapper.parentElement;
        if (parentRow?.classList.contains('row')) {
          Array.from(parentRow.children).forEach((child) => {
            if (child !== richTextWrapper) {
              (child as HTMLElement).classList.add('pdf-expand-row');
            }
          });
        }
      }

      const framedContainer = (element as HTMLElement).closest('.border, .rounded, .overflow-hidden, [style*="height"]') as HTMLElement | null;
      if (framedContainer) {
        framedContainer.classList.add('pdf-rich-container');
        framedContainer.removeAttribute('style');
      }
    });

    clone.querySelectorAll('a').forEach((anchor) => {
      const replacement = document.createElement('span');
      replacement.textContent = anchor.textContent ?? '';
      anchor.replaceWith(replacement);
    });

    this.sanitizeCloneMarkup(clone);
  }

  private normalizeSummaryBlocks(clone: HTMLElement): void {
    clone.querySelectorAll('.summary-card').forEach((card) => {
      const label = card.querySelector('span')?.textContent?.trim() || '';
      const value = card.querySelector('strong, h6')?.textContent?.trim() || '';
      if (!label || !value) {
        return;
      }

      card.replaceWith(this.createStaticPdfField(label, value));
    });

    clone.querySelectorAll('.totals-panel > div').forEach((item) => {
      const label = item.querySelector('span')?.textContent?.trim() || '';
      const value = item.querySelector('strong, h6')?.textContent?.trim() || '';
      if (!label || !value) {
        return;
      }

      item.replaceWith(this.createStaticPdfField(label, value));
    });
  }

  private createStaticPdfField(label: string, value: string, rich = false): HTMLElement {
    const field = document.createElement('div');
    field.className = 'pdf-field-static';

    const labelElement = document.createElement('label');
    labelElement.textContent = label;
    field.appendChild(labelElement);

    if (rich) {
      const valueElement = document.createElement('div');
      valueElement.className = 'details-richtext';
      valueElement.textContent = value;
      field.appendChild(valueElement);
    } else {
      const valueElement = document.createElement('h6');
      valueElement.textContent = value;
      field.appendChild(valueElement);
    }

    return field;
  }

  private normalizeFormFields(clone: HTMLElement): void {
    clone.querySelectorAll('mat-form-field, .mat-mdc-form-field').forEach((field) => {
      const fieldElement = field as HTMLElement;
      const label = fieldElement.querySelector('mat-label, .mdc-floating-label, label')?.textContent?.trim() || '';
      const input = fieldElement.querySelector('input, textarea') as HTMLInputElement | HTMLTextAreaElement | null;
      const selectValue = fieldElement.querySelector('.mat-mdc-select-value-text, .mat-select-value-text')?.textContent?.trim() || '';
      const value = input?.value?.trim() || selectValue || fieldElement.querySelector('.mdc-text-field__input')?.textContent?.trim() || '-';

      const replacement = document.createElement('div');
      replacement.className = 'pdf-field-static';

      if (label) {
        const labelElement = document.createElement('label');
        labelElement.textContent = label;
        replacement.appendChild(labelElement);
      }

      const valueElement = document.createElement('h6');
      valueElement.textContent = value || '-';
      replacement.appendChild(valueElement);
      fieldElement.replaceWith(replacement);
    });
  }

  private normalizeNativeFields(clone: HTMLElement): void {
    clone.querySelectorAll('input, select, textarea').forEach((field) => {
      const fieldElement = field as HTMLInputElement | HTMLSelectElement | HTMLTextAreaElement;
      if (fieldElement.closest('mat-form-field, .mat-mdc-form-field, quill-editor')) {
        return;
      }

      const labelElement = this.resolveFieldLabel(fieldElement, clone);
      const value = this.resolveFieldValue(fieldElement);
      const replacement = document.createElement('div');
      replacement.className = 'pdf-field-static';

      if (labelElement?.textContent?.trim()) {
        const normalizedLabel = document.createElement('label');
        normalizedLabel.textContent = labelElement.textContent.trim();
        replacement.appendChild(normalizedLabel);
        labelElement.remove();
      }

      const valueElement = document.createElement('h6');
      valueElement.textContent = value || '-';
      replacement.appendChild(valueElement);
      fieldElement.replaceWith(replacement);
    });
  }

  private resolveFieldLabel(
    field: HTMLInputElement | HTMLSelectElement | HTMLTextAreaElement,
    root: HTMLElement
  ): HTMLLabelElement | null {
    const id = field.getAttribute('id');
    if (id) {
      const byFor = root.querySelector(`label[for="${id}"]`) as HTMLLabelElement | null;
      if (byFor) {
        return byFor;
      }
    }

    const previousLabel = field.previousElementSibling;
    if (previousLabel instanceof HTMLLabelElement) {
      return previousLabel;
    }

    return field.closest('label') as HTMLLabelElement | null;
  }

  private resolveFieldValue(field: HTMLInputElement | HTMLSelectElement | HTMLTextAreaElement): string {
    if (field instanceof HTMLSelectElement) {
      return field.selectedOptions[0]?.textContent?.trim() || field.value?.trim() || '-';
    }

    if (field instanceof HTMLInputElement && (field.type === 'checkbox' || field.type === 'radio')) {
      return field.checked ? 'Sim' : 'Não';
    }

    return field.value?.trim() || field.getAttribute('value')?.trim() || field.placeholder?.trim() || '-';
  }

  private createPdfHeader(logoBase64: string, title: string, generatedAt: string,
                          comercial?: DadosComerciaisPdf, empresa = ''): HTMLElement {
    const ordem = comercial?.ordem;
    const header = document.createElement('div');
    header.className = 'pdf-render-header';
    const brand = document.createElement('div');
    brand.className = 'pdf-render-brand';
    if (logoBase64) {
      const logo = document.createElement('img');
      logo.src = logoBase64;
      logo.alt = this.identidade().tituloPdf;
      brand.appendChild(logo);
    }
    const nome = document.createElement('strong');
    nome.textContent = this.identidade().tituloPdf;
    if (comercial) {
      header.classList.add('pdf-empresa-header', ordem ? 'pdf-os-header' : comercial.venda ? 'pdf-venda-header' : 'pdf-orcamento-header');
      const dadosEmpresa = document.createElement('div');
      dadosEmpresa.append(nome, document.createTextNode(empresa.trim()));
      brand.appendChild(dadosEmpresa);
      const atendimento = document.createElement('div');
      atendimento.className = 'pdf-os-atendimento';
      const numero = document.createElement('strong');
      numero.textContent = title;
      if (!ordem) {
        const data = document.createElement('time');
        data.textContent = comercial.venda ? this.formatarDataVenda(comercial.dataVenda) : generatedAt;
        atendimento.append(numero, data);
        header.append(brand, atendimento);
        return header;
      }
      const via = document.createElement('div');
      via.className = 'pdf-os-via';
      via.textContent = ordem.via === 'entrada' ? 'Entrada · Via do cliente'
        : ordem.via === 'saida' ? 'Laudo técnico' : 'Via do cliente';
      atendimento.append(numero, via);
      const linhas = [
        ['Responsável técnico', ordem.responsavel || 'Não definido'],
        ['Entrada', ordem.entrada || '—'],
        ['Saída', ordem.via === 'entrada' ? undefined : ordem.saida],
        ['Tipo de atendimento', ordem.tipo]
      ];
      for (const [rotulo, valor] of linhas) {
        if (!valor) continue;
        const linha = document.createElement('div');
        linha.textContent = rotulo + ': ' + valor;
        atendimento.appendChild(linha);
      }
      header.append(brand, atendimento);
      return header;
    }
    brand.appendChild(nome);
    const faixa = document.createElement('div');
    faixa.className = 'pdf-faixa';
    const titulo = document.createElement('h1');
    titulo.className = 'pdf-render-title';
    titulo.textContent = title;
    const data = document.createElement('time');
    data.textContent = generatedAt;
    faixa.append(titulo, data);
    header.append(brand, faixa);
    return header;
  }

  private formatarDataVenda(valor?: string): string {
    if (!valor) return 'Data da venda indisponível';
    // O LocalDateTime do servidor já representa a hora de São Paulo.
    const local = /^(\d{4})-(\d{2})-(\d{2})[T ](\d{2}:\d{2})(?::\d{2}(?:\.\d+)?)?$/.exec(valor);
    if (local) return `${local[3]}/${local[2]}/${local[1]}, ${local[4]}`;
    const instante = new Date(valor);
    if (Number.isNaN(instante.getTime())) return 'Data da venda indisponível';
    return new Intl.DateTimeFormat('pt-BR', {
      dateStyle: 'short', timeStyle: 'short', timeZone: 'America/Sao_Paulo'
    }).format(instante);
  }

  private createPeriodPdfHeader(section: HTMLElement, logoBase64: string, generatedAt: string): HTMLElement {
    const header = this.createPdfHeader(logoBase64, 'Relatório do período', generatedAt);
    const dados = section.dataset;
    const cliente = document.createElement('div');
    cliente.className = 'pdf-period-identificacao';
    cliente.textContent = [dados['periodClientName'], dados['periodClientCode'] && 'Código ' + dados['periodClientCode'],
      dados['periodDocumentLabel'] + ': ' + dados['periodDocument'], dados['periodInterval']].filter(Boolean).join(' · ');
    header.appendChild(cliente);
    return header;
  }

  private sanitizeCloneMarkup(clone: HTMLElement): void {
    const allowedClasses = [
      /^row$/,
      /^col-/,
      /^g-\d+$/,
      /^gx-\d+$/,
      /^gy-\d+$/,
      /^mt-/,
      /^mb-/,
      /^ms-/,
      /^me-/,
      /^mx-/,
      /^my-/,
      /^pt-/,
      /^pb-/,
      /^ps-/,
      /^pe-/,
      /^px-/,
      /^py-/,
      /^w-100$/,
      /^h-100$/,
      /^overflow-hidden$/,
      /^table$/,
      /^table-/,
      /^pdf-/,
      /^details-richtext$/,
      /^ql-/,
      /^show$/,
      /^active$/
    ];

    [clone, ...Array.from(clone.querySelectorAll('*'))].forEach((element) => {
      Array.from(element.getAttributeNames())
        .filter((name) => name.startsWith('_ngcontent-') || name.startsWith('_nghost-'))
        .forEach((name) => element.removeAttribute(name));

      const filteredClasses = Array.from(element.classList)
        .filter((className) => allowedClasses.some((pattern) => pattern.test(className)))
        .join(' ');

      if (filteredClasses) {
        element.setAttribute('class', filteredClasses);
      } else {
        element.removeAttribute('class');
      }

      const isHeaderElement = element.classList.contains('pdf-render-header') || element.classList.contains('pdf-render-brand');
      if (!isHeaderElement) {
        element.removeAttribute('style');
      }
    });
  }

  private normalizeColorsForCanvas(root: HTMLElement): void {
    const elements = [root, ...Array.from(root.querySelectorAll('*'))] as HTMLElement[];

    elements.forEach((element) => {
      const computed = window.getComputedStyle(element);

      this.applySafeColor(element, 'color', computed.color);
      this.applySafeColor(element, 'background-color', computed.backgroundColor);
      this.applySafeColor(element, 'border-top-color', computed.borderTopColor);
      this.applySafeColor(element, 'border-right-color', computed.borderRightColor);
      this.applySafeColor(element, 'border-bottom-color', computed.borderBottomColor);
      this.applySafeColor(element, 'border-left-color', computed.borderLeftColor);
      this.applySafeColor(element, 'outline-color', computed.outlineColor);
      this.applySafeColor(element, 'text-decoration-color', computed.textDecorationColor);

      if (computed.boxShadow && computed.boxShadow !== 'none' && computed.boxShadow.includes('oklch')) {
        element.style.boxShadow = 'none';
      }
    });
  }

  private applySafeColor(element: HTMLElement, property: string, value: string): void {
    const safeColor = this.toCanvasSafeColor(value);
    if (safeColor) {
      element.style.setProperty(property, safeColor);
    }
  }

  private toCanvasSafeColor(value: string): string {
    if (!value || value === 'initial' || value === 'inherit' || value === 'unset') {
      return '';
    }

    if (!value.includes('oklch')) {
      return value;
    }

    const probe = document.createElement('span');
    probe.style.position = 'fixed';
    probe.style.left = '-10000px';
    probe.style.top = '0';
    probe.style.color = value;
    document.body.appendChild(probe);

    const resolved = window.getComputedStyle(probe).color;
    probe.remove();

    return resolved && !resolved.includes('oklch') ? resolved : '#000000';
  }

  private applyRenderStyles(host: HTMLElement): void {
    // A página é ajustada à largura do A4: quanto menor a largura, maior a fonte impressa.
    const largura = host.querySelector('.pdf-period-report-page') ? 960 : 820;
    const alturaPagina = Math.round((largura - 64) * 1.4);
    Object.assign(host.style, {
      position: 'fixed',
      left: '-10000px',
      top: '0',
      width: largura + 'px',
      background: '#ffffff',
      zIndex: '-1',
      padding: '32px'
    });

    const style = document.createElement('style');
    style.textContent = `
      /* O html2canvas mede a linha de base com uma imagem de 1 px.
         O reset do Tailwind a coloca em outra linha e desloca o texto. */
      body > div[style*="visibility: hidden"] > img[width="1"][height="1"] {
        display: inline;
      }

      .pdf-render-shell {
        background: #ffffff;
        color: #111827;
        font-family: Arial, sans-serif;
        padding: 2px;
        --regua: 1px solid #b9bec4;
        box-sizing: border-box;
      }

      .pdf-page-section {
        width: 100%;
        min-height: ${alturaPagina}px;
      }

      .pdf-page-section + .pdf-page-section {
        margin-top: 24px;
      }

      .pdf-render-header {
        margin-bottom: 10px;
        color: #14181e;
      }
      .pdf-render-brand {
        display: flex;
        align-items: center;
        gap: 12px;
        padding: 7px 10px;
        border: var(--regua);
        font-size: 19px;
        text-transform: uppercase;
      }
      .pdf-render-brand strong { font-weight: 700; overflow-wrap: anywhere; }
      .pdf-render-brand img { width: 62px; height: 62px; object-fit: contain; }
      .pdf-faixa {
        display: grid;
        grid-template-columns: 1fr minmax(0, 4fr) 1fr;
        align-items: center;
        background: #e7e8ea;
        border: var(--regua);
        padding: 5px 7px;
        margin-top: 9px;
      }
      .pdf-render-title {
        grid-column: 2;
        font: bold 16px/1.2 Arial, sans-serif;
        text-align: center;
        text-transform: uppercase;
        overflow-wrap: anywhere;
        margin: 0;
      }
      .pdf-faixa time { font-size: 12px; text-align: right; font-weight: bold; }
      .pdf-period-identificacao { padding: 6px; border: var(--regua); font-size: 14px; }
      .pdf-section-heading { margin: 10px 0 0; }
      .pdf-render-shell .pdf-section-kicker {
        background: #e7e8ea;
        border: var(--regua);
        padding: 4px 6px;
        margin: 0;
        color: #101418;
        font: bold 12px/1.2 Arial, sans-serif;
        text-transform: uppercase;
      }
      .pdf-render-shell .pdf-texto-final {
        color: #111;
        font: 12px/1.35 Arial, sans-serif;
        white-space: pre-wrap;
        overflow-wrap: anywhere;
      }
      .pdf-assinaturas {
        display: flex;
        gap: 60px;
        margin-top: 14px;
        padding: 50px 18px 17px;
        border: 1px solid #222;
      }
      .pdf-assinaturas.pdf-assinatura-unica {
        display: block;
        margin: 0;
        padding: 0;
        border: 0;
      }
      .pdf-assinatura-unica > div { padding-top: 12px; }
      .pdf-assinatura-unica > span {
        display: block;
        width: 50%;
        margin: 40px auto 0;
      }
      .pdf-assinaturas span {
        flex: 1;
        text-align: center;
        border-top: 1px solid #222;
        font-size: 12px;
        padding-top: 4px;
      }
      .pdf-dados-cliente {
        display: grid;
        grid-template-columns: repeat(12, minmax(0, 1fr));
      }
      .pdf-dados-cliente .pdf-field-static {
        min-width: 0;
        overflow-wrap: anywhere;
      }

      .pdf-section-title {
        margin: 6px 0 0;
        color: #111827;
        font-size: 20px;
        font-weight: 800;
      }

      .pdf-render-content .row {
        display: flex !important;
        flex-wrap: wrap !important;
        margin-left: -10px !important;
        margin-right: -10px !important;
      }

      .pdf-render-content .row > * {
        box-sizing: border-box !important;
        padding-left: 10px !important;
        padding-right: 10px !important;
      }

      .pdf-render-content .row.g-4 > *,
      .pdf-render-content .row.gx-4 > * {
        padding-left: 10px !important;
        padding-right: 10px !important;
      }

      .pdf-render-content .row.g-4 > *,
      .pdf-render-content .row.gy-4 > * {
        margin-bottom: 20px !important;
      }

      .pdf-render-content .col-12 {
        width: 100% !important;
        flex: 0 0 100% !important;
        max-width: 100% !important;
      }

      .pdf-render-content .col-sm-6,
      .pdf-render-content .col-md-6 {
        width: 50% !important;
        flex: 0 0 50% !important;
      }

      .pdf-render-content .col-md-4,
      .pdf-render-content .col-lg-4 {
        width: 33.333333% !important;
        flex: 0 0 33.333333% !important;
      }

      .pdf-render-content .col-lg-3 {
        width: 25% !important;
        flex: 0 0 25% !important;
      }

      .pdf-render-content .col-xl-8 {
        width: 66.666667% !important;
        flex: 0 0 66.666667% !important;
      }

      .pdf-render-content .col-xl-4 {
        width: 33.333333% !important;
        flex: 0 0 33.333333% !important;
      }

      .pdf-render-content .pdf-full-row {
        width: 100% !important;
        flex: 0 0 100% !important;
        max-width: 100% !important;
        order: 99 !important;
        margin-top: 12px;
      }

      .pdf-render-content .pdf-expand-row {
        width: 100% !important;
        flex: 0 0 100% !important;
        max-width: 100% !important;
      }

      .pdf-render-content .pdf-full-row .border,
      .pdf-render-content .pdf-full-row.border {
        border: none !important;
        box-shadow: none !important;
      }

      .pdf-render-content .pdf-full-row .rounded,
      .pdf-render-content .pdf-full-row.rounded,
      .pdf-render-content .pdf-full-row .overflow-hidden {
        border-radius: 0 !important;
        overflow: visible !important;
      }

      .pdf-render-content .pdf-rich-container {
        border: none !important;
        border-radius: 0 !important;
        overflow: visible !important;
        height: auto !important;
        max-height: none !important;
        min-height: 0 !important;
        padding: 0 !important;
        margin-bottom: 0 !important;
        box-shadow: none !important;
        background: transparent !important;
      }

      .pdf-render-content [class*="col-"] > .border,
      .pdf-render-content [class*="col-"] > .rounded,
      .pdf-render-content [class*="col-"] > .card,
      .pdf-render-content [class*="col-"] > .details-section,
      .pdf-render-content [class*="col-"] > .details-panel {
        padding: 14px 16px !important;
        border: none !important;
        border-radius: 0 !important;
        background: transparent !important;
        box-shadow: none !important;
      }

      .pdf-render-content label {
        display: block;
        margin-top: 18px;
        margin-bottom: 6px;
        color: #111827 !important;
        font-size: 11px;
        font-weight: 700 !important;
        text-transform: uppercase;
        letter-spacing: 0.12em;
      }

      .pdf-render-content .pdf-dados-cliente label {
        letter-spacing: 0.03em;
        white-space: nowrap;
      }

      .pdf-render-content .pdf-period-report-page label {
        font-size: 13px;
        line-height: 1.35;
      }

      .pdf-render-content .pdf-period-report-page p {
        font-size: 17px;
        line-height: 1.55;
      }

      .pdf-render-content .pdf-period-report-page .pdf-section-title {
        font-size: 24px;
        line-height: 1.3;
      }

      .pdf-render-content .pdf-executive-title {
        margin: 28px 0 18px;
        padding-bottom: 10px;
        border-bottom: 1px solid #e5e7eb;
      }

      .pdf-render-content .pdf-executive-kpi-grid {
        display: grid;
        grid-template-columns: repeat(4, minmax(0, 1fr));
        gap: 14px;
      }

      .pdf-render-content .pdf-executive-kpi {
        position: relative;
        overflow: hidden;
        padding: 15px 16px;
        border: 1px solid #e5e7eb;
        border-radius: 14px;
        background: #f7f8f9;
      }

      .pdf-render-content .pdf-executive-kpi::before {
        content: '';
        position: absolute;
        inset: 0 auto 0 0;
        width: 4px;
        background: #c19a2e;
      }

      .pdf-render-content .pdf-executive-kpi label {
        margin: 0;
        color: #8a9099 !important;
        font-size: 10px;
      }

      .pdf-render-content .pdf-executive-kpi p {
        margin: 10px 0 0;
        color: #16202e !important;
        font-size: 30px;
        font-weight: 800;
        line-height: 1;
      }

      .pdf-render-content .pdf-executive-value-band {
        display: flex;
        align-items: center;
        justify-content: space-between;
        gap: 24px;
        margin-top: 16px;
        padding: 21px 25px;
        border-radius: 14px;
        background: #16202e;
      }

      .pdf-render-content .pdf-executive-value-band span {
        color: #9fb0c4 !important;
        font-size: 12px;
        font-weight: 700;
        letter-spacing: 0.1em;
        text-transform: uppercase;
      }

      .pdf-render-content .pdf-executive-value-band strong {
        color: #d8ad33 !important;
        font-size: 27px;
        font-weight: 800;
      }

      .pdf-render-content .pdf-executive-panels {
        display: grid;
        grid-template-columns: repeat(2, minmax(0, 1fr));
        gap: 16px;
        margin-top: 16px;
      }

      .pdf-render-content .pdf-executive-panels > :only-child {
        grid-column: 1 / -1;
      }

      .pdf-render-content .pdf-executive-panel {
        padding: 18px 20px;
        border: 1px solid #e5e7eb;
        border-radius: 14px;
        background: #f7f8f9;
      }

      .pdf-render-content .pdf-executive-panel h3 {
        margin: 0 0 15px;
        color: #16202e !important;
        font-size: 12px;
        font-weight: 700;
        letter-spacing: 0.08em;
        text-transform: uppercase;
      }

      .pdf-render-content .pdf-executive-bar-row {
        display: grid;
        grid-template-columns: minmax(100px, 1.2fr) minmax(80px, 1fr) 42px;
        align-items: center;
        gap: 10px;
        margin-bottom: 12px;
      }

      .pdf-render-content .pdf-executive-bar-row:last-child {
        margin-bottom: 0;
      }

      .pdf-render-content .pdf-executive-bar-label,
      .pdf-render-content .pdf-executive-bar-percentage {
        color: #1e2733 !important;
        font-size: 12px;
      }

      .pdf-render-content .pdf-executive-bar-percentage {
        color: #8a9099 !important;
        text-align: right;
      }

      .pdf-render-content .pdf-executive-bar-track {
        height: 9px;
        overflow: hidden;
        border-radius: 6px;
        background: #e6e8eb;
      }

      .pdf-render-content .pdf-executive-bar-fill {
        height: 100%;
        border-radius: 6px;
        background: #16202e;
      }

      .pdf-render-content .pdf-period-fields-grid {
        display: grid;
        grid-template-columns: repeat(3, minmax(0, 1fr));
        column-gap: 26px;
        row-gap: 8px;
        margin-bottom: 22px;
      }

      .pdf-render-content .pdf-period-fields-grid > div {
        min-width: 0;
      }

      .pdf-render-content .pdf-period-fields-grid label {
        margin-top: 10px;
      }

      .pdf-render-content .pdf-period-fields-grid p {
        margin: 0;
        overflow-wrap: anywhere;
      }

      .pdf-render-content .pdf-period-description-box {
        margin: 18px 0 24px;
        padding: 18px 20px;
        border: 2px solid #0067c4;
        border-radius: 14px;
        background: #fffaf0;
      }

      .pdf-render-content .pdf-period-description-box label {
        margin-top: 0;
        color: #8a5d00 !important;
      }

      .pdf-render-content [class*="col-"]:first-child > label,
      .pdf-render-content .row > [class*="col-"]:nth-child(-n+3) > label,
      .pdf-render-content .pdf-full-row > label {
        margin-top: 0;
      }

      .pdf-render-content h6,
      .pdf-render-content p,
      .pdf-render-content div,
      .pdf-render-content span {
        color: #4b5563;
      }

      .pdf-render-content h1,
      .pdf-render-content h2,
      .pdf-render-content h3,
      .pdf-render-content h4,
      .pdf-render-content h5,
      .pdf-render-content strong {
        color: #111827 !important;
      }

      .pdf-render-content h6 {
        margin: 0;
        font-size: 15px;
        font-weight: 400;
        min-height: 0 !important;
        padding: 0 !important;
        border: none !important;
        border-radius: 0 !important;
        background: transparent !important;
        box-shadow: none !important;
      }

      .pdf-render-content strong {
        font-weight: 400 !important;
      }

      .pdf-render-content .pdf-value-stack p {
        margin: 0 0 6px;
        color: #111827 !important;
        font-size: 15px;
        font-weight: 400;
        line-height: 1.45;
      }

      .pdf-render-content .pdf-value-stack p:last-child {
        margin-bottom: 0;
      }

      .pdf-render-content .details-infra-shell,
      .pdf-render-content .details-table-shell,
      .pdf-render-content .details-divider,
      .pdf-render-content .pdf-field-static,
      .pdf-render-content .pdf-table-content,
      .pdf-render-content .pdf-table-row,
      .pdf-render-content .pdf-table-field {
        border: none !important;
        border-radius: 0 !important;
        background: transparent !important;
        box-shadow: none !important;
      }

      .pdf-render-content .pdf-table-content {
        display: flex;
        flex-direction: column;
        gap: 18px;
        margin-top: 12px;
      }

      .pdf-render-content .pdf-table-row {
        display: flex;
        flex-wrap: wrap;
        gap: 10px 14px;
        padding-top: 14px;
        border-top: 1px solid #e5e7eb;
      }

      .pdf-render-content .pdf-table-row:first-child {
        padding-top: 0;
        border-top: none;
      }

      .pdf-render-content .pdf-table-field {
        min-width: 0;
        flex: 1 1 calc(20% - 14px);
        max-width: calc(20% - 14px);
      }

      .pdf-render-content .pdf-table-field p {
        margin: 0;
        color: #111827 !important;
        font-size: 13px;
        font-weight: 400;
        line-height: 1.45;
      }

      .pdf-render-content .pdf-table-field label {
        margin-top: 0;
        margin-bottom: 4px;
        font-size: 10px;
        letter-spacing: 0.08em;
      }

      .pdf-render-content .pdf-commercial-items {
        display: flex;
        flex-direction: column;
        gap: 12px;
        margin-top: 10px;
        margin-bottom: 10px;
      }

      .pdf-render-content .pdf-commercial-item-row {
        display: grid;
        grid-template-columns: minmax(0, 1fr) 15% 11% 16%;
        gap: 10px 14px;
        padding-top: 12px;
      }

      .pdf-render-content .pdf-commercial-item-row:first-child {
        padding-top: 0;
        border-top: none;
      }

      .pdf-render-content .pdf-commercial-item-row-compact {
        padding-top: 8px;
      }

      .pdf-render-content .pdf-commercial-item-field:not(:first-child),
      .pdf-render-content .pdf-pagamentos :is(td, th):not(:first-child) {
        text-align: right;
      }

      .pdf-render-content .pdf-formas-pagamento {
        width: 65%;
        margin-top: 24px;
      }

      .pdf-render-content .pdf-pagamentos {
        border-collapse: collapse;
        font-size: 13px;
        color: #111827;
      }

      .pdf-render-content .pdf-pagamentos tfoot td {
        padding: 10px 12px;
        font-weight: 700;
        background: #f3f4f6;
      }

      .pdf-render-content .pdf-pagamentos th {
        font-size: 11px;
        text-transform: uppercase;
        text-align: left;
      }

      .pdf-render-content .pdf-pagamentos :is(td, th) {
        padding: 6px 0;
        border-bottom: 1px solid #e5e7eb;
      }

      .pdf-render-content .pdf-commercial-item-field {
        min-width: 0;
      }

      .pdf-render-content hr {
        margin: 16px 0;
        border: 0;
        border-top: 1px solid #e5e7eb;
      }

      .pdf-render-content table {
        width: 100% !important;
        border-collapse: separate !important;
        border-spacing: 0 !important;
        overflow: hidden;
        border: 1px solid #e5e7eb;
        border-radius: 16px;
      }

      .pdf-render-content thead th {
        padding: 10px 12px !important;
        background: #f3f4f6 !important;
        color: #111827 !important;
        font-size: 11px;
        font-weight: 800;
        text-transform: uppercase;
        letter-spacing: 0.08em;
      }

      .pdf-render-content tbody td {
        padding: 10px 12px !important;
        color: #374151 !important;
        border-top: 1px solid #e5e7eb !important;
        background: #ffffff !important;
      }

      .pdf-render-content tbody tr:nth-child(even) td {
        background: #fafafa !important;
      }

      .pdf-render-content .details-richtext,
      .pdf-render-content .ql-editor {
        border: none !important;
        border-radius: 0 !important;
        padding: 0 !important;
        background: transparent !important;
        overflow: visible !important;
        max-height: none !important;
        height: auto !important;
        line-height: 1.6;
        white-space: normal;
        word-break: break-word;
      }

      .pdf-render-content .details-richtext *,
      .pdf-render-content .ql-editor * {
        overflow: visible !important;
        max-height: none !important;
        height: auto !important;
      }

      .pdf-render-content .details-richtext strong,
      .pdf-render-content .details-richtext b {
        font-weight: 700;
      }

      .pdf-render-content .details-richtext p,
      .pdf-render-content .details-richtext ul,
      .pdf-render-content .details-richtext ol,
      .pdf-render-content .details-richtext blockquote,
      .pdf-render-content .details-richtext pre,
      .pdf-render-content .ql-editor p,
      .pdf-render-content .ql-editor ul,
      .pdf-render-content .ql-editor ol,
      .pdf-render-content .ql-editor blockquote,
      .pdf-render-content .ql-editor pre {
        margin: 0 0 12px;
      }

      .pdf-render-content .details-richtext ul,
      .pdf-render-content .details-richtext ol,
      .pdf-render-content .ql-editor ul,
      .pdf-render-content .ql-editor ol {
        padding-left: 24px;
      }

      .pdf-render-content .details-richtext ul,
      .pdf-render-content .ql-editor ul {
        list-style: disc;
      }

      .pdf-render-content .details-richtext ol,
      .pdf-render-content .ql-editor ol {
        list-style: decimal;
      }

      .pdf-render-content .details-richtext blockquote,
      .pdf-render-content .ql-editor blockquote {
        margin-left: 0;
        border-left: 4px solid #0067c4;
        padding-left: 12px;
        color: #475569;
      }

      .pdf-render-content .details-richtext pre,
      .pdf-render-content .ql-editor pre {
        padding: 12px 16px;
        border-radius: 12px;
        background: #f8fafc !important;
        white-space: pre-wrap;
      }

      .pdf-render-content .ql-align-center {
        text-align: center;
      }

      .pdf-render-content .ql-align-right {
        text-align: right;
      }

      .pdf-render-content .ql-align-justify {
        text-align: justify;
      }

      .pdf-render-content .ql-indent-1 {
        padding-left: 3em;
      }

      .pdf-render-content .ql-indent-2 {
        padding-left: 6em;
      }

      .pdf-render-content .ql-indent-3 {
        padding-left: 9em;
      }

      .pdf-render-content .ql-size-small {
        font-size: 0.75em;
      }

      .pdf-render-content .ql-size-large {
        font-size: 1.5em;
      }

      .pdf-render-content .ql-size-huge {
        font-size: 2.5em;
      }

      .pdf-render-content .ql-font-monospace {
        font-family: monospace;
      }

      .pdf-render-content .pdf-section-heading > .row {
        margin: 0 !important;
        --bs-gutter-y: 0;
      }
      .pdf-render-content .pdf-section-heading > .row > div {
        width: auto !important;
        flex: 1 1 30% !important;
        min-width: 0;
        padding: 0 !important;
        margin: 0 !important;
      }
      .pdf-render-content .pdf-section-heading > .row > .pdf-full-row { flex-basis: 100% !important; }
      .pdf-render-content .pdf-section-heading .pdf-field-static,
      .pdf-render-content .pdf-section-heading > .details-richtext {
        border: 1px solid #c9cdd1 !important;
        padding: 5px 6px !important;
        margin: 0;
        height: 100%;
        overflow-wrap: anywhere;
      }
      .pdf-render-content .pdf-section-heading > .details-richtext { height: auto; }
      .pdf-render-content .pdf-section-heading :is(h6, .details-richtext, .details-richtext p) {
        color: #16191c;
        font-size: 12px !important;
        line-height: 1.35 !important;
        margin: 0;
      }
      .pdf-render-content .pdf-section-heading label {
        font: bold 11px/1.3 Arial, sans-serif;
        letter-spacing: 0;
        text-transform: none;
        margin: 0 0 2px;
      }
      .pdf-render-content .pdf-section-heading .pdf-commercial-items {
        gap: 0;
        margin: 0;
        border: 1px solid #c9cdd1;
        border-top: 0;
      }
      .pdf-render-content .pdf-section-heading .pdf-commercial-item-field {
        padding: 2px 6px;
        overflow-wrap: anywhere;
      }
      .pdf-render-content .pdf-section-heading .pdf-commercial-item-row {
        padding: 0;
        gap: 0;
        border: 0;
      }


      .pdf-render-host .pdf-empresa-header {
        display: grid;
        grid-template-columns: repeat(2, minmax(0, 1fr));
        align-items: center;
        border: var(--regua);
        padding: 7px;
      }
      .pdf-empresa-header .pdf-render-brand, .pdf-os-atendimento {
        min-width: 0;
        font: 11px/1.35 Arial, sans-serif;
        overflow-wrap: anywhere;
        text-transform: none;
        padding: 0 6px;
        border: 0;
      }
      .pdf-empresa-header .pdf-render-brand div { white-space: pre-wrap; min-width: 0; }
      .pdf-empresa-header .pdf-render-brand img { flex: none; }
      .pdf-os-atendimento { text-align: right; }
      .pdf-empresa-header strong { display: block; font-size: 14px; text-transform: uppercase; }
      .pdf-os .pdf-render-content .pdf-section-heading :is(h6, .details-richtext, .details-richtext *, .pdf-section-kicker),
      .pdf-os .pdf-render-shell :is(.pdf-texto-final, .pdf-assinaturas span) {
        font-size: 11px !important;
        line-height: 1.3 !important;
      }
      .pdf-os .pdf-render-content .pdf-section-heading label { font-size: 10px; }
      .pdf-render-content .nav,
      .pdf-render-content .nav-tabs,
      .pdf-render-content .pdf-hide,
      .pdf-render-content button,
      .pdf-render-content select,
      .pdf-render-content input,
      .pdf-render-content textarea,
      .pdf-render-content .ql-toolbar,
      .pdf-render-content .modal,
      .pdf-render-content #modal {
        display: none !important;
      }
    `;

    host.appendChild(style);
  }

  private async imageToBase64(url: string): Promise<string> {
    const response = await fetch(url);
    const blob = await response.blob();

    return new Promise((resolve, reject) => {
      const reader = new FileReader();
      reader.onloadend = () => resolve(reader.result as string);
      reader.onerror = reject;
      reader.readAsDataURL(blob);
    });
  }

  private nomeArquivoComercial(dados: DadosComerciaisPdf): string {
    const tipo = dados.ordem ? 'Ordem de Serviço' : dados.venda ? 'Venda' : 'Orçamento';
    return dados.codigo ? tipo + ' ' + formatarCodigo(dados.codigo) : tipo;
  }

  private toSafeFileName(value: string): string {
    return value
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .replace(/[<>:"/\\|?*]+/g, '')
      .trim()
      .replace(/\s+/g, '-')
      .toLowerCase();
  }
}
