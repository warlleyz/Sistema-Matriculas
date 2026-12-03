package br.edu.matriculas;

import java.security.Principal;
import java.util.List;

import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/professor")
class ProfessorController {
    private final MongoTemplate banco;

    ProfessorController(MongoTemplate banco) {
        this.banco = banco;
    }

    record Turma(String semestre, Semestre.Oferta oferta, List<Usuario.Resumo> alunos) {}

    @GetMapping("/turmas")
    List<Turma> turmas(Principal principal) {
        return banco.findAll(Semestre.class).stream()
                .flatMap(s -> s.ofertas().stream()
                        .filter(o -> o.professor().equals(principal.getName()))
                        .map(o -> new Turma(s.codigo(), o, s.matriculas().stream()
                                .filter(m -> m.disciplina().equals(o.disciplina()))
                                .map(m -> banco.findById(m.aluno(), Usuario.class))
                                .map(Usuario::resumo).toList())))
                .toList();
    }
}
