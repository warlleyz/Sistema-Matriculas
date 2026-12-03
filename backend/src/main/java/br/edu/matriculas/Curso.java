package br.edu.matriculas;

import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("cursos")
record Curso(@Id String codigo, String nome, int creditos, List<String> disciplinas) {}
