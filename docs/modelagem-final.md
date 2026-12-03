# Modelagem final

## Diagrama de casos de uso

```mermaid
flowchart LR
    S[Secretaria] --> C([Manter usuários e catálogo])
    S --> O([Publicar ofertas e período])
    S --> F([Encerrar período])
    S --> N([Consultar cobranças])
    A[Aluno] --> M([Inscrever ou cancelar])
    A --> R([Confirmar matrícula])
    P[Professor] --> T([Listar alunos das próprias turmas])
    R --> B([Registrar notificação de cobrança])
    F --> B
    S & A & P --> L([Entrar com login e senha])
```

A confirmação registra a seleção do aluno no módulo de cobranças do protótipo. Alterações posteriores à confirmação geram uma atualização. O fechamento automático ou manual reavalia as ofertas e registra a seleção válida de cada aluno.

## Diagrama de classes

```mermaid
classDiagram
    class Usuario {
        String login
        String nome
        String senhaHash
        Perfil perfil
        resumo()
    }
    class Curso {
        String codigo
        String nome
        int creditos
        List~String~ disciplinas
    }
    class Disciplina {
        String codigo
        String nome
    }
    class Semestre {
        String codigo
        Long versao
        Instant inicio
        Instant fim
        boolean encerrado
        aberto(agora)
        inscritos(disciplina)
    }
    class Oferta {
        String disciplina
        String nome
        String professor
        Situacao situacao
    }
    class Matricula {
        String aluno
        String disciplina
        Opcao opcao
    }
    class Cobranca {
        String aluno
        Instant confirmadaEm
        List~String~ disciplinas
    }
    class MatriculaService {
        buscar(codigo)
        alterar(codigo, aluno, disciplina, opcao)
        confirmar(codigo, aluno)
        encerrar(codigo)
    }
    Curso "0..*" --> "1..*" Disciplina : códigos
    Semestre "1" *-- "1..*" Oferta
    Semestre "1" *-- "0..*" Matricula
    Semestre "1" *-- "0..*" Cobranca
    Oferta --> Disciplina : código
    Oferta --> Usuario : professor
    Matricula --> Usuario : aluno
    Matricula --> Oferta : disciplina no semestre
    Cobranca --> Usuario : aluno
    MatriculaService ..> Semestre
```

## Diagrama de arquitetura

```mermaid
flowchart TD
    UI[React e Vite] -->|HTTP e JSON| SEC[Spring Security]
    SEC --> AL[AlunoController]
    SEC --> PR[ProfessorController]
    SEC --> SE[SecretariaController]
    SEC --> SS[SessaoController]
    AL & SE --> MS[MatriculaService]
    PR & SE & SS & MS --> DB[(MongoDB Atlas)]
```

## Alterações da análise para a implementação

| Modelo inicial | Implementação |
| --- | --- |
| Usuário com senha para login | Senha armazenada como hash BCrypt. Sessão HTTP e permissões por perfil no Spring Security. |
| Matrícula responsável pela confirmação e pelo cancelamento | `MatriculaService` valida o período, os limites, a capacidade e a confirmação. O documento do semestre é versionado para impedir que duas gravações concorrentes ocupem a mesma vaga. |
| Disciplina associada ao semestre | `Oferta` guarda o professor, o nome publicado e a situação da disciplina naquele semestre. O catálogo do curso permanece independente da oferta. |
| Notificação ao sistema de cobranças | `Cobranca` registra cada mudança de seleção no histórico do semestre, disponível à secretaria. O módulo de cobranças é simulado no protótipo. |
| Encerramento pela secretaria | A secretaria pode encerrar após a data final. O processamento agendado aplica a mesma regra aos períodos vencidos. |
