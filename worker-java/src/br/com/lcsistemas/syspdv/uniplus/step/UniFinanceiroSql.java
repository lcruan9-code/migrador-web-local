package br.com.lcsistemas.syspdv.uniplus.step;

/**
 * O modelo financeiro do UNIPLUS — e ele é <b>documentado pelo próprio banco</b>.
 *
 * <p>Não existe script do setor para receber nem para pagar: nenhum dos 4 arquivos da pasta toca
 * no financeiro. O mapeamento abaixo saiu da estrutura, e o que o sustenta não é dedução por nome
 * de coluna — são os <b>comentários do catálogo</b> ({@code pg_description}), que o UNIPLUS grava
 * no próprio schema (lidos em 26/11/2026):
 *
 * <ul>
 *   <li>{@code financeiro.tipo} &rarr; <b>"P=Pagar; R=Receber"</b></li>
 *   <li>{@code financeiro.status} &rarr; <b>"A=Aberto; Q=Quitado; E=Excluído"</b></li>
 *   <li>{@code financeiro.saldo} &rarr; <b>"saldo restante para quitação"</b></li>
 *   <li>{@code financeiro.juros} / {@code multa} &rarr; <b>percentuais</b>, não valor realizado —
 *       por isso não viram dinheiro no LC (o realizado moraria em {@code financeirolancamento},
 *       que está vazio)</li>
 *   <li>{@code financeiro.tipoorigem} &rarr; "0 Manual, 1 PDV, 2 Faturamento, 3 Compra,
 *       4 Devolução, 5 Negociação"</li>
 *   <li>{@code tipodocumentofinanceiro.acao} &rarr; <b>"0=ContaCorrente; 2=Receber; 3=Pagar;
 *       10=Cheques; 11=Cheques Terc"</b></li>
 * </ul>
 *
 * <p><b>O {@code acao} é o que separa dívida de cliente de recebível de cartão.</b> Na base de
 * referência os 9.963 títulos em aberto (R$ 308.570,38) são <b>todos</b> de cartão: tipo de
 * documento 98 e 99, cujo {@code acao} é <b>20</b> — que não é nem Receber (2) nem Pagar (3). As
 * "entidades" devedoras são a CIELO e a CEF MATRIZ, a operadora e o banco. Filtrar por
 * {@code acao = 2} deixa esses 9.963 de fora <b>pela estrutura</b>, não por uma lista de nomes de
 * empresa que o próximo cliente não teria.
 *
 * <p><b>Sem FK e sem CHECK.</b> O banco não tem uma única {@code FOREIGN KEY} nem {@code CHECK} em
 * {@code financeiro}: {@code idorigem}, {@code identidade} e {@code idtipodocumentofinanceiro}
 * ligam por convenção de nome. Então nada garante no banco que {@code tipo} só tenha 'R' e 'P' —
 * o filtro tem de ser explícito, como está aqui.
 */
final class UniFinanceiroSql {

    private UniFinanceiroSql() { }

    /** {@code tipodocumentofinanceiro.acao} = 2: o que o UNIPLUS chama de "Receber". */
    static final int ACAO_RECEBER = 2;
    /** {@code tipodocumentofinanceiro.acao} = 3: o que o UNIPLUS chama de "Pagar". */
    static final int ACAO_PAGAR = 3;

    /**
     * Os títulos em aberto de um lado do financeiro.
     *
     * @param tipo {@code 'R'} ou {@code 'P'}
     * @param acao {@link #ACAO_RECEBER} ou {@link #ACAO_PAGAR}
     */
    static String emAberto(char tipo, int acao) {
        return "SELECT f.id, f.identidade, f.documento, f.parcela, f.emissao, f.vencimento,"
             + "       f.valor, f.saldo, f.historico, f.idtipodocumentofinanceiro,"
             + "       t.descricao AS tipodoc"
             + "  FROM financeiro f"
             + "  LEFT JOIN tipodocumentofinanceiro t ON t.id = f.idtipodocumentofinanceiro"
             + " WHERE f.tipo = '" + tipo + "'"
             + "   AND f.status = 'A'"
             + "   AND f.saldo > 0"
             + "   AND COALESCE(t.acao, -1) = " + acao;
    }

    /**
     * O que ficou de fora e por quê — a linha que o operador lê no log quando o financeiro vem
     * menor do que ele esperava. Sem isto, "0 títulos" não se distingue de defeito.
     */
    static String sqlDistribuicaoAcao(char tipo) {
        return "SELECT COALESCE(CAST(t.acao AS varchar),'(sem tipo)') AS acao,"
             + "       COALESCE(t.descricao,'(sem descricao)') AS descricao,"
             + "       COUNT(*) AS titulos, SUM(f.saldo) AS saldo"
             + "  FROM financeiro f"
             + "  LEFT JOIN tipodocumentofinanceiro t ON t.id = f.idtipodocumentofinanceiro"
             + " WHERE f.tipo = '" + tipo + "' AND f.status = 'A' AND f.saldo > 0"
             + " GROUP BY 1, 2 ORDER BY 3 DESC";
    }
}
