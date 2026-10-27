package br.com.lcsistemas.syspdv.ssrestro.step;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * SS RESTRO — resolve id_cidade/id_estado do destino por NOME do município + UF.
 *
 * <p><b>Por que por nome.</b> Esta origem não tem código IBGE em lugar nenhum: o cadastro
 * guarda {@code Cidade varchar(20)} e {@code UF varchar(2)}, e a tabela {@code dbo.CEPs}
 * (16.577 linhas, 608 municípios) também só tem nome e UF. A ponte é nome+UF contra o próprio
 * destino, como no NORTESYS.
 *
 * <p><b>Segunda tentativa pelo CEP.</b> Quando o cadastro tem CEP mas não tem cidade, o CEP é
 * procurado na {@code dbo.CEPs} e o município sai de lá. Na base de referência isso vale
 * pouco (3 CEPs preenchidos em 211 clientes), mas é dado que a origem tem e que de outro modo
 * se perderia.
 *
 * <p><b>O nome não é corrigido.</b> A base de referência traz "TEREISNA", "TER" e
 * "COLINAS DO TOCANITNS" — erro de digitação do operador do sistema antigo. Adivinhar o
 * município a partir de um nome torto é inventar endereço; esses caem no padrão escolhido no
 * portal, que é o comportamento de todos os sistemas do worker, e o número de quedas vai para
 * o log.
 */
public final class SsrestroCidadeResolver {

    private static final Logger LOG = Logger.getLogger(SsrestroCidadeResolver.class.getName());

    /** UF (upper) → {id_estado, iduf} */
    private final Map<String, String[]> estadoPorUf = new HashMap<String, String[]>();
    /** "iduf|NOME_UPPER" → id_cidade */
    private final Map<String, Integer> cidadePorChave = new HashMap<String, Integer>();
    /** CEP (só dígitos) → {municipio, uf} da própria origem */
    private final Map<String, String[]> origemPorCep = new HashMap<String, String[]>();

    private int casou = 0;
    private int caiuNoPadrao = 0;

    public SsrestroCidadeResolver(Connection my, Connection origem) {
        carregarEstados(my);
        carregarCidades(my);
        carregarCeps(origem);
        LOG.info("[SsrestroCidadeResolver] estados=" + estadoPorUf.size()
               + " cidades=" + cidadePorChave.size() + " ceps=" + origemPorCep.size());
    }

    private void carregarEstados(Connection my) {
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, uf, iduf FROM lc_sistemas.estados");
            while (rs.next()) {
                String uf = rs.getString(2);
                if (uf != null) {
                    estadoPorUf.put(uf.trim().toUpperCase(),
                        new String[] { String.valueOf(rs.getInt(1)), rs.getString(3) });
                }
            }
        } catch (SQLException e) {
            LOG.warning("[SsrestroCidadeResolver] estados: " + e.getMessage());
        } finally { fechar(rs); fechar(st); }
    }

    private void carregarCidades(Connection my) {
        Statement st = null; ResultSet rs = null;
        try {
            st = my.createStatement();
            rs = st.executeQuery("SELECT id, nome, iduf FROM lc_sistemas.cidades");
            while (rs.next()) {
                String nome = rs.getString(2);
                String iduf = rs.getString(3);
                if (nome != null && iduf != null) {
                    cidadePorChave.put(iduf.trim() + "|" + SsrestroUtil.nome(nome), rs.getInt(1));
                }
            }
        } catch (SQLException e) {
            LOG.warning("[SsrestroCidadeResolver] cidades: " + e.getMessage());
        } finally { fechar(rs); fechar(st); }
    }

    private void carregarCeps(Connection origem) {
        if (!SsrestroUtil.temTabela(origem, "CEPs")) return;
        Statement st = null; ResultSet rs = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT CAST(" + SsrestroUtil.id("Código") + " AS VARCHAR(20)) AS cep, "
              + "CAST(" + SsrestroUtil.id("Cidade") + " AS VARCHAR(40)) AS cidade, "
              + "CAST(" + SsrestroUtil.id("UF") + " AS VARCHAR(2)) AS uf "
              + "FROM " + SsrestroUtil.ORIGEM + "." + SsrestroUtil.id("CEPs"));
            while (rs.next()) {
                String cep = SsrestroUtil.soDigitos(rs.getString("cep"));
                String cidade = SsrestroUtil.s(rs.getString("cidade"));
                String uf = SsrestroUtil.s(rs.getString("uf"));
                if (!cep.isEmpty() && !cidade.isEmpty()) {
                    origemPorCep.put(cep, new String[] { cidade, uf });
                }
            }
        } catch (SQLException e) {
            LOG.warning("[SsrestroCidadeResolver] CEPs da origem: " + e.getMessage());
        } finally { fechar(rs); fechar(st); }
    }

    /** {id_cidade, id_estado}; defaults do portal quando município+UF não casarem. */
    public int[] resolver(String municipio, String uf, String cep, int cidDef, int estDef) {
        String nomeMun = SsrestroUtil.s(municipio);
        String sigla   = SsrestroUtil.s(uf);

        if (nomeMun.isEmpty()) {
            String[] doCep = origemPorCep.get(SsrestroUtil.soDigitos(cep));
            if (doCep != null) {
                nomeMun = doCep[0];
                if (sigla.isEmpty()) sigla = doCep[1];
            }
        }

        if (!nomeMun.isEmpty() && !sigla.isEmpty()) {
            String[] est = estadoPorUf.get(sigla.toUpperCase());
            if (est != null && est[1] != null) {
                Integer cid = cidadePorChave.get(est[1].trim() + "|" + SsrestroUtil.nome(nomeMun));
                if (cid != null) {
                    casou++;
                    return new int[] { cid.intValue(), Integer.parseInt(est[0]) };
                }
            }
        }
        caiuNoPadrao++;
        return new int[] { cidDef, estDef };
    }

    /** Para o log do step: quantos casaram e quantos caíram no padrão do portal. */
    public String resumo() {
        return casou + " casada(s) por nome+UF, " + caiuNoPadrao + " no padrao do portal";
    }

    private static void fechar(AutoCloseable c) {
        if (c != null) try { c.close(); } catch (Exception ignored) { }
    }
}
