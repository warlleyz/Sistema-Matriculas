package br.edu.matriculas;

import java.util.Map;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
class ApiErro {
    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Map<String, String>> regra(ResponseStatusException erro) {
        return ResponseEntity.status(erro.getStatusCode()).body(Map.of("mensagem", erro.getReason()));
    }

    @ExceptionHandler({DuplicateKeyException.class, OptimisticLockingFailureException.class})
    ResponseEntity<Map<String, String>> conflito() {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("mensagem", "O registro já existe ou mudou. Atualize a página e tente novamente."));
    }

    static void exigir(boolean condicao, String mensagem) {
        if (!condicao) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, mensagem);
        }
    }

    static <T> T encontrar(T valor, String mensagem) {
        if (valor == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, mensagem);
        }
        return valor;
    }

    static boolean preenchido(String campo) {
        return campo != null && !campo.isBlank();
    }
}
