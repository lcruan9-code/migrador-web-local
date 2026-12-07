package br.com.lcsistemas.syspdv.facile.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * FACILE ({@code PRODUTOS.UNIDADE}) → {@code lc_sistemas.unidade}
 *
 * <p>MEDIDO em 07/12/2026 nos 5.777 produtos: <b>PA 2.707 · PE 1.393 · PR 1.190 · UN 349 ·
 * PC 137 · vazio 1</b>. Nenhum NULL. É loja de calçados e confecção, e as siglas são as que
 * o lojista digitou.
 *
 * <h3>A sigla da origem não se "conserta" — e aqui a tabela de unidades não ajuda</h3>
 * A origem tem uma tabela {@code UNIDADES} com 78 linhas, e seria natural usá-la para
 * expandir a sigla ("PC" → "PEÇA"). <b>Não dá:</b> MEDIDO, a tabela repete siglas com
 * expansões que se contradizem — o código 49 traz {@code PC | PEÇA} e o código 76 traz
 * {@code PC | PC}; o mesmo acontece com PAR/PARES (48, 66, 72) e UN (69, 74). Além disso a
 * coluna {@code DESCICAO} (o nome vem com erro de digitação na própria origem) guarda a
 * sigla curta nas linhas 1..62 e o código nas linhas 66..81 — não tem significado único.
 *
 * <p>Escolher uma das expansões seria inventar dado, que é a lição do SUPERNET. A sigla entra
 * <b>como está</b>, e só a unidade <b>vazia</b> (1 produto) vira UN, porque produto sem
 * unidade não vende no PDV.
 *
 * <p>As 36 unidades que o LC já traz de fábrica (CONTRATO §2) são <b>reaproveitadas</b>: se
 * UN e PC já existem lá, este step não as duplica.
 */
public class FacileUnidadeStep extends StepBase {

    /** Sigla crua da origem (caixa alta) → id da unidade no destino. */
    static final String CHAVE_MAPA = "mapaUnidadeFacile";

    /** Linhas fixas que o LC já traz na `unidade` (CONTRATO §2) — são 36, não 1. */
    private static final int FIXOS = 36;

    /** `unidade.descricao` é varchar(10) no destino. */
    private static final int MAX_SIGLA = 10;

    /**
     * Só a sigla vazia (ou maior que a coluna) vira UN. PA, PE, PR, UN e PC passam intactas —
     * ver o javadoc da classe para o porquê de não expandir pela tabela UNIDADES.
     */
    static String saneia(String raw) {
        String d = FacileUtil.s(raw).toUpperCase();
        if (d.isEmpty() || d.length() > MAX_SIGLA) return "UN";
        return d;
    }

    @Override public String getNome() { return "UnidadeStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.unidade WHERE id > " + FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.unidade AUTO_INCREMENT = " + (FIXOS + 1),
            "reset AI unidade");

        Set<String> jaExistem = new HashSet<String>();
        Statement sf = null; ResultSet rf = null;
        try {
            sf = my.createStatement();
            rf = sf.executeQuery("SELECT descricao FROM lc_sistemas.unidade");
            while (rf.next()) {
                String d = rf.getString(1);
                if (d != null) jaExistem.add(d.trim().toUpperCase());
            }
        } catch (SQLException e) {
            LOG.warning("[FacileUnidadeStep] nao li as unidades fixas: " + e.getMessage());
        } finally { close(rf); close(sf); }

        // sigla crua → sigla saneada, e quantos produtos usam cada uma
        Map<String, String>  cruaParaSigla = new LinkedHashMap<String, String>();
        Map<String, Integer> distribuicao  = new LinkedHashMap<String, Integer>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT COALESCE(UNIDADE, '') AS U, COUNT(*) AS N "
                + "FROM PRODUTOS GROUP BY COALESCE(UNIDADE, '')");
            while (rs.next()) {
                String crua  = FacileUtil.txt(rs, "U");
                String sigla = saneia(crua);
                cruaParaSigla.put(FacileUtil.chaveNome(crua), sigla);
                Integer n = toIntOrNull(FacileUtil.txt(rs, "N"));
                Integer atual = distribuicao.get(sigla);
                distribuicao.put(sigla,
                    (atual == null ? 0 : atual.intValue()) + (n == null ? 0 : n.intValue()));
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo PRODUTOS.UNIDADE: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        int ins = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.unidade(descricao, nome, fator_conversao, "
                + "datahora_alteracao, ativo) VALUES (?, '', 1.0, CURRENT_TIMESTAMP, 1)");
            Set<String> vistos = new HashSet<String>();
            for (String sigla : cruaParaSigla.values()) {
                if (jaExistem.contains(sigla)) continue;   // reaproveita a fixa do LC
                if (!vistos.add(sigla)) continue;
                pst.setString(1, fit(sigla, MAX_SIGLA));
                try { pst.executeUpdate(); ins++; }
                catch (SQLException e) { LOG.warning("[FacileUnidadeStep] '" + sigla + "': " + e.getMessage()); }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo unidade: " + e.getMessage(), e);
        } finally { close(pst); }

        for (Map.Entry<String, Integer> e : distribuicao.entrySet())
            LOG.info("[FacileUnidadeStep] unidade '" + e.getKey() + "' em " + e.getValue() + " produto(s)");

        Map<String, Integer> siglaParaId = new HashMap<String, Integer>();
        Statement sm = null; ResultSet rm = null;
        try {
            sm = my.createStatement();
            rm = sm.executeQuery("SELECT id, descricao FROM lc_sistemas.unidade");
            while (rm.next()) {
                String d = rm.getString(2);
                if (d != null) siglaParaId.put(d.trim().toUpperCase(), Integer.valueOf(rm.getInt(1)));
            }
        } catch (SQLException e) {
            LOG.warning("[FacileUnidadeStep] mapa: " + e.getMessage());
        } finally { close(rm); close(sm); }

        // o ProdutoStep procura pela sigla CRUA gravada no produto, não pela saneada
        Map<String, Integer> mapa = new HashMap<String, Integer>();
        for (Map.Entry<String, String> e : cruaParaSigla.entrySet()) {
            Integer id = siglaParaId.get(e.getValue());
            if (id != null) mapa.put(e.getKey(), id);
        }

        ctx.put(CHAVE_MAPA, mapa);
        // siglas DISTINTAS, não entradas do mapa: PA/PE/PR/UN/PC são 5 siglas para 6 valores
        // crus (a unidade vazia também vira UN). Contar as entradas diria "reaproveitadas=3"
        // onde o certo é 2.
        Set<String> siglasDistintas = new HashSet<String>(cruaParaSigla.values());
        LOG.info("[FacileUnidadeStep] siglas distintas na origem=" + siglasDistintas.size()
            + " inseridas=" + ins
            + " reaproveitadas das 36 fixas do LC=" + (siglasDistintas.size() - ins)
            + " mapa=" + mapa.size());
        contarInseridos(ctx, ins);
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(), "DELETE FROM lc_sistemas.unidade WHERE id > " + FIXOS,
            "rollback FacileUnidadeStep");
    }
}
