package br.com.brain.escola.dto;

/**
 * Dados minimos da escola para o seletor da tela de login (rota publica). A cor
 * (#RRGGBB) vai junto para o login ja aparecer na cor da escola escolhida.
 */
public record EscolaLoginDto(String codigo, String nome, String cor) {}
