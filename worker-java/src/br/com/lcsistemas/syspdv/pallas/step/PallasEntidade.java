package br.com.lcsistemas.syspdv.pallas.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Logger;

/**
 * Regras de leitura da tabela {@code cliente} do PALLAS, que é <b>uma entidade só</b> para
 * cliente, fornecedor, funcionário e a própria loja. Fica aqui o que vale para todos os
 * steps que a leem, para não repetir critério em três lugares e eles divergirem depois.
 *
 * <p>MEDIDO em 03/12/2026 na base KEROBIS (211 linhas, todas ativas): os papéis são
 * mutuamente exclusivos — 134 só fornecedor, 62 só cliente, 14 só funcionário, 1 cliente e
 * funcionário ao mesmo tempo. Nenhum "CONSUMIDOR FINAL"/"BALCÃO" (CONTRATO §5).
 */
final class PallasEntidade {

    private static final Logger LOG = Logger.getLogger(PallasEntidade.class.getName());

    private PallasEntidade() { }

    /**
     * {@code cod_cli} da própria empresa, ou {@code null} se a base não marcar nenhuma.
     *
     * <p>A loja está cadastrada na própria tabela de clientes e aparece como fornecedora dos
     * produtos de fabricação própria — na base KEROBIS são <b>3.660 dos 9.257 produtos
     * (39%)</b> apontando para ela, que no PALLAS é o jeito de dizer "sem fornecedor".
     * Migrá-la como fornecedor criaria um fornecedor que é o próprio cliente do LC.
     *
     * <p>O critério é {@code emissor_nfe_cli = 1}, não "o código 1": é quem tem o certificado
     * digital e o regime tributário preenchidos, e na base de referência casa com exatamente
     * uma linha. Se um dia vier base sem emissor marcado, o método devolve {@code null} e
     * ninguém é excluído — perder um fornecedor de verdade é pior que migrar a loja junto.
     */
    static Integer codigoDaPropriaEmpresa(Connection origem) {
        Integer achado = null;
        int quantos = 0;
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery("SELECT cod_cli, nome_cli FROM cliente WHERE emissor_nfe_cli = 1");
            while (rs.next()) {
                quantos++;
                if (achado == null) achado = rs.getInt("cod_cli");
                LOG.info("[PallasEntidade] emitente da NF-e: cod_cli=" + rs.getInt("cod_cli")
                    + " nome=" + rs.getString("nome_cli"));
            }
        } catch (SQLException e) {
            LOG.warning("[PallasEntidade] não foi possível identificar o emitente: " + e.getMessage());
            return null;
        } finally { fechar(rs); fechar(st); }

        if (quantos == 0) {
            LOG.warning("[PallasEntidade] nenhuma linha com emissor_nfe_cli=1 — "
                + "a própria loja NÃO será excluída dos fornecedores.");
            return null;
        }
        if (quantos > 1)
            LOG.warning("[PallasEntidade] " + quantos + " emitentes marcados; usando o primeiro ("
                + achado + "). Conferir a base.");
        return achado;
    }

    /**
     * Regime tributário que a <b>origem</b> declara, só para o log de conferência.
     * Quem decide o CST é o regime escolhido no portal (CONTRATO §5) — este valor nunca
     * sobrepõe aquele, serve para o operador notar divergência.
     */
    static String regimeDeclarado(Connection origem) {
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT regime_tributario_cli FROM cliente WHERE emissor_nfe_cli = 1");
            if (rs.next()) {
                String v = rs.getString(1);
                return v != null ? v.trim() : "";
            }
        } catch (SQLException e) { /* o log abaixo já diz que não deu */ }
        finally { fechar(rs); fechar(st); }
        return "";
    }

    /** Documento só com dígitos; 11 é CPF (tipo F), 14 é CNPJ (tipo J). */
    static String tipoPorDocumento(String documento, int fisicaJuridica) {
        String d = documento == null ? "" : documento.replaceAll("[^0-9]", "");
        if (d.length() == 14) return "J";
        if (d.length() == 11) return "F";
        // sem documento vale a flag do cadastro: 1 = jurídica (MEDIDO: 146 PJ e 65 PF)
        return fisicaJuridica == 1 ? "J" : "F";
    }

    private static void fechar(AutoCloseable c) {
        if (c != null) try { c.close(); } catch (Exception ignored) { /* nada a fazer */ }
    }
}
