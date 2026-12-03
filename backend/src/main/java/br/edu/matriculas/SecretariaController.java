package br.edu.matriculas;

import static br.edu.matriculas.ApiErro.*;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;

import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/secretaria")
class SecretariaController {
    private final MongoTemplate banco;
    private final PasswordEncoder senhas;
    private final MatriculaService matriculas;

    SecretariaController(MongoTemplate banco, PasswordEncoder senhas, MatriculaService matriculas) {
        this.banco = banco;
        this.senhas = senhas;
        this.matriculas = matriculas;
    }

    record Cadastro(String login, String nome, String senha, Usuario.Perfil perfil) {}
    record CriarSemestre(String codigo, Instant inicio, Instant fim, List<OfertaInput> ofertas) {}
    record OfertaInput(String disciplina, String professor) {}

    @GetMapping("/usuarios")
    List<Usuario.Resumo> usuarios() {
        return banco.findAll(Usuario.class).stream().map(Usuario::resumo).toList();
    }

    @PutMapping("/usuarios")
    Usuario.Resumo salvarUsuario(@RequestBody Cadastro dados) {
        exigir(preenchido(dados.login()) && preenchido(dados.nome()), "Informe login e nome.");
        exigir(dados.login().matches("[a-zA-Z0-9._-]{1,50}"), "Use somente letras, números, pontos, traços ou sublinhados no login.");
        exigir(dados.perfil() == Usuario.Perfil.ALUNO || dados.perfil() == Usuario.Perfil.PROFESSOR,
                "Escolha aluno ou professor.");
        Usuario atual = banco.findById(dados.login(), Usuario.class);
        exigir(atual == null || atual.perfil() == dados.perfil(), "O login já pertence a outro perfil.");
        String senha = dados.senha();
        if (atual != null && (senha == null || senha.isEmpty())) {
            return banco.save(new Usuario(dados.login(), dados.nome().trim(), atual.senhaHash(), atual.perfil())).resumo();
        }
        exigir(senha != null && senha.length() >= 8
                && senha.getBytes(StandardCharsets.UTF_8).length <= 72, "Informe uma senha de 8 a 72 bytes.");
        Usuario usuario = new Usuario(dados.login(), dados.nome().trim(), senhas.encode(senha), dados.perfil());
        return (atual == null ? banco.insert(usuario) : banco.save(usuario)).resumo();
    }

    @GetMapping("/disciplinas")
    List<Disciplina> disciplinas() {
        return banco.findAll(Disciplina.class);
    }

    @PutMapping("/disciplinas")
    Disciplina salvarDisciplina(@RequestBody Disciplina disciplina) {
        exigir(preenchido(disciplina.codigo()) && preenchido(disciplina.nome()), "Informe código e nome.");
        String codigo = disciplina.codigo().trim();
        exigir(codigo.matches("[a-zA-Z0-9._-]{1,40}") && !codigo.equals(".") && !codigo.equals(".."),
                "Use de 1 a 40 letras, números, pontos, traços ou sublinhados no código da disciplina.");
        return banco.save(new Disciplina(codigo, disciplina.nome().trim()));
    }

    @GetMapping("/cursos")
    List<Curso> cursos() {
        return banco.findAll(Curso.class);
    }

    @PutMapping("/cursos")
    Curso salvarCurso(@RequestBody Curso curso) {
        exigir(preenchido(curso.codigo()) && preenchido(curso.nome()) && curso.creditos() > 0,
                "Informe código, nome e créditos positivos.");
        exigir(curso.disciplinas() != null && !curso.disciplinas().isEmpty(), "Selecione as disciplinas do curso.");
        for (String codigo : curso.disciplinas()) {
            exigir(preenchido(codigo) && banco.findById(codigo, Disciplina.class) != null, "Disciplina inválida.");
        }
        return banco.save(new Curso(curso.codigo().trim(), curso.nome().trim(), curso.creditos(),
                curso.disciplinas().stream().distinct().toList()));
    }

    @PostMapping("/semestres")
    MatriculaService.ResumoSemestre criarSemestre(@RequestBody CriarSemestre dados) {
        exigir(dados.codigo() != null && dados.codigo().matches("[0-9]{4}-[12]"), "Use o formato AAAA-1 ou AAAA-2.");
        exigir(dados.inicio() != null && dados.fim() != null && dados.inicio().isBefore(dados.fim()),
                "Informe um período de matrícula válido.");
        exigir(dados.ofertas() != null && !dados.ofertas().isEmpty(), "Adicione pelo menos uma oferta.");
        var codigos = new HashSet<String>();
        var ofertas = dados.ofertas().stream().map(entrada -> {
            exigir(entrada != null && preenchido(entrada.disciplina()) && preenchido(entrada.professor())
                    && codigos.add(entrada.disciplina()), "Informe disciplina e professor sem repetir disciplinas.");
            Disciplina disciplina = encontrar(banco.findById(entrada.disciplina(), Disciplina.class), "Disciplina ausente.");
            Usuario professor = banco.findById(entrada.professor(), Usuario.class);
            exigir(professor != null && professor.perfil() == Usuario.Perfil.PROFESSOR, "Professor inválido.");
            return new Semestre.Oferta(disciplina.codigo(), disciplina.nome(), professor.login(), Semestre.Situacao.PREVISTA);
        }).toList();
        return matriculas.resumo(banco.insert(new Semestre(dados.codigo(), null, dados.inicio(), dados.fim(),
                false, ofertas, List.of(), List.of())));
    }

    @GetMapping("/semestres")
    List<MatriculaService.ResumoSemestre> semestres() {
        return matriculas.semestres();
    }

    @PostMapping("/semestres/{codigo}/encerrar")
    MatriculaService.ResumoSemestre encerrar(@PathVariable String codigo) {
        return matriculas.resumo(matriculas.encerrar(codigo));
    }

    @GetMapping("/semestres/{codigo}/cobrancas")
    List<Semestre.Cobranca> cobrancas(@PathVariable String codigo) {
        return matriculas.buscar(codigo).cobrancas();
    }
}
