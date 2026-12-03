import { useEffect, useState } from 'react';
import { api, situacoes } from './api';

export default function Professor({ falha }) {
  const [turmas, setTurmas] = useState(null);

  useEffect(() => {
    api('/professor/turmas').then(setTurmas).catch(falha);
  }, []);

  return (
    <section>
      <h2>Minhas turmas</h2>
      {!turmas?.length && <p>{turmas ? 'Nenhuma turma atribuída.' : 'Carregando turmas…'}</p>}
      {turmas?.map(({ semestre, oferta, alunos }) => (
        <article className="painel" key={semestre + oferta.disciplina}>
          <h3>{oferta.nome} · {semestre}</h3>
          <p>{situacoes[oferta.situacao]} · {alunos.length} alunos</p>
          {alunos.length ? <ul>{alunos.map(aluno => <li key={aluno.login}>{aluno.nome} ({aluno.login})</li>)}</ul>
            : <p>Nenhum aluno matriculado.</p>}
        </article>
      ))}
    </section>
  );
}
