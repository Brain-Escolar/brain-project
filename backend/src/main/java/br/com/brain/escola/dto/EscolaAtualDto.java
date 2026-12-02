package br.com.brain.escola.dto;

/**
 * A escola de quem está logado: o nome, a cor (#RRGGBB) e a logomarca que o
 * sistema mostra. logoUrl é um link temporário do S3, nulo quando a escola não
 * enviou logomarca.
 */
public record EscolaAtualDto(String codigo, String nome, String cor, String logoUrl) {}
