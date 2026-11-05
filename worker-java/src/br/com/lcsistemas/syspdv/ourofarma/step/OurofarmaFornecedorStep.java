package br.com.lcsistemas.syspdv.ourofarma.step;

import br.com.lcsistemas.syspdv.core.MigracaoContext;
import br.com.lcsistemas.syspdv.core.MigracaoException;
import br.com.lcsistemas.syspdv.step.StepBase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * VSM ({@code fornecedores}) &rarr; {@code lc_sistemas.fornecedor}.
 *
 * <p>106 fornecedores na base de referência, <b>todos</b> com {@code SITUACAO='A'} e
 * {@code FJ='J'}. Telefone preenchido em 50, celular em 1, fax em 6.
 *
 * <p><b>Telefone em campo próprio, não na observação.</b> O script do setor empilha
 * TEL/FAX/CONTATO/SAC/E-MAIL/SITE numa {@code concat} dentro da {@code obs} e deixa
 * {@code fone} e {@code fax} do LC vazios. O contrato §5 manda o contrário, e com razão: é o
 * campo próprio que o ERP usa para ligar para o fornecedor. Aqui {@code TELFORN} vai para
 * {@code fone} (caindo para {@code CELFORN} quando não houver), {@code FAXFORN} vai para
 * {@code fax}, e a {@code obs} fica com o que <b>não tem</b> campo: contato, SAC e o celular
 * quando o telefone já ocupou a vaga.
 *
 * <p><b>Dois mapas, e o segundo é o que importa para o contas a pagar.</b>
 * {@code ctx["mapaFornecedorOurofarma"]} liga {@code CODFORN} ao id (é por ele que o produto
 * acha o fornecedor), e {@code ctx["mapaFavorecidoOurofarma"]} liga {@code IDFAVORECIDO} ao
 * id. O {@code pagar} aponta por {@code IDFAVORECIDO}, e <b>não</b> por {@code CODFORN}:
 * medido nos 65 títulos em aberto, 65 casam por {@code IDFAVORECIDO} e só <b>55</b> por
 * {@code CODFORN} — usar o código do fornecedor perderia 10 títulos em silêncio.
 */
public class OurofarmaFornecedorStep extends StepBase {

    /** Fornecedores que o LC já traz na instalação (contrato §2). */
    private static final int FORNECEDOR_FIXOS = 2;
    static final String CHAVE_MAPA = "mapaFornecedorOurofarma";
    static final String CHAVE_MAPA_FAVORECIDO = "mapaFavorecidoOurofarma";

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection or = ctx.getOrigemConn();
        Connection my = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = "
            + (FORNECEDOR_FIXOS + 1), "reset AI fornecedor");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();

        Map<Integer, Integer> porCodigo = new HashMap<Integer, Integer>();
        Map<Integer, Integer> porFavorecido = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = or.createStatement();
            rs = st.executeQuery(
                "SELECT f.CODFORN, f.IDFAVORECIDO, "
                + OfUtil.txtSql("f.NOMEFORN") + " AS NOMEFORN, "
                + OfUtil.txtSql("f.ENDFORN")  + " AS ENDFORN, "
                + OfUtil.txtSql("f.BAIRROFORN") + " AS BAIRROFORN, "
                + OfUtil.txtSql("f.CONTATO") + " AS CONTATO, "
                + "f.NUMFORN, f.CEPFORN, f.TELFORN, f.CELFORN, f.FAXFORN, f.SAC, "
                + "f.CNPJFORN, f.INSCESTFORN, f.EMAILFORN, f.SITEFORN, f.SITUACAO, "
                + "c.CODIBGE "
                + "FROM " + OfUtil.SCHEMA + ".fornecedores f "
                + "LEFT JOIN " + OfUtil.SCHEMA + ".cidades c ON c.CODCID = f.CODCID "
                + "ORDER BY f.CODFORN");

            pst = prepararInsert(my,
                // A `fornecedor` do LC NAO tem `ie_indicador` nem `id_pais` (quem tem é a
                // `cliente`). Foi o validar_colunas.ps1 que pegou — por isso ele existe.
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, tipo, cnpj_cpf, ie, "
                + "endereco, numero, bairro, cep, fone, fax, email_site, obs, "
                + "ativo, id_cidade, id_estado, id_empresa) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?, " + ID_EMPRESA + ")",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                int cod = rs.getInt("CODFORN");
                int favorecido = rs.getInt("IDFAVORECIDO");
                boolean temFavorecido = !rs.wasNull() && favorecido > 0;

                String nome = OfUtil.txt(rs.getString("NOMEFORN"));
                if (nome.isEmpty()) { ign++; continue; }

                String tel = OfUtil.txt(rs.getString("TELFORN"));
                String cel = OfUtil.txt(rs.getString("CELFORN"));
                String fone = tel.isEmpty() ? cel : tel;
                String ie = OfUtil.txt(rs.getString("INSCESTFORN"));
                String email = OfUtil.txt(rs.getString("EMAILFORN"));
                if (email.isEmpty()) email = OfUtil.txt(rs.getString("SITEFORN"));

                int[] ce = mapaCidade.get(Integer.valueOf(
                    OfUtil.inteiro(rs.getString("CODIBGE"))));
                int idCidade = ce != null ? ce[0] : cidadeDef;
                int idEstado = ce != null ? ce[1] : estadoDef;

                try {
                    pst.setString(1,  fit(nome, 80));
                    pst.setString(2,  fit(nome, 80));            // razao_social: origem só tem um nome
                    pst.setString(3,  "J");                      // FJ='J' nos 106 medidos
                    pst.setString(4,  fit(extrairNumeros(rs.getString("CNPJFORN")), 19));
                    pst.setString(5,  fit(ie, 20));
                    pst.setString(6,  fit(OfUtil.txt(rs.getString("ENDFORN")), 80));
                    pst.setString(7,  fit(OfUtil.txt(rs.getString("NUMFORN")), 10));
                    pst.setString(8,  fit(OfUtil.txt(rs.getString("BAIRROFORN")), 45));
                    pst.setString(9,  fit(extrairNumeros(rs.getString("CEPFORN")), 20));
                    pst.setString(10, limparTelefone(fone, 14));
                    pst.setString(11, limparTelefone(rs.getString("FAXFORN"), 14));
                    pst.setString(12, fit(email, 80));
                    pst.setString(13, observacao(rs, tel, cel));
                    pst.setString(14, "A".equalsIgnoreCase(
                        OfUtil.txt(rs.getString("SITUACAO"))) ? "1" : "0");
                    pst.setInt(15, idCidade);
                    pst.setInt(16, idEstado);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next()) {
                        Integer id = Integer.valueOf(gk.getInt(1));
                        porCodigo.put(Integer.valueOf(cod), id);
                        if (temFavorecido) {
                            porFavorecido.put(Integer.valueOf(favorecido), id);
                        }
                    }
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[OurofarmaFornecedorStep] " + nome + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor " + nome + " -> " + e.getMessage());
                    err++;
                }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo fornecedores: "
                + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        LOG.info("[OurofarmaFornecedorStep] " + ins + " fornecedores, "
            + porFavorecido.size() + " com IDFAVORECIDO (ponte do contas a pagar).");
        ctx.put(CHAVE_MAPA, porCodigo);
        ctx.put(CHAVE_MAPA_FAVORECIDO, porFavorecido);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    /** Só o que não tem campo próprio no LC — o telefone já foi para {@code fone}. */
    private static String observacao(ResultSet rs, String tel, String cel) {
        StringBuilder sb = new StringBuilder();
        String contato = OfUtil.txt(rs, "CONTATO");
        String sac = OfUtil.txt(rs, "SAC");
        if (!contato.isEmpty()) sb.append("CONTATO: ").append(contato);
        if (!sac.isEmpty()) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append("SAC: ").append(sac);
        }
        // O celular só entra aqui quando o telefone fixo já ocupou o campo `fone`.
        if (!cel.isEmpty() && !tel.isEmpty()) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append("CELULAR: ").append(cel);
        }
        return sb.length() == 0 ? "MIGRACAO VSM" : sb.toString();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDOR_FIXOS,
            "rollback fornecedor");
    }
}
