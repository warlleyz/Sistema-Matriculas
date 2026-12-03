package br.edu.matriculas;

import static br.edu.matriculas.ApiErro.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
class MatriculaService {
    static final int VAGAS = 60;
    static final int MINIMO = 3;

    record OfertaResumo(String disciplina, String nome, String professor, Semestre.Situacao situacao, long inscritos) {}
    record ResumoSemestre(String codigo, Instant inicio, Instant fim, boolean aberto,
            boolean encerrado, List<OfertaResumo> ofertas) {}

    private final MongoTemplate banco;

    MatriculaService(MongoTemplate banco) {
        this.banco = banco;
    }

    Semestre buscar(String codigo) {
        return encontrar(banco.findById(codigo, Semestre.class), "Semestre não encontrado.");
    }

    List<ResumoSemestre> semestres() {
        return banco.findAll(Semestre.class).stream()
                .sorted(Comparator.comparing(Semestre::codigo).reversed()).map(this::resumo).toList();
    }

    ResumoSemestre resumo(Semestre semestre) {
        var ofertas = semestre.ofertas().stream().map(o -> new OfertaResumo(
                o.disciplina(), o.nome(), o.professor(), o.situacao(), semestre.inscritos(o.disciplina()))).toList();
        return new ResumoSemestre(semestre.codigo(), semestre.inicio(), semestre.fim(),
                semestre.aberto(Instant.now()), semestre.encerrado(), ofertas);
    }

    List<Semestre.Matricula> inscricoes(String codigo, String aluno) {
        return buscar(codigo).matriculas().stream().filter(m -> m.aluno().equals(aluno)).toList();
    }

    void alterar(String codigo, String aluno, String disciplina, Semestre.Opcao opcao) {
        Semestre semestre = buscar(codigo);
        exigir(semestre.aberto(Instant.now()), "O período de matrículas está fechado.");
        exigir(semestre.ofertas().stream().anyMatch(o -> o.disciplina().equals(disciplina)),
                "A disciplina não é ofertada neste semestre.");
        var atuais = new ArrayList<>(semestre.matriculas());
        boolean jaInscrito = atuais.removeIf(m -> m.aluno().equals(aluno) && m.disciplina().equals(disciplina));
        if (opcao != null) {
            exigir(jaInscrito || semestre.inscritos(disciplina) < VAGAS, "A disciplina já atingiu 60 vagas.");
            long quantidade = atuais.stream().filter(m -> m.aluno().equals(aluno) && m.opcao() == opcao).count();
            int limite = opcao == Semestre.Opcao.OBRIGATORIA ? 4 : 2;
            exigir(quantidade < limite, "Você atingiu o limite de " + limite + " disciplinas desta opção.");
            atuais.add(new Semestre.Matricula(aluno, disciplina, opcao));
        } else if (!jaInscrito) {
            return;
        }
        var cobrancas = semestre.cobrancas();
        if (cobrancas.stream().anyMatch(c -> c.aluno().equals(aluno))) {
            cobrancas = notificar(cobrancas, atuais, aluno);
        }
        gravar(semestre, false, semestre.ofertas(), atuais, cobrancas);
    }

    void confirmar(String codigo, String aluno) {
        Semestre semestre = buscar(codigo);
        exigir(semestre.aberto(Instant.now()), "O período de matrículas está fechado.");
        exigir(semestre.matriculas().stream().anyMatch(m -> m.aluno().equals(aluno)),
                "Escolha pelo menos uma disciplina.");
        var cobrancas = notificar(semestre.cobrancas(), semestre.matriculas(), aluno);
        if (!cobrancas.equals(semestre.cobrancas())) {
            gravar(semestre, false, semestre.ofertas(), semestre.matriculas(), cobrancas);
        }
    }

    private List<Semestre.Cobranca> notificar(List<Semestre.Cobranca> anteriores,
            List<Semestre.Matricula> matriculas, String aluno) {
        var disciplinas = matriculas.stream().filter(m -> m.aluno().equals(aluno))
                .map(Semestre.Matricula::disciplina).sorted().toList();
        var ultima = anteriores.stream().filter(c -> c.aluno().equals(aluno)).reduce((a, b) -> b);
        if (ultima.isPresent() && ultima.get().disciplinas().equals(disciplinas)) {
            return anteriores;
        }
        var notificacoes = new ArrayList<>(anteriores);
        notificacoes.add(new Semestre.Cobranca(aluno, Instant.now(), disciplinas));
        return notificacoes;
    }

    Semestre encerrar(String codigo) {
        Semestre semestre = buscar(codigo);
        if (semestre.encerrado()) {
            return semestre;
        }
        exigir(!Instant.now().isBefore(semestre.fim()), "Aguarde o fim do período de matrículas.");
        var ofertas = semestre.ofertas().stream().map(o -> new Semestre.Oferta(o.disciplina(), o.nome(),
                o.professor(), semestre.inscritos(o.disciplina()) >= MINIMO
                        ? Semestre.Situacao.ATIVA : Semestre.Situacao.CANCELADA)).toList();
        var ativas = ofertas.stream().filter(o -> o.situacao() == Semestre.Situacao.ATIVA)
                .map(Semestre.Oferta::disciplina).toList();
        var validas = semestre.matriculas().stream().filter(m -> ativas.contains(m.disciplina())).toList();
        var cobrancas = semestre.cobrancas();
        var alunos = semestre.matriculas().stream().map(Semestre.Matricula::aluno).distinct().toList();
        for (String aluno : alunos) {
            if (validas.stream().anyMatch(m -> m.aluno().equals(aluno))
                    || cobrancas.stream().anyMatch(c -> c.aluno().equals(aluno))) {
                cobrancas = notificar(cobrancas, validas, aluno);
            }
        }
        return gravar(semestre, true, ofertas, validas, cobrancas);
    }

    @Scheduled(fixedDelay = 60000)
    void encerrarPeriodosVencidos() {
        var filtro = Query.query(Criteria.where("encerrado").is(false).and("fim").lte(Instant.now()));
        for (Semestre semestre : banco.find(filtro, Semestre.class)) {
            try {
                encerrar(semestre.codigo());
            } catch (OptimisticLockingFailureException e) {
                // O próximo ciclo reavalia o semestre se houve uma gravação concorrente.
            }
        }
    }

    private Semestre gravar(Semestre semestre, boolean encerrado, List<Semestre.Oferta> ofertas,
            List<Semestre.Matricula> matriculas, List<Semestre.Cobranca> cobrancas) {
        return banco.save(new Semestre(semestre.codigo(), semestre.versao(), semestre.inicio(), semestre.fim(),
                encerrado, ofertas, matriculas, cobrancas));
    }
}
