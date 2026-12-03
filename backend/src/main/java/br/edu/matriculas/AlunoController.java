package br.edu.matriculas;

import java.security.Principal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/aluno")
class AlunoController {
    private final MatriculaService matriculas;

    AlunoController(MatriculaService matriculas) {
        this.matriculas = matriculas;
    }

    record Escolha(Semestre.Opcao opcao) {}

    @GetMapping("/semestres")
    List<MatriculaService.ResumoSemestre> semestres() {
        return matriculas.semestres();
    }

    @GetMapping("/semestres/{codigo}/matriculas")
    List<Semestre.Matricula> inscricoes(@PathVariable String codigo, Principal principal) {
        return matriculas.inscricoes(codigo, principal.getName());
    }

    @PutMapping("/semestres/{codigo}/matriculas/{disciplina}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void inscrever(@PathVariable String codigo, @PathVariable String disciplina,
            @RequestBody Escolha dados, Principal principal) {
        ApiErro.exigir(dados.opcao() != null, "Selecione a opção da disciplina.");
        matriculas.alterar(codigo, principal.getName(), disciplina, dados.opcao());
    }

    @DeleteMapping("/semestres/{codigo}/matriculas/{disciplina}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void cancelar(@PathVariable String codigo, @PathVariable String disciplina, Principal principal) {
        matriculas.alterar(codigo, principal.getName(), disciplina, null);
    }

    @PostMapping("/semestres/{codigo}/confirmar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void confirmar(@PathVariable String codigo, Principal principal) {
        matriculas.confirmar(codigo, principal.getName());
    }
}
