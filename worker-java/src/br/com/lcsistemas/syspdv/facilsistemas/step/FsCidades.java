package br.com.lcsistemas.syspdv.facilsistemas.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Cidade e estado do FACIL SISTEMAS, que vêm <b>pelo CEP</b>.
 *
 * <p>Cliente e fornecedor não guardam cidade: guardam {@code LOCALIDADE_CEP}, e é a tabela
 * {@code LOCALIDADES} (70.612 linhas) que leva do CEP ao código IBGE. É o caminho literal do
 * script do setor:
 *
 * <pre>
 * inner join localidades l  on l.localidade_cep     = c.localidade_cep
 * inner join cidades    cc on cc.codigocidade       = l.localidade_codibge
 * inner join estados    e  on e.iduf                = cc.iduf
 * </pre>
 *
 * <p>Na base de referência os 186 clientes e os 203 fornecedores casam o CEP, e todos os CEPs
 * casados têm IBGE — ninguém deveria cair no padrão. Mas o script usa <b>INNER JOIN</b>, que
 * descartaria em silêncio quem não casasse; aqui quem não casa vai para a cidade/estado
 * padrão do portal, e o step diz no log quantos foram.
 */
final class FsCidades {

    private static final Logger LOG = Logger.getLogger(FsCidades.class.getName());

    /** CEP (só dígitos) &rarr; código IBGE, lido da {@code LOCALIDADES} da origem. */
    private final Map<String, String> ibgePorCep = new HashMap<String, String>();
    /** Código IBGE &rarr; {@code {idCidade, idEstado}} do destino. */
    private final Map<String, int[]> porIbge = new HashMap<String, int[]>();
    private final int cidadeDefault;
    private final int estadoDefault;

    private int semCep;
    private int cepSemLocalidade;
    private int ibgeSemCidade;

    private FsCidades(int cidadeDefault, int estadoDefault) {
        this.cidadeDefault = cidadeDefault;
        this.estadoDefault = estadoDefault;
    }

    /**
     * Monta os dois lados: o de-para CEP&rarr;IBGE da origem e o IBGE&rarr;cidade do destino.
     *
     * <p>Falhar aqui não derruba a migração: sem os mapas todo mundo cai no padrão do portal,
     * que é melhor que perder o cadastro inteiro.
     */
    static FsCidades carregar(Connection origem, Connection my,
                              int cidadeDefault, int estadoDefault) {
        FsCidades c = new FsCidades(cidadeDefault, estadoDefault);
        c.carregarLocalidades(origem);
        c.carregarCidades(my);
        LOG.info("[FsCidades] " + c.ibgePorCep.size() + " CEP(s) com IBGE na origem, "
               + c.porIbge.size() + " cidade(s) por IBGE no destino.");
        return c;
    }

    private void carregarLocalidades(Connection origem) {
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT LOCALIDADE_CEP, LOCALIDADE_CODIBGE FROM LOCALIDADES "
              + "WHERE LOCALIDADE_CODIBGE IS NOT NULL");
            while (rs.next()) {
                String cep = soDigitos(rs.getString(1));
                String ibge = soDigitos(rs.getString(2));
                if (cep.isEmpty() || ibge.isEmpty()) continue;
                if (!ibgePorCep.containsKey(cep)) ibgePorCep.put(cep, ibge);
            }
        } catch (SQLException e) {
            LOG.warning("[FsCidades] nao consegui ler LOCALIDADES: " + e.getMessage()
                      + " — todo cadastro cai na cidade padrao do portal.");
        } finally {
            fechar(rs, st);
        }
    }

    private void carregarCidades(Connection my) {
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery(
                "SELECT c.codigocidade, c.id, e.id FROM lc_sistemas.cidades c "
              + "INNER JOIN lc_sistemas.estados e ON e.iduf = c.iduf");
            while (rs.next()) {
                String ibge = soDigitos(rs.getString(1));
                if (ibge.isEmpty()) continue;
                if (!porIbge.containsKey(ibge)) {
                    porIbge.put(ibge, new int[]{ rs.getInt(2), rs.getInt(3) });
                }
            }
        } catch (SQLException e) {
            LOG.warning("[FsCidades] nao consegui ler cidades do destino: " + e.getMessage()
                      + " — todo cadastro cai na cidade padrao do portal.");
        } finally {
            fechar(rs, st);
        }
    }

    /** @return {@code {idCidade, idEstado}} — o padrão do portal quando o CEP não leva a nada */
    int[] resolverPorCep(String cepBruto) {
        String cep = soDigitos(cepBruto);
        if (cep.isEmpty()) {
            semCep++;
            return padrao();
        }
        String ibge = ibgePorCep.get(cep);
        if (ibge == null) {
            cepSemLocalidade++;
            return padrao();
        }
        int[] par = porIbge.get(ibge);
        if (par == null) {
            ibgeSemCidade++;
            return padrao();
        }
        return par;
    }

    /** O que caiu no padrão, para o step registrar — silêncio aqui vira cadastro na cidade errada. */
    void registrarNoLog(String step) {
        int caiu = semCep + cepSemLocalidade + ibgeSemCidade;
        if (caiu == 0) return;
        LOG.info("[" + step + "] " + caiu + " cadastro(s) na cidade/estado padrao do portal: "
               + semCep + " sem CEP, " + cepSemLocalidade + " com CEP fora da LOCALIDADES, "
               + ibgeSemCidade + " com IBGE que o destino nao tem.");
    }

    private int[] padrao() { return new int[]{ cidadeDefault, estadoDefault }; }

    private static String soDigitos(String v) {
        return v == null ? "" : v.replaceAll("[^0-9]", "");
    }

    private static void fechar(ResultSet rs, Statement st) {
        try { if (rs != null) rs.close(); } catch (SQLException e) { /* fim */ }
        try { if (st != null) st.close(); } catch (SQLException e) { /* fim */ }
    }

    /** Sem acento, sem caixa e sem espaço repetido — usado na comparação de nome genérico. */
    static String normalizar(String v) {
        if (v == null) return "";
        String s = java.text.Normalizer.normalize(v.trim(), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return s.replaceAll("\\s+", " ").toUpperCase();
    }
}
