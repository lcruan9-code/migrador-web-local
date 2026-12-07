package br.com.lcsistemas.syspdv.facile.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * FACILE ({@code FORNECEDOR}) → {@code lc_sistemas.fornecedor}
 *
 * <h3>A origem recadastra o fornecedor a cada nota</h3>
 * MEDIDO em 07/12/2026: a tabela tem <b>345 linhas e apenas 37 CNPJ distintos</b>, nenhum
 * vazio. CALCADOS BEIRA RIO aparece <b>114 vezes sob um único CNPJ</b> (88379771004170); o
 * segundo maior grupo tem 56 linhas e o terceiro 36. Não é cliente com muitas filiais: é o
 * mesmo cadastro repetido, provavelmente recriado a cada importação de NF-e.
 *
 * <p>Migrar as 345 encheria a tela de busca do LC com 114 "CALCADOS BEIRA RIO" idênticos.
 * Este step <b>deduplica por CNPJ</b> e fica com o menor CODIGO de cada grupo — o cadastro
 * mais antigo, que é o que as notas mais velhas apontam. <b>É correção de defeito da origem,
 * não transporte fiel: o operador pode recusar e pedir as 345.</b>
 *
 * <p>O nome não serve de chave: MEDIDO, <b>2 dos 37 CNPJ têm duas grafias de razão social</b>
 * ("VULCABRAS AZALEIA BA CALC E ART ESP SA" e "VULCABRAS BA CALCADOS E ARTIGOS ESPORTIVOS
 * S.A." no CNPJ 00733658000102; idem no 00954394000117). Deduplicar por nome deixaria esses
 * dois CNPJ com dois cadastros cada, e o inverso — agrupar por nome — juntaria CNPJ
 * diferentes. Só o CNPJ fecha.
 *
 * <h3>O que a origem tem e o que não tem</h3>
 * MEDIDO nas 345 linhas: ENDERECO, BAIRRO, CIDADE, ESTADO, CEP e COD_IBGE estão preenchidos
 * em <b>345/345</b>; NOME_FANTASIA em 339. Já INS_EST, CONTATO, EMAIL e CPF estão
 * <b>vazios nas 345</b> — e TELEFONE também (0 valores não nulos). Não há telefone nenhum a
 * migrar neste sistema, o que torna a regra "telefone em campo próprio" (CONTRATO §5)
 * inofensiva aqui: não existe telefone na obs porque não existe telefone.
 *
 * <p>A cidade sai do {@code COD_IBGE}, que a origem traz completo — sem precisar casar nome
 * de cidade, que é a fonte de erro habitual.
 */
public class FacileFornecedorStep extends StepBase {

    /** CNPJ (só dígitos) → id do fornecedor no destino. */
    static final String CHAVE_MAPA_CNPJ = "mapaFornCnpjFacile";
    /** Nome em caixa alta → id do fornecedor no destino. */
    static final String CHAVE_MAPA_NOME = "mapaFornNomeFacile";

    /** Linhas fixas que o LC já traz na `fornecedor` (CONTRATO §2). */
    private static final int FIXOS = 2;

    @Override public String getNome() { return "FornecedorStep"; }

    /** Uma linha da FORNECEDOR, já lida, antes de decidir quem representa o CNPJ. */
    private static final class Linha {
        int    codigo;
        String cnpj = "", razao = "", fantasia = "";
        String endereco = "", bairro = "", cep = "", cidade = "", uf = "";
        Integer ibge;
    }

    /**
     * Pessoa física ou jurídica pelo tamanho do documento. MEDIDO: as 345 linhas têm CNPJ de
     * 14 dígitos e a coluna CPF está vazia nas 345 — então na prática tudo cai em 'J'. O
     * tratamento de 11 dígitos existe porque a coluna CPF da origem permite, e um banco de
     * outro cliente pode trazê-la preenchida.
     */
    static String tipoPorDocumento(String documento) {
        return FacileUtil.digitos(documento).length() == 11 ? "F" : "J";
    }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection fb = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = " + (FIXOS + 1),
            "reset AI fornecedor");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());

        List<Linha> linhas = new ArrayList<Linha>();
        Statement st = null; ResultSet rs = null;
        try {
            st = fb.createStatement();
            rs = st.executeQuery(
                "SELECT CODIGO, RAZAO_SOCIAL, NOME_FANTASIA, ENDERECO, BAIRRO, CIDADE, "
                + "ESTADO, CEP, CNPJ, COD_IBGE "
                + "FROM FORNECEDOR ORDER BY CODIGO");
            while (rs.next()) {
                Linha l = new Linha();
                Integer cod = toIntOrNull(FacileUtil.txt(rs, "CODIGO"));
                l.codigo   = cod == null ? Integer.MAX_VALUE : cod.intValue();
                l.cnpj     = FacileUtil.digitos(FacileUtil.txt(rs, "CNPJ"));
                l.razao    = FacileUtil.txt(rs, "RAZAO_SOCIAL");
                l.fantasia = FacileUtil.txt(rs, "NOME_FANTASIA");
                l.endereco = FacileUtil.txt(rs, "ENDERECO");
                l.bairro   = FacileUtil.txt(rs, "BAIRRO");
                l.cep      = FacileUtil.digitos(FacileUtil.txt(rs, "CEP"));
                l.cidade   = FacileUtil.txt(rs, "CIDADE");
                l.uf       = FacileUtil.txt(rs, "ESTADO");
                l.ibge     = toIntOrNull(FacileUtil.digitos(FacileUtil.txt(rs, "COD_IBGE")));
                linhas.add(l);
            }
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo FORNECEDOR: " + e.getMessage(), e);
        } finally { close(rs); close(st); }

        // menor CODIGO de cada CNPJ representa o grupo; sem CNPJ, cada linha é ela mesma
        Map<String, Linha> porChave = new LinkedHashMap<String, Linha>();
        for (Linha l : linhas) {
            String chave = l.cnpj.isEmpty() ? ("COD:" + l.codigo) : ("DOC:" + l.cnpj);
            Linha atual = porChave.get(chave);
            if (atual == null || l.codigo < atual.codigo) porChave.put(chave, l);
        }

        Map<String, Integer> porCnpj = new HashMap<String, Integer>();
        Map<String, Integer> porNome = new HashMap<String, Integer>();

        int ins = 0, err = 0, semCidade = 0;
        PreparedStatement pst = null;
        try {
            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor("
                + "id_empresa, id_estado, id_cidade, id_planocontas, tipo, tipo_fornecedor, "
                + "nome, razao_social, cnpj_cpf, ie, endereco, numero, bairro, cep, "
                + "fone, fax, email_site, obs, ativo) "
                + "VALUES (" + ID_EMPRESA + ", ?, ?, NULL, ?, 'Outros', "
                + "?, ?, ?, '', ?, '', ?, ?, '', '', '', ?, '1')",
                Statement.RETURN_GENERATED_KEYS);

            for (Linha l : porChave.values()) {
                int[] ce = l.ibge == null ? null : mapaCidade.get(l.ibge);
                if (ce == null) semCidade++;

                // o nome de tela é a fantasia quando existe; a razão social fica no campo dela
                String nome = l.fantasia.isEmpty() ? l.razao : l.fantasia;
                if (nome.isEmpty()) nome = "FORNECEDOR " + l.codigo;

                try {
                    int i = 1;
                    if (ce == null) { pst.setNull(i++, java.sql.Types.INTEGER); pst.setNull(i++, java.sql.Types.INTEGER); }
                    else            { pst.setInt(i++, ce[1]); pst.setInt(i++, ce[0]); }
                    pst.setString(i++, tipoPorDocumento(l.cnpj));
                    pst.setString(i++, fit(nome, 80));
                    pst.setString(i++, fit(l.razao, 80));
                    pst.setString(i++, fit(l.cnpj, 19));
                    pst.setString(i++, fit(l.endereco, 80));
                    pst.setString(i++, fit(l.bairro, 45));
                    pst.setString(i++, fit(l.cep, 20));
                    pst.setString(i++, montarObs(l));
                    pst.executeUpdate();

                    Integer novoId = null;
                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk != null && gk.next()) novoId = Integer.valueOf(gk.getInt(1));
                    close(gk);

                    if (novoId != null) {
                        if (!l.cnpj.isEmpty()) porCnpj.put(l.cnpj, novoId);
                        porNome.put(FacileUtil.chaveNome(l.razao), novoId);
                        if (!l.fantasia.isEmpty())
                            porNome.put(FacileUtil.chaveNome(l.fantasia), novoId);
                    }
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[FacileFornecedorStep] codigo=" + l.codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor codigo=" + l.codigo + " → " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro inserindo fornecedor: " + e.getMessage(), e);
        } finally { close(pst); }

        ctx.put(CHAVE_MAPA_CNPJ, porCnpj);
        ctx.put(CHAVE_MAPA_NOME, porNome);

        int ignorados = linhas.size() - porChave.size();
        LOG.info("[FacileFornecedorStep] linhas na origem=" + linhas.size()
            + " CNPJ distintos=" + porChave.size()
            + " inseridos=" + ins + " duplicatas colapsadas=" + ignorados
            + " erros=" + err + " | sem cidade pelo IBGE=" + semCidade);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ignorados);
        contarErros(ctx, err);
    }

    /** Guarda o que o LC não tem campo para receber: cidade/UF em texto e o código da origem. */
    private static String montarObs(Linha l) {
        StringBuilder sb = new StringBuilder();
        sb.append("FACILE fornecedor ").append(l.codigo);
        if (!l.cidade.isEmpty()) sb.append(" | ").append(l.cidade);
        if (!l.uf.isEmpty())     sb.append("/").append(l.uf);
        if (!l.fantasia.isEmpty() && !l.razao.isEmpty())
            sb.append(" | RAZAO: ").append(l.razao);
        return sb.toString();
    }

    @Override public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FIXOS,
            "rollback FacileFornecedorStep");
    }
}
