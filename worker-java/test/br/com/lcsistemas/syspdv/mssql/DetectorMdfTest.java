package br.com.lcsistemas.syspdv.mssql;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.RandomAccessFile;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A versão de formato do {@code .MDF}, lida do arquivo antes de subir container.
 *
 * <p><b>O caso real.</b> O SYSMARKET chegou em 13/11/2026 como um MDF de 2,09 GB e o attach
 * morreu com {@code Msg 950 — ... non-release version (539) is not supported}. Conferido no
 * próprio arquivo: a boot page traz <b>539</b> nos dois campos de versão, ou seja, banco criado
 * no SQL Server 2000 e nunca atualizado. Não há imagem de container capaz de abri-lo — o SQL
 * Server para Linux só existe de 2017 em diante, e mesmo ele só anexa banco de 2008 (655) para
 * cima.
 *
 * <p>Sem o detector o worker gastava um attach, a cópia do {@code .LDF} e o download da imagem
 * 2025 (~1 GB) para terminar no mesmo erro — porque o texto do Msg 950 contém "upgrade" e
 * "not supported" e era classificado como <i>banco mais novo que a imagem</i>, que é o oposto.
 */
class DetectorMdfTest {

    private static final int PAGINA = 8192;
    private static final int OFFSET_VERSAO = 0x64;

    /** Monta um arquivo com a forma de um MDF: 10 páginas, versão gravada na boot page. */
    private File mdfCom(Path dir, String nome, int dbiVersion, int dbiCreateVersion) throws Exception {
        File f = dir.resolve(nome).toFile();
        try (RandomAccessFile raf = new RandomAccessFile(f, "rw")) {
            raf.setLength(10L * PAGINA);
            raf.seek(9L * PAGINA + OFFSET_VERSAO);
            raf.write(new byte[] {
                (byte) (dbiVersion & 0xFF),       (byte) ((dbiVersion >> 8) & 0xFF),
                (byte) (dbiCreateVersion & 0xFF), (byte) ((dbiCreateVersion >> 8) & 0xFF)
            });
        }
        return f;
    }

    @Test
    void le_a_versao_539_do_sql_server_2000(@TempDir Path dir) throws Exception {
        File f = mdfCom(dir, "SYSMARKET_Data.MDF", 539, 539);
        assertEquals(539, DetectorMdf.versaoDoArquivo(f));
        assertEquals("SQL Server 2000", DetectorMdf.nome(539));
        assertTrue(DetectorMdf.antigoDemais(539), "2000 não abre em container nenhum");
    }

    @Test
    void banco_de_2008_em_diante_passa(@TempDir Path dir) throws Exception {
        assertFalse(DetectorMdf.antigoDemais(655), "2008 é o piso das imagens");
        assertFalse(DetectorMdf.antigoDemais(957), "2022 é a própria imagem");
        File f = mdfCom(dir, "novo.MDF", 904, 904);
        assertEquals(904, DetectorMdf.versaoDoArquivo(f));
        assertFalse(DetectorMdf.antigoDemais(DetectorMdf.versaoDoArquivo(f)));
    }

    /**
     * Banco criado numa versão velha e já atualizado por um servidor mais novo: o que vale é a
     * versão ATUAL. Lemos os dois campos e usamos o maior, então não importa qual vem primeiro.
     */
    @Test
    void banco_ja_atualizado_vale_pela_versao_atual(@TempDir Path dir) throws Exception {
        File f = mdfCom(dir, "atualizado.MDF", 904, 539);
        assertEquals(904, DetectorMdf.versaoDoArquivo(f));
        assertFalse(DetectorMdf.antigoDemais(904), "foi criado no 2000 mas hoje é 2019: abre");
    }

    /**
     * Offset errado ou arquivo que não é MDF não pode barrar nada: devolve 0 e o attach decide.
     * É de propósito — melhor o erro do engine do que um palpite recusando arquivo bom.
     */
    @Test
    void valor_desconhecido_nao_barra_o_arquivo(@TempDir Path dir) throws Exception {
        File f = mdfCom(dir, "estranho.MDF", 12345, 12345);
        assertEquals(0, DetectorMdf.versaoDoArquivo(f), "fora da tabela = não sei");
        assertFalse(DetectorMdf.antigoDemais(0), "não sei nunca barra");
    }

    @Test
    void arquivo_pequeno_demais_ou_ausente_nao_barra(@TempDir Path dir) throws Exception {
        File curto = dir.resolve("curto.MDF").toFile();
        try (RandomAccessFile raf = new RandomAccessFile(curto, "rw")) { raf.setLength(1024); }
        assertEquals(0, DetectorMdf.versaoDoArquivo(curto), "nem chega na boot page");
        assertEquals(0, DetectorMdf.versaoDoArquivo(dir.resolve("naoexiste.MDF").toFile()));
        assertEquals(0, DetectorMdf.versaoDoArquivo(null));
    }

    /** O recado tem de dizer o que pedir ao setor, não repetir o Msg 950. */
    @Test
    void o_recado_diz_o_que_pedir(@TempDir Path dir) {
        String r = DetectorMdf.recadoAntigoDemais(539);
        assertTrue(r.contains("SQL Server 2000"), "nomeia o produto da origem");
        assertTrue(r.contains("539"), "e a versão de formato, para conferir no arquivo");
        assertTrue(r.contains(".BAK"), "diz o que pedir: um .BAK de 2008+");
        assertTrue(r.contains("2008"), "e qual o piso");
    }
}
