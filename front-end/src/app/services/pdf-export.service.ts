import { Injectable } from '@angular/core';
import html2canvas from 'html2canvas';
import jsPDF from 'jspdf';

@Injectable({
  providedIn: 'root'
})
export class PdfExportService {
  public async exportElementToPdf(source: HTMLElement | null, title: string): Promise<void> {
    if (!source) {
      return;
    }

    const renderHost = await this.buildRenderHost(source);

    try {
      const canvas = await html2canvas(renderHost, {
        backgroundColor: '#ffffff',
        scale: 2,
        useCORS: true,
        logging: false
      });

      const pdf = new jsPDF('p', 'mm', 'a4');
      const pageWidth = pdf.internal.pageSize.getWidth();
      const pageHeight = pdf.internal.pageSize.getHeight();
      const margin = 10;
      const printableWidth = pageWidth - margin * 2;
      const printableHeight = pageHeight - margin * 2;
      const imageHeight = (canvas.height * printableWidth) / canvas.width;
      const imageData = canvas.toDataURL('image/png');

      let heightLeft = imageHeight;
      let position = margin;

      pdf.addImage(imageData, 'PNG', margin, position, printableWidth, imageHeight, undefined, 'FAST');
      heightLeft -= printableHeight;

      while (heightLeft > 0) {
        position = margin - (imageHeight - heightLeft);
        pdf.addPage();
        pdf.addImage(imageData, 'PNG', margin, position, printableWidth, imageHeight, undefined, 'FAST');
        heightLeft -= printableHeight;
      }

      pdf.save(`${this.toSafeFileName(title)}.pdf`);
    } finally {
      renderHost.remove();
    }
  }

  private async buildRenderHost(source: HTMLElement): Promise<HTMLElement> {
    const activePane = source.querySelector('.tab-pane.show.active, .tab-pane.active') as HTMLElement | null;
    const clone = (activePane ?? source).cloneNode(true) as HTMLElement;
    const host = document.createElement('div');
    const logoUrl = new URL('/icon.png', window.location.origin).href;
    const logoBase64 = await this.imageToBase64(logoUrl);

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

    host.className = 'pdf-render-host';
    host.innerHTML = `
      <div class="pdf-render-shell">
        <div class="pdf-render-brand">
          <img src="${logoBase64}" alt="Logo">
        </div>
        <div class="pdf-render-content"></div>
      </div>
    `;

    host.querySelector('.pdf-render-content')?.appendChild(clone);
    document.body.appendChild(host);
    this.applyRenderStyles(host);
    return host;
  }

  private applyRenderStyles(host: HTMLElement): void {
    Object.assign(host.style, {
      position: 'fixed',
      left: '-10000px',
      top: '0',
      width: '1120px',
      background: '#ffffff',
      zIndex: '-1',
      padding: '32px'
    });

    const style = document.createElement('style');
    style.textContent = `
      .pdf-render-shell {
        background: #ffffff;
        color: #212529;
        font-family: Arial, sans-serif;
      }

      .pdf-render-brand {
        display: flex;
        justify-content: flex-end;
        margin-bottom: 24px;
      }

      .pdf-render-brand img {
        max-width: 180px;
        max-height: 72px;
        object-fit: contain;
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

      .pdf-render-content label {
        display: block;
        margin-bottom: 4px;
        color: #212529 !important;
        font-size: 12px;
        font-weight: 700;
        text-transform: uppercase;
      }

      .pdf-render-content h6,
      .pdf-render-content p,
      .pdf-render-content div,
      .pdf-render-content span {
        color: rgba(33, 37, 41, 0.65);
      }

      .pdf-render-content hr {
        margin: 16px 0;
        border: 0;
        border-top: 1px solid #e5e7eb;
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
        border-left: 4px solid #d99e04;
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
