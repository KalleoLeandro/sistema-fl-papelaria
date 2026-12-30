export class PreferenciaPaginacao {
  readonly opcoes = [10, 25, 50];

  constructor(private readonly tela: string, private readonly padrao = 10) {}

  private get chave(): string {
    return 'fl:itens-por-pagina:' + JSON.stringify([sessionStorage.getItem('userName'), this.tela]);
  }

  ler(limiteUrl?: string | null): number {
    const limite = Number(limiteUrl);
    if (this.opcoes.includes(limite)) return limite;
    try {
      const salvo = Number(localStorage.getItem(this.chave));
      return this.opcoes.includes(salvo) ? salvo : this.padrao;
    } catch {
      return this.padrao;
    }
  }

  salvar(limite: number): void {
    if (!this.opcoes.includes(limite)) return;
    try {
      localStorage.setItem(this.chave, String(limite));
    } catch {
      // A paginação continua funcionando mesmo com armazenamento bloqueado.
    }
  }
}
