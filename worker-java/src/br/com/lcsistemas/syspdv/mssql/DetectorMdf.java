package br.com.lcsistemas.syspdv.mssql;

import java.io.File;
import java.io.RandomAccessFile;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * A versão de formato de um {@code .MDF}, lida do próprio arquivo — antes de subir container.
 *
 * <p>Espelha o papel do {@code DetectorPostgres} (que lê o cabeçalho do {@code .backup}) e do
 * ODS no Firebird: saber o que é o arquivo <b>antes</b> de gastar minutos tentando abrir.
 *
 * <p><b>Por que existe.</b> O SYSMARKET chegou em 13/11/2026 como um MDF de 2,09 GB e o attach
 * morreu com {@code Msg 950 — Database 'SYSMARKET' cannot be upgraded because its non-release
 * version (539) is not supported}. Sem este detector o worker gastava, nessa ordem: um attach
 * com rebuild de log, a cópia do {@code .LDF} (que costuma ter GBs), um segundo attach, e
 * ainda o <b>download da imagem 2025 (~1 GB)</b> — porque o texto do Msg 950 contém
 * "upgrade" e "not supported" e era classificado como <i>banco mais novo que a imagem</i>,
 * quando é o contrário. No fim, um {@code Msg 950} cru no log, que não diz ao operador o que
 * pedir ao setor.
 *
 * <p><b>Versão de formato × versão do produto.</b> O número vive na <i>boot page</i> (página 9
 * do arquivo) e só sobe: um banco anexado a um servidor mais novo é atualizado e nunca volta.
 * Por isso um backup/MDF só abre em servidor de versão igual ou maior. O mapeamento
 * número → produto <b>não é documentado pela Microsoft</b>; os valores abaixo são os que a
 * comunidade consolidou e batem com o erro que o próprio engine emite.
 *
 * <p><b>O limite que importa aqui:</b> a imagem {@code mssql/server:2022-latest} (e a 2025)
 * só anexa banco de <b>2008 em diante</b> — versão 655. E o SQL Server para Linux só existe a
 * partir de 2017, então <b>não há container capaz de abrir um banco de 2000 ou 2005</b>: a
 * cadeia de upgrade precisaria de uma instância Windows no meio. Para esses, o worker não tem
 * caminho, e o certo é dizer isso de cara.
 */
public final class DetectorMdf {

    private static final Logger LOG = Logger.getLogger(DetectorMdf.class.getName());

    /** Tamanho de página do SQL Server, fixo desde sempre. */
    private static final int TAMANHO_PAGINA = 8192;

    /** A boot page é a página 9 do arquivo de dados primário. */
    private static final int PAGINA_BOOT = 9;

    /**
     * Onde ficam {@code dbi_version} e {@code dbi_createVersion} dentro da boot page.
     *
     * <p>Lemos os <b>dois</b> e usamos o MAIOR, em vez de confiar em qual vem primeiro: a
     * versão de criação nunca é maior que a atual, então o máximo é sempre a atual — que é a
     * que decide se o attach passa. Conferido no MDF do SYSMARKET, que traz 539 nos dois
     * (banco criado no 2000 e nunca atualizado).
     */
    private static final int OFFSET_VERSAO = 0x64;

    /** Versão de formato do SQL Server 2008 — o piso que as imagens em container anexam. */
    public static final int VERSAO_MINIMA_SUPORTADA = 655;

    /** Número de formato → nome do produto. Consolidado pela comunidade, não pela Microsoft. */
    private static final Map<Integer, String> PRODUTO = new LinkedHashMap<Integer, String>();
    static {
        PRODUTO.put(539, "SQL Server 2000");
        PRODUTO.put(611, "SQL Server 2005");
        PRODUTO.put(612, "SQL Server 2005 SP2+");
        PRODUTO.put(655, "SQL Server 2008");
        PRODUTO.put(660, "SQL Server 2008 R2");
        PRODUTO.put(661, "SQL Server 2008 R2");
        PRODUTO.put(706, "SQL Server 2012");
        PRODUTO.put(782, "SQL Server 2014");
        PRODUTO.put(852, "SQL Server 2016");
        PRODUTO.put(869, "SQL Server 2017");
        PRODUTO.put(904, "SQL Server 2019");
        PRODUTO.put(957, "SQL Server 2022");
        // 998 medido em duas bases reais do HIPER (a última em 16/11/2026, COMERCIAL DIAS:
        // dbi_version 998, dbi_createVersion 611 — banco nascido no 2005 e atualizado até hoje).
        // Esta é a versão que a imagem 2022 recusa; é por causa dela que o fallback 2025 existe.
        PRODUTO.put(998, "SQL Server 2025");
    }

    /**
     * A maior versão de formato que a imagem {@code mssql/server:2022-latest} consegue abrir.
     *
     * <p>Acima disso só a 2025 resolve — e saber disso ANTES vale um container inteiro: a
     * tentativa na 2022 sobe a imagem, espera o engine ficar pronto e só então falha no
     * RESTORE, perdendo minutos para chegar na mesma conclusão.
     */
    public static final int VERSAO_MAXIMA_IMAGEM_2022 = 957;

    private DetectorMdf() {}

    /**
     * A versão de formato do MDF, ou {@code 0} quando não deu para ler com confiança.
     *
     * <p>Só devolve um número que esteja na tabela de versões conhecidas. Valor fora dela é
     * tratado como "não sei" de propósito: é melhor deixar o attach tentar e falhar com a
     * mensagem do engine do que barrar um arquivo bom por causa de um palpite de offset.
     */
    public static int versaoDoArquivo(File mdf) {
        if (mdf == null || !mdf.isFile()) return 0;
        long precisa = (long) (PAGINA_BOOT + 1) * TAMANHO_PAGINA;
        if (mdf.length() < precisa) return 0;

        byte[] boot = new byte[TAMANHO_PAGINA];
        RandomAccessFile raf = null;
        try {
            raf = new RandomAccessFile(mdf, "r");
            raf.seek((long) PAGINA_BOOT * TAMANHO_PAGINA);
            raf.readFully(boot);
        } catch (Exception e) {
            LOG.warning("[DetectorMdf] não consegui ler a boot page de " + mdf.getName()
                + ": " + e.getMessage());
            return 0;
        } finally {
            if (raf != null) try { raf.close(); } catch (Exception ignored) { /* segue */ }
        }

        int a = leU16(boot, OFFSET_VERSAO);
        int b = leU16(boot, OFFSET_VERSAO + 2);
        int maior = Math.max(a, b);
        if (!PRODUTO.containsKey(Integer.valueOf(maior))) {
            LOG.info("[DetectorMdf] boot page não trouxe versão reconhecível (" + a + "/" + b
                + ") — deixando o attach decidir.");
            return 0;
        }
        LOG.info("[DetectorMdf] " + mdf.getName() + ": versão de formato " + maior
            + " (" + nome(maior) + ").");
        return maior;
    }

    /** O nome do produto para uma versão de formato; a própria versão quando não conhecida. */
    public static String nome(int versao) {
        String n = PRODUTO.get(Integer.valueOf(versao));
        return n != null ? n : ("versão de formato " + versao);
    }

    /** Este MDF é antigo demais para qualquer imagem em container? */
    public static boolean antigoDemais(int versao) {
        return versao > 0 && versao < VERSAO_MINIMA_SUPORTADA;
    }

    /**
     * Este MDF é novo demais para a imagem 2022 — ou seja, começar por ela é tempo perdido?
     *
     * <p>Versão 0 (não reconhecida) devolve {@code false} de propósito: sem certeza, segue a
     * ordem padrão, que já tem o fallback. Isto só ANTECIPA uma decisão que o worker tomaria
     * depois pelo texto do erro; nunca barra arquivo nenhum.
     */
    public static boolean precisaImagem2025(int versao) {
        return versao > VERSAO_MAXIMA_IMAGEM_2022;
    }

    /**
     * O recado para o operador — ele precisa saber o que pedir ao setor, não ver um Msg 950.
     */
    public static String recadoAntigoDemais(int versao) {
        return "[SqlServer] ❌ Este .MDF é de " + nome(versao) + " (versão de formato " + versao
            + "). O SQL Server em container só anexa banco de " + nome(VERSAO_MINIMA_SUPORTADA)
            + " em diante, e o SQL Server para Linux nem existe antes de 2017 — não há imagem "
            + "capaz de abrir este arquivo. Atualizar exigiria uma instância Windows "
            + "intermediária (2005/2008), que o worker não tem. Peça ao setor o banco já "
            + "convertido: um .BAK gerado por SQL Server 2008 ou mais novo, ou o dump que eles "
            + "usam para rodar o script à mão.";
    }

    private static int leU16(byte[] b, int off) {
        return (b[off] & 0xFF) | ((b[off + 1] & 0xFF) << 8);
    }
}
