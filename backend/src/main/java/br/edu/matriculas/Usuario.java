package br.edu.matriculas;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("usuarios")
record Usuario(@Id String login, String nome, String senhaHash, Perfil perfil) {
    enum Perfil { SECRETARIA, ALUNO, PROFESSOR }
    record Resumo(String login, String nome, Perfil perfil) {}

    Resumo resumo() {
        return new Resumo(login, nome, perfil);
    }
}
