package br.com.lcsistemas.syspdv.unificador;

import br.com.lcsistemas.syspdv.unificador.modelo.AlocacaoProposta;
import br.com.lcsistemas.syspdv.unificador.modelo.DumpInspecionado;
import br.com.lcsistemas.syspdv.unificador.modelo.EmpresaEncontrada;
import br.com.lcsistemas.syspdv.unificador.modelo.EstadoEmpresa;
import br.com.lcsistemas.syspdv.unificador.modelo.LocalEstoqueEncontrado;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Propõe e valida o destino de cada filial.
 *
 * O sistema propõe; quem decide é o operador. A proposta reaproveita empresas
 * cadastradas e vazias e nunca toca em empresa com movimento.
 */
public final class AlocadorEmpresa {

    /** A empresa 1 é sempre a matriz e nunca recebe uma filial — salvo saída de migração. */
    private static final int ID_EMPRESA_MATRIZ = 1;

    /** Local de estoque da empresa 1 num arquivo de importação: o LC cria o 1. */
    private static final int LOCAL_PADRAO = 1;

    private AlocadorEmpresa() {}

    public static List<AlocacaoProposta> propor(DumpInspecionado matriz,
                                                List<DumpInspecionado> filiais) {
        List<AlocacaoProposta> propostas = new ArrayList<AlocacaoProposta>();
        Set<Integer> jaUsados = new HashSet<Integer>();

        for (DumpInspecionado filial : filiais) {
            // Saida de migracao: nao ha' empresa para alocar nem slot para procurar.
            // As lojas entram TODAS na empresa 1 — o pedido e' unificar o cadastro, e
            // quem cria empresa e local de estoque e' o LC, na instalacao.
            if (matriz.isSemCadastroEmpresa()) {
                propostas.add(new AlocacaoProposta(filial.getSchema(), ID_EMPRESA_MATRIZ,
                        Integer.valueOf(LOCAL_PADRAO), false, false,
                        "saida de migracao: o cadastro entra todo na empresa 1"));
                continue;
            }

            EmpresaEncontrada vaga = proximaVaga(matriz, jaUsados);

            int     idEmpresa;
            boolean criarEmpresa;
            String  motivo;

            if (vaga != null) {
                idEmpresa    = vaga.getId();
                criarEmpresa = false;
                motivo       = "empresa " + idEmpresa + " esta cadastrada e sem movimento";
            } else {
                idEmpresa    = proximoIdLivre(matriz, jaUsados);
                criarEmpresa = true;
                motivo       = "nenhum slot vazio disponivel; empresa " + idEmpresa + " sera criada";
            }

            jaUsados.add(Integer.valueOf(idEmpresa));

            Optional<LocalEstoqueEncontrado> local = matriz.localAtivoDaEmpresa(idEmpresa);
            Integer idLocal    = local.isPresent() ? Integer.valueOf(local.get().getId()) : null;
            boolean criarLocal = !local.isPresent();

            propostas.add(new AlocacaoProposta(filial.getSchema(), idEmpresa, idLocal,
                    criarEmpresa, criarLocal, motivo));
        }
        return propostas;
    }

    /** Menor empresa cadastrada, sem movimento, ainda não prometida a outra filial. */
    private static EmpresaEncontrada proximaVaga(DumpInspecionado matriz, Set<Integer> jaUsados) {
        EmpresaEncontrada melhor = null;
        for (EmpresaEncontrada e : matriz.getEmpresas()) {
            if (e.getId() == ID_EMPRESA_MATRIZ) continue;
            if (e.getEstado() != EstadoEmpresa.CADASTRADA_VAZIA) continue;
            if (jaUsados.contains(Integer.valueOf(e.getId()))) continue;
            if (melhor == null || e.getId() < melhor.getId()) melhor = e;
        }
        return melhor;
    }

    /** Primeiro id que não existe na matriz nem foi prometido nesta rodada. */
    private static int proximoIdLivre(DumpInspecionado matriz, Set<Integer> jaUsados) {
        Set<Integer> ocupados = new HashSet<Integer>(jaUsados);
        for (EmpresaEncontrada e : matriz.getEmpresas()) {
            ocupados.add(Integer.valueOf(e.getId()));
        }
        int id = 2;
        while (ocupados.contains(Integer.valueOf(id))) id++;
        return id;
    }

    /**
     * Confere o mapa que o operador editou. Lista vazia significa aceitável.
     * O operador ajusta a proposta; não a contradiz.
     */
    public static List<String> validar(DumpInspecionado matriz, List<AlocacaoProposta> escolhas) {
        List<String> erros  = new ArrayList<String>();
        Set<Integer> vistos = new HashSet<Integer>();

        for (AlocacaoProposta a : escolhas) {
            Integer id = Integer.valueOf(a.getIdEmpresa());

            // Numa saida de migracao a empresa 1 e' o destino certo: e' o unico
            // numero que existe no arquivo, e o pedido e' juntar o cadastro.
            if (matriz.isSemCadastroEmpresa()) {
                if (a.getIdEmpresa() != ID_EMPRESA_MATRIZ) {
                    erros.add("Este arquivo e' saida de migracao: o cadastro de "
                            + a.getSchemaFilial() + " tem que entrar na empresa 1.");
                }
                continue;
            }

            if (a.getIdEmpresa() == ID_EMPRESA_MATRIZ) {
                erros.add("A filial " + a.getSchemaFilial()
                        + " foi apontada para a empresa 1, que e a matriz.");
                continue;
            }

            if (!vistos.add(id)) {
                erros.add("A empresa " + a.getIdEmpresa()
                        + " foi escolhida por mais de uma filial.");
                continue;
            }

            for (EmpresaEncontrada e : matriz.getEmpresas()) {
                if (e.getId() == a.getIdEmpresa() && e.getEstado() == EstadoEmpresa.EM_USO) {
                    erros.add("A empresa " + e.getId() + " (" + e.getRazaoSocial()
                            + ") esta em uso: " + e.getTotalMovimento()
                            + " registros de movimento. Escolha outra empresa para "
                            + a.getSchemaFilial() + ".");
                }
            }
        }
        return erros;
    }
}
