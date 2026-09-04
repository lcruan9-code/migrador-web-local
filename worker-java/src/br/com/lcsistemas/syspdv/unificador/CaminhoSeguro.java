package br.com.lcsistemas.syspdv.unificador;

import java.nio.file.Path;

/**
 * Resolucao segura de nome de arquivo dentro de um diretorio controlado pelo
 * servidor (o diretorio de upload de um job).
 *
 * O cliente nunca escolhe um CAMINHO — apenas um NOME de arquivo, que e
 * sanitizado e resolvido contra o diretorio base. Se o resultado escapar do
 * diretorio base (por sanitizacao insuficiente, link simbolico, etc.), a
 * resolucao falha em vez de devolver um caminho fora do diretorio do job.
 */
public final class CaminhoSeguro {

    private CaminhoSeguro() {}

    /** Resolve um nome de arquivo DENTRO do diretório do job, ou null se escapar. */
    public static Path resolverDentroDe(Path base, String nomeInformado) {
        if (base == null || nomeInformado == null) return null;

        String safeName = nomeInformado.replaceAll("[^\\w.\\-]", "_");
        if (safeName.isEmpty()) return null;

        Path baseNormalizada = base.normalize();
        Path resolvido = baseNormalizada.resolve(safeName).normalize();

        if (!resolvido.startsWith(baseNormalizada)) return null;

        return resolvido;
    }
}
