# Sistema de Matrículas

<picture><img src="docs/logo.png" width="76" height="76" alt="Marca do Sistema de Matrículas" /></picture>

Protótipo para uma universidade organizar a oferta de disciplinas por semestre e acompanhar as matrículas de alunos. Desenvolvido para o Laboratório 03 de Desenvolvimento e Integração de Aplicações Web (DIAW), na PUC Minas.

## Índice

- [Funcionalidades e histórias de usuário](#funcionalidades-e-histórias-de-usuário)
- [Tecnologias](#tecnologias)
- [Arquitetura e UML](#arquitetura-e-uml)
- [Instalação e execução](#instalação-e-execução)
- [Estrutura de pastas](#estrutura-de-pastas)
- [Demonstração e testes](#demonstração-e-testes)
- [Referências e autoria](#referências-e-autoria)

## Funcionalidades e histórias de usuário

| História | Critérios de aceite |
| --- | --- |
| Como usuário, quero entrar com login e senha para acessar meu painel. | O sistema valida a senha e restringe as funções ao perfil autenticado. |
| Como integrante da secretaria, quero cadastrar e atualizar cursos, disciplinas, alunos e professores. | Um curso tem nome, créditos e uma lista de disciplinas. O registro de aluno ou professor pode ser atualizado pelo login já existente. |
| Como integrante da secretaria, quero publicar o currículo de um semestre. | Cada oferta tem disciplina e professor, e o semestre tem datas de início e fim das matrículas. |
| Como aluno, quero escolher e cancelar disciplinas no prazo. | São permitidas até quatro obrigatórias, duas optativas e uma inscrição por disciplina. Cada oferta comporta até 60 alunos. |
| Como aluno, quero confirmar a matrícula para comunicar as escolhas às cobranças. | A confirmação gera uma notificação com a lista de disciplinas. Repetir a confirmação sem mudanças preserva o registro existente. |
| Como integrante da secretaria, quero concluir as matrículas para definir as turmas. | Com três ou mais inscritos, a oferta fica ativa. Com menos de três, é cancelada e as inscrições nela são removidas. |
| Como professor, quero consultar os alunos inscritos nas minhas disciplinas. | A lista apresenta exclusivamente as turmas atribuídas ao professor autenticado. |

As optativas são registradas na categoria escolhida pelo aluno. O módulo de cobranças do protótipo recebe notificações persistidas no MongoDB, acessíveis no painel da secretaria. O fechamento também registra ajustes quando uma disciplina deixa de ser ofertada.

## Tecnologias

- Back-end com Java JDK 25, Spring Boot 4.0.6, Spring Security e Maven
- Front-end com React 19 e Vite 7
- Persistência no MongoDB Atlas

## Arquitetura e UML

| Versão | Conteúdo |
| --- | --- |
| [Modelagem inicial](docs/modelagem-inicial.md) | Casos de uso e diagrama conceitual de classes. |
| [Modelagem final](docs/modelagem-final.md) | Casos de uso, classes, arquitetura e comparação com a proposta inicial. |

## Instalação e execução

### Pré-requisitos

- JDK 25, Maven 3.9+, Node.js 22.12+ e npm
- Cluster no MongoDB Atlas, usuário de banco com leitura e escrita no banco da aplicação e IP autorizado em **Network Access**

Clone o repositório e abra dois terminais na pasta do projeto.

### Back-end

No PowerShell:

```powershell
$env:MONGODB_URI = "mongodb+srv://<usuario>:<senha>@<cluster>.mongodb.net/?retryWrites=true&w=majority"
$env:MONGODB_DATABASE = "matriculas"
$env:SECRETARIA_SENHA = "<senha inicial de pelo menos 8 caracteres>"
cd backend
mvn spring-boot:run
```

No Linux ou macOS, exporte as mesmas variáveis com `export NOME="valor"` antes de rodar o Maven. O login inicial é `secretaria` e pode ser escolhido pela variável `SECRETARIA_USUARIO`. A senha inicial é usada na criação da conta e deve ter de 8 a 72 bytes. Se a conta já existir, a senha armazenada será usada.

### Front-end

```bash
cd frontend
npm ci
npm run dev
```

Abra [http://localhost:5173](http://localhost:5173). O Vite encaminha as requisições de API para o back-end na porta 8080.

## Estrutura de pastas

| Caminho | Conteúdo |
| --- | --- |
| `backend/` | Configuração Maven, modelos, rotas, autenticação e regras de matrícula. |
| `frontend/` | Telas de login, secretaria, aluno e professor. |
| `docs/` | Diagramas e comparação entre as versões da modelagem. |

## Demonstração e testes

1. Entre como secretaria. Cadastre um professor, três alunos, duas disciplinas e um curso.
2. Publique um semestre com o período aberto e vincule o professor às ofertas.
3. Entre com os três alunos, matricule todos na primeira disciplina e apenas um na segunda. Confirme as matrículas e consulte as notificações pela secretaria.
4. Entre como professor e confira os alunos de cada turma.
5. Após o fim do período, aguarde o fechamento automático ou encerre pela secretaria. A primeira disciplina deve ficar ativa e a segunda, cancelada. Confira o ajuste nas cobranças.
6. Tente inscrever ou cancelar depois do prazo para verificar o bloqueio.

Para verificar os builds, use `mvn package` no back-end e `npm run build` no front-end após instalar as dependências.

## Referências e autoria

- Warlley Silva Baião Braga
- Disciplina DIAW, Prof. João Paulo Carneiro Aramuni, PUC Minas
- [Template de README da disciplina](https://github.com/joaopauloaramuni/desenvolvimento-e-integracao-de-aplicacoes-web/blob/main/TEMPLATES/template_README.md)
- [Spring Boot](https://docs.spring.io/spring-boot/4.0/), [React](https://react.dev/), [Vite](https://vite.dev/) e [MongoDB Atlas](https://www.mongodb.com/docs/atlas/)
