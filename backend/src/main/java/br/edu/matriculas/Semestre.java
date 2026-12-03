package br.edu.matriculas;

import java.time.Instant;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("semestres")
record Semestre(
        @Id String codigo, @Version Long versao, Instant inicio, Instant fim,
        boolean encerrado, List<Oferta> ofertas, List<Matricula> matriculas,
        List<Cobranca> cobrancas) {

    enum Situacao { PREVISTA, ATIVA, CANCELADA }
    enum Opcao { OBRIGATORIA, OPTATIVA }

    record Oferta(String disciplina, String nome, String professor, Situacao situacao) {}
    record Matricula(String aluno, String disciplina, Opcao opcao) {}
    record Cobranca(String aluno, Instant confirmadaEm, List<String> disciplinas) {}

    boolean aberto(Instant agora) {
        return !encerrado && !agora.isBefore(inicio) && agora.isBefore(fim);
    }

    long inscritos(String disciplina) {
        return matriculas.stream().filter(m -> m.disciplina().equals(disciplina)).count();
    }
}
