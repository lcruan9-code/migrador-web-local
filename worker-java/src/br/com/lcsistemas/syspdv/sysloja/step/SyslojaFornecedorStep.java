package br.com.lcsistemas.syspdv.sysloja.step;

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
 * SYS LOJA / TK2000 ({@code forneced}) → {@code lc_sistemas.fornecedor}.
 *
 * <p>SCRIPT: {@code insert into lc_sistemas.fornecedor(codigo, nome, razao_social, obs,
 * endereco, numero, bairro, cep, email_site, cnpj_cpf, ie, id_cidade, id_estado, id_empresa)
 * select codfor, nomfor, razsoc, concat('FONE: ',...), rua, numero, bairro, cep, email,
 * if(cpf is null or cpf = '', cnpj, cpf), inscest, ... where length(trim(nomfor))>=1}.
 *
 * <p><b>Telefone vai nos campos próprios.</b> O script joga fone/fax/celular só dentro da
 * {@code obs} — e uma obs não disca. Aqui {@code TelFor} (ou o celular, quando não há fone)
 * vai para {@code fornecedor.fone} e {@code FaxFor} para {@code fornecedor.fax}; a obs
 * continua trazendo os três como histórico, que é o papel dela.
 *
 * <p><b>Cidade.</b> O script cria a coluna {@code id_cidade} em {@code forneced} com
 * {@code default 198} e casa {@code cmunic = cidades.codigocidade} (IBGE). Aqui o de-para IBGE
 * é feito em memória e o fallback é a cidade/estado que o operador escolheu no portal —
 * número fixo de id só vale no banco onde foi colhido.
 *
 * <p>Deixa {@code ctx.mapaFornecedor} ({@code CodFor → fornecedor.id}), que o ProdutoStep e o
 * PagarStep usam no lugar da coluna temporária {@code codigo} que o script criava no destino.
 */
public class SyslojaFornecedorStep extends StepBase {

    /** O LC já nasce com 2 fornecedores de sistema. */
    private static final int FORNECEDORES_FIXOS = 2;

    @Override public String getNome() { return "FornecedorStep"; }

    @Override
    public void execute(MigracaoContext ctx) throws MigracaoException {
        Connection origem = ctx.getOrigemConn();
        Connection my     = ctx.getDestinoConn();

        exec(my, "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS);
        execIgnore(my, "ALTER TABLE lc_sistemas.fornecedor AUTO_INCREMENT = " + (FORNECEDORES_FIXOS + 1),
                   "reset AI fornecedor");

        Map<Integer, int[]> mapaCidade = carregarMapaCidade(my, getNome());
        int cidadeDef = ctx.getConfig().getCidadeDefaultId();
        int estadoDef = ctx.getConfig().getEstadoDefaultId();
        String hoje = SyslojaData.hoje();

        Map<Integer, Integer> mapa = new HashMap<Integer, Integer>();
        int ins = 0, ign = 0, err = 0;
        Statement st = null; ResultSet rs = null; PreparedStatement pst = null;
        try {
            st = origem.createStatement();
            rs = st.executeQuery(
                "SELECT CodFor, NomFor, RazSoc, TelFor, FaxFor, CelFor, NomCon, Rua, Numero, "
                + "Comple, Bairro, cMunic, Cep, email, Cpf, Cnpj, InscEst "
                + "FROM " + SyslojaEsquema.tabela(ctx, origem, "forneced"));

            pst = prepararInsert(my,
                "INSERT INTO lc_sistemas.fornecedor(nome, razao_social, obs, endereco, numero, "
                + "bairro, cep, email_site, cnpj_cpf, ie, fone, fax, id_cidade, id_estado, "
                + "id_empresa, ativo) "
                + "VALUES (?,?,?,?,?, ?,?,?,?,?, ?,?,?,?, " + ID_EMPRESA + ", '1')",
                Statement.RETURN_GENERATED_KEYS);

            while (rs.next()) {
                Integer codigo = toIntOrNull(rs.getString("CodFor"));
                String nome    = txt(rs.getString("NomFor"));
                if (nome.isEmpty()) { ign++; continue; }

                String razao   = txt(rs.getString("RazSoc"));
                String fone    = rs.getString("TelFor");
                String fax     = rs.getString("FaxFor");
                String celular = rs.getString("CelFor");
                String contato = txt(rs.getString("NomCon"));
                String cpf     = txt(rs.getString("Cpf"));
                String cnpj    = txt(rs.getString("Cnpj"));

                // SCRIPT: if(cpf is null or cpf = '', cnpj, cpf)
                String doc = !cpf.isEmpty() ? cpf : cnpj;

                int[] cid = mapaCidade.get(toIntZero(rs.getString("cMunic")));
                int idCidade = cid != null ? cid[0] : cidadeDef;
                int idEstado = cid != null ? cid[1] : estadoDef;

                String foneCampo = limparTelefone(fone, 14);
                if (foneCampo.isEmpty()) foneCampo = limparTelefone(celular, 14);

                StringBuilder obs = new StringBuilder();
                obs.append("FONE: ").append(txt(fone))
                   .append("\nFAX: ").append(txt(fax))
                   .append("\nCEL: ").append(txt(celular));
                if (!contato.isEmpty()) obs.append("\nCONTATO: ").append(contato);
                obs.append("\nMIGRACAO SYS LOJA: ").append(hoje);

                try {
                    pst.setString(1,  fit(nome, 80));
                    pst.setString(2,  fit(razao, 80));
                    pst.setString(3,  obs.toString());
                    pst.setString(4,  fit(txt(rs.getString("Rua")), 80));
                    pst.setString(5,  fit(txt(rs.getString("Numero")), 10));
                    pst.setString(6,  fit(txt(rs.getString("Bairro")), 45));
                    pst.setString(7,  fit(extrairNumeros(rs.getString("Cep")), 20));
                    pst.setString(8,  fit(txt(rs.getString("email")), 80));
                    pst.setString(9,  fit(doc, 19));
                    pst.setString(10, fit(txt(rs.getString("InscEst")), 20));
                    pst.setString(11, foneCampo);
                    pst.setString(12, limparTelefone(fax, 14));
                    pst.setInt(13, idCidade);
                    pst.setInt(14, idEstado);
                    pst.executeUpdate();

                    ResultSet gk = pst.getGeneratedKeys();
                    if (gk.next() && codigo != null) mapa.put(codigo, Integer.valueOf(gk.getInt(1)));
                    close(gk);
                    ins++;
                } catch (SQLException e) {
                    LOG.warning("[SyslojaFornecedorStep] CodFor=" + codigo + ": " + e.getMessage());
                    guardarAmostraErro(ctx, "fornecedor CodFor=" + codigo + " -> " + e.getMessage());
                    err++;
                }
                if ((ins + err) % 200 == 0) { try { my.commit(); } catch (SQLException ignored) { } }
            }
            my.commit();
        } catch (SQLException e) {
            throw new MigracaoException(getNome(), "Erro lendo forneced: " + e.getMessage(), e);
        } finally { close(rs); close(st); close(pst); }

        ctx.setMapaFornecedor(mapa);
        contarInseridos(ctx, ins);
        contarIgnorados(ctx, ign);
        contarErros(ctx, err);
    }

    static String txt(String v) { return v == null ? "" : v.trim(); }

    static int toIntZero(String v) {
        Integer i = toIntOrNull(v);
        return i == null ? 0 : i.intValue();
    }

    @Override
    public void rollback(MigracaoContext ctx) {
        execIgnore(ctx.getDestinoConn(),
            "DELETE FROM lc_sistemas.fornecedor WHERE id > " + FORNECEDORES_FIXOS,
            "rollback fornecedor");
    }
}
