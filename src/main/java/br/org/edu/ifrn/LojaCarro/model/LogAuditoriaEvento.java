package br.org.edu.ifrn.LojaCarro.model;

import java.time.LocalDateTime;

public record LogAuditoriaEvento(String acao, String entidade, LocalDateTime dataHora) {
}
