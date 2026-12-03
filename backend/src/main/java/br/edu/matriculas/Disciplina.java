package br.edu.matriculas;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("disciplinas")
record Disciplina(@Id String codigo, String nome) {}
