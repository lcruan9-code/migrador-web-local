package br.com.lcsistemas.syspdv.hardclub;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Prova que {@link HardclubVariante} separa as duas gerações do HARDCLUB sem o backup do
 * cliente: monta cada uma num H2 em modo MySQL e confere o que a sonda decide.
 *
 * <p>O caso que importa é o da loja Tiburcio (18/12/2026): {@code sgrupos} vazia e
 * {@code grupos} com nome. Antes disso o {@code CategoriaStep} só lia {@code sgrupos}, e os
 * 16.930 produtos da loja foram entregues na categoria PADRAO.
 */
public class HardclubVarianteSmoke {

    private static int falhas = 0;

    public static void main(String[] args) throws Exception {
        // ── Geração TIBURCIO: grupos com nome, sgrupos vazia, cadprod sem REFERENCIA ──
        Connection tib = abrir("hcTiburcio");
        criar(tib, "tiburcio", true, false, false);
        HardclubVariante v1 = HardclubVariante.detectar(tib);
        System.out.println("=== geracao TIBURCIO (grupos com nome, sgrupos vazia) ===");
        check(v1.schema().equalsIgnoreCase("tiburcio"), "achou o schema pelo cadprod: " + v1.schema());
        check(v1.grupoTemNome(), "viu nome em grupos");
        check(!v1.subgrupoTemNome(), "viu sgrupos SEM nome");
        check("COD_GRUPO".equals(v1.colunaCategoria()), "categoria sai do COD_GRUPO");
        check(!v1.temReferencia(), "viu cadprod SEM a coluna REFERENCIA");
        check("'' AS REFERENCIA".equals(v1.exprReferencia()),
              "o SELECT usa constante no lugar da coluna que nao existe");
        tib.close();

        // ── Geração CUMBICA: nem tabela grupos, sgrupos com nome, cadprod com REFERENCIA ──
        Connection cum = abrir("hcCumbica");
        criar(cum, "cumbica", false, true, true);
        HardclubVariante v2 = HardclubVariante.detectar(cum);
        System.out.println("\n=== geracao CUMBICA (sem tabela grupos) ===");
        check(v2.schema().equalsIgnoreCase("cumbica"), "achou o schema: " + v2.schema());
        check(!v2.grupoTemNome(), "sem tabela grupos, grupoTemNome e' falso");
        check(v2.subgrupoTemNome(), "viu nome em sgrupos");
        check("COD_SGRUPO".equals(v2.colunaCategoria()),
              "categoria continua saindo do COD_SGRUPO — o caminho antigo NAO muda");
        check(v2.temReferencia(), "viu cadprod COM REFERENCIA");
        check("REFERENCIA".equals(v2.exprReferencia()), "o SELECT pede a coluna de verdade");
        cum.close();

        // ── grupos existe mas está vazia: cai no subgrupo, não cria categoria fantasma ──
        Connection vaz = abrir("hcVazia");
        criar(vaz, "lojavazia", false, true, false);
        try (Statement st = vaz.createStatement()) {
            st.execute("CREATE TABLE lojavazia.grupos (COD_GRUPO CHAR(3), DES_GRUPO VARCHAR(40))");
        }
        HardclubVariante v3 = HardclubVariante.detectar(vaz);
        System.out.println("\n=== tabela grupos existe, mas sem linha ===");
        check(!v3.grupoTemNome(), "tabela vazia nao conta como nome");
        check("COD_SGRUPO".equals(v3.colunaCategoria()), "entao a categoria sai do subgrupo");
        vaz.close();

        // ── nenhum dos dois tem nome: o step avisa e tudo fica em PADRAO ──
        Connection nada = abrir("hcNada");
        criar(nada, "semnome", false, false, false);
        HardclubVariante v4 = HardclubVariante.detectar(nada);
        System.out.println("\n=== nem grupos nem sgrupos tem nome ===");
        check(!v4.grupoTemNome() && !v4.subgrupoTemNome(), "a sonda reconhece que nao ha nome");
        check("COD_SGRUPO".equals(v4.colunaCategoria()),
              "cai no subgrupo e o log avisa que tudo vai para PADRAO");
        nada.close();

        System.out.println(falhas == 0
            ? "\nSMOKE OK - as duas geracoes do HARDCLUB sao reconhecidas.\n"
            : "\nSMOKE FALHOU: " + falhas + " problema(s).\n");
        System.exit(falhas == 0 ? 0 : 1);
    }

    private static Connection abrir(String id) throws SQLException {
        return DriverManager.getConnection("jdbc:h2:mem:" + id
            + ";MODE=MySQL;DATABASE_TO_UPPER=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
    }

    /** Monta um schema do HARDCLUB com as variações que importam. */
    private static void criar(Connection c, String schema, boolean grupoComNome,
                              boolean sgrupoComNome, boolean comReferencia) throws SQLException {
        Statement st = c.createStatement();
        st.execute("CREATE SCHEMA IF NOT EXISTS " + schema);
        st.execute("CREATE TABLE " + schema + ".cadprod (COD_PRODUTO CHAR(13), "
            + "DES_PRODUTO VARCHAR(60), COD_GRUPO CHAR(3), COD_SGRUPO CHAR(3)"
            + (comReferencia ? ", REFERENCIA VARCHAR(20)" : "") + ")");
        if (grupoComNome) {
            st.execute("CREATE TABLE " + schema + ".grupos (COD_GRUPO CHAR(3), DES_GRUPO VARCHAR(40))");
            st.execute("INSERT INTO " + schema + ".grupos VALUES ('002','MEDICAMENTOS'),('014','GENERICOS')");
        }
        st.execute("CREATE TABLE " + schema + ".sgrupos (COD_SGRUPO CHAR(3), DES_SGRUPO VARCHAR(20))");
        if (sgrupoComNome) {
            st.execute("INSERT INTO " + schema + ".sgrupos VALUES ('001','MERCEARIA')");
        }
        st.close();
    }

    private static void check(boolean cond, String msg) {
        System.out.println((cond ? "  ok    " : "  FALHA ") + msg);
        if (!cond) falhas++;
    }
}
