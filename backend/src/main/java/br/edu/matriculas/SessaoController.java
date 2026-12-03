package br.edu.matriculas;

import java.security.Principal;

import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SessaoController {
    private final MongoTemplate banco;

    SessaoController(MongoTemplate banco) {
        this.banco = banco;
    }

    @GetMapping("/api/csrf")
    CsrfToken csrf(CsrfToken token) {
        return token;
    }

    @GetMapping("/api/sessao")
    Usuario.Resumo sessao(Principal principal) {
        return banco.findById(principal.getName(), Usuario.class).resumo();
    }
}
