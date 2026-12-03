# Modelagem inicial

## Casos de uso

| Ator | Caso de uso | Resultado |
| --- | --- | --- |
| Aluno, professor e secretaria | Autenticar-se | O usuário entra com login e senha e acessa sua área. |
| Secretaria | Manter cadastros e publicar currículo | O semestre recebe disciplinas, professores e datas de matrícula. |
| Aluno | Fazer ou cancelar inscrição | A escolha é registrada durante o período de matrícula. |
| Aluno | Confirmar matrícula | O sistema de cobranças recebe as disciplinas escolhidas. |
| Secretaria | Encerrar período | Disciplinas abaixo do mínimo são canceladas. |
| Professor | Consultar turma | O professor visualiza os alunos de suas disciplinas. |

```mermaid
flowchart LR
    S[Secretaria] --> C([Publicar currículo])
    S --> F([Encerrar período])
    A[Aluno] --> M([Gerenciar inscrição])
    A --> R([Confirmar matrícula])
    R --> B[Sistema de cobranças]
    P[Professor] --> T([Consultar turma])
    S & A & P --> L([Autenticar-se])
```

## Diagrama de classes

```mermaid
classDiagram
    class Usuario {
        login
        nome
        senha
        perfil
    }
    class Curso {
        nome
        creditos
    }
    class Disciplina {
        codigo
        nome
    }
    class Semestre {
        inicio
        fim
        encerrar()
    }
    class Oferta {
        situacao
    }
    class Matricula {
        opcao
        confirmar()
        cancelar()
    }
    class Cobranca {
        disciplinas
    }
    Curso "1..*" --> "1..*" Disciplina
    Semestre "1" *-- "1..*" Oferta
    Oferta --> Disciplina
    Oferta --> Usuario : professor
    Matricula --> Oferta
    Matricula --> Usuario : aluno
    Matricula ..> Cobranca : gera
```
