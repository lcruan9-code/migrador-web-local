package br.com.lcsistemas.syspdv.unificador.modelo;

/** Situação de uma empresa encontrada num dump, do ponto de vista da alocação. */
public enum EstadoEmpresa {
    /** Tem movimento. Nunca pode receber uma filial. */
    EM_USO,
    /** Existe na tabela `empresa` sem nenhum movimento. Pode ser reaproveitada. */
    CADASTRADA_VAZIA,
    /** O id não existe. A empresa será criada. */
    LIVRE
}
