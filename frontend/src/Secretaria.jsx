import { useEffect, useState } from 'react';
import { api, dataLocal, situacoes } from './api';

const base = '/secretaria';
const rotas = ['usuarios', 'disciplinas', 'cursos', 'semestres'];
const perfilNome = { ALUNO: 'Aluno', PROFESSOR: 'Professor', SECRETARIA: 'Secretaria' };

function Disciplinas({ disciplinas, nome = 'disciplinas' }) {
  return <fieldset>
    <legend>Disciplinas</legend>
    {disciplinas.map(disciplina => <label className="check" key={disciplina.codigo}>
      <input type="checkbox" name={nome} value={disciplina.codigo} />{disciplina.nome}
    </label>)}
    {!disciplinas.length && <p>Cadastre uma disciplina primeiro.</p>}
  </fieldset>;
}

export default function Secretaria({ executar, falha, ocupado }) {
  const [dados, setDados] = useState(null);
  const [cobrancas, setCobrancas] = useState(null);

  async function carregar() {
    const listas = await Promise.all(rotas.map(rota => api(base + '/' + rota)));
    setDados(Object.fromEntries(rotas.map((rota, indice) => [rota, listas[indice]])));
  }

  useEffect(() => { carregar().catch(falha); }, []);

  function salvar(evento, rota, transformar = dados => Object.fromEntries(dados), metodo = 'PUT') {
    evento.preventDefault();
    const formulario = evento.currentTarget;
    const campos = new FormData(formulario);
    executar(async () => {
      await api(base + '/' + rota, metodo, transformar(campos));
      formulario.reset();
      await carregar();
    }, 'Registro salvo.');
  }

  function caminho(codigo) {
    return base + '/semestres/' + encodeURIComponent(codigo);
  }

  async function carregarCobrancas(codigo) {
    const registros = await api(caminho(codigo) + '/cobrancas');
    setCobrancas({ codigo, registros });
  }

  if (!dados) return <p role="status">Carregando a secretaria…</p>;

  const professores = dados.usuarios.filter(usuario => usuario.perfil === 'PROFESSOR');

  return (
    <section>
      <h2>Painel da secretaria</h2>
      <div className="grade">
        <form className="painel" onSubmit={e => salvar(e, 'usuarios')}>
          <h3>Alunos e professores</h3>
          <p>Para editar, informe o login e o perfil já cadastrados.</p>
          <label>Login<input name="login" required /></label>
          <label>Nome<input name="nome" required /></label>
          <label>Senha<input name="senha" type="password" autoComplete="new-password" minLength="8"
            placeholder="Obrigatória para novos usuários" /></label>
          <label>Perfil<select name="perfil"><option value="ALUNO">Aluno</option>
            <option value="PROFESSOR">Professor</option></select></label>
          <button disabled={ocupado}>Salvar usuário</button>
          <ul>{dados.usuarios.map(u => <li key={u.login}>{u.nome} ({u.login}) · {perfilNome[u.perfil]}</li>)}</ul>
        </form>

        <form className="painel" onSubmit={e => salvar(e, 'disciplinas')}>
          <h3>Disciplinas</h3>
          <p>Use o mesmo código para atualizar uma disciplina.</p>
          <label>Código<input name="codigo" required maxLength="40" /></label>
          <label>Nome<input name="nome" required /></label>
          <button disabled={ocupado}>Salvar disciplina</button>
          <ul>{dados.disciplinas.map(d => <li key={d.codigo}>{d.codigo} · {d.nome}</li>)}</ul>
        </form>

        <form className="painel" onSubmit={e => salvar(e, 'cursos', campos => ({
          codigo: campos.get('codigo'),
          nome: campos.get('nome'),
          creditos: Number(campos.get('creditos')),
          disciplinas: campos.getAll('disciplinas'),
        }))}>
          <h3>Cursos</h3>
          <p>Use o mesmo código para atualizar o curso e suas disciplinas.</p>
          <label>Código<input name="codigo" required /></label>
          <label>Nome<input name="nome" required /></label>
          <label>Créditos<input name="creditos" type="number" min="1" required /></label>
          <Disciplinas disciplinas={dados.disciplinas} />
          <button disabled={ocupado || !dados.disciplinas.length}>Salvar curso</button>
          <ul>{dados.cursos.map(c => <li key={c.codigo}>
            {c.codigo} · {c.nome} · {c.creditos} créditos · {c.disciplinas.join(', ')}
          </li>)}</ul>
        </form>

        <form className="painel" onSubmit={e => salvar(e, 'semestres', campos => ({
          codigo: campos.get('codigo'),
          inicio: new Date(campos.get('inicio')).toISOString(),
          fim: new Date(campos.get('fim')).toISOString(),
          ofertas: dados.disciplinas.map(d => ({ disciplina: d.codigo, professor: campos.get('oferta-' + d.codigo) }))
            .filter(oferta => oferta.professor),
        }), 'POST')}>
          <h3>Currículo do semestre</h3>
          <label>Semestre<input name="codigo" placeholder="AAAA-1 ou AAAA-2" required /></label>
          <label>Início das matrículas<input name="inicio" type="datetime-local" required /></label>
          <label>Fim das matrículas<input name="fim" type="datetime-local" required /></label>
          <fieldset>
            <legend>Ofertas e professores</legend>
            {!dados.disciplinas.length && <p>Cadastre uma disciplina primeiro.</p>}
            {dados.disciplinas.map(d => <label key={d.codigo}>{d.nome}
              <select name={'oferta-' + d.codigo}>
                <option value="">Não ofertar</option>
                {professores.map(p => <option key={p.login} value={p.login}>{p.nome} ({p.login})</option>)}
              </select>
            </label>)}
            {!professores.length && <p>Cadastre um professor para atribuir as ofertas.</p>}
          </fieldset>
          <button disabled={ocupado || !professores.length || !dados.disciplinas.length}>Publicar semestre</button>
        </form>
      </div>

      <h3>Semestres publicados</h3>
      {!dados.semestres.length && <p>Nenhum semestre publicado.</p>}
      {dados.semestres.map(semestre => <article className="painel" key={semestre.codigo}>
        <h4>{semestre.codigo}</h4>
        <p>{dataLocal(semestre.inicio)} a {dataLocal(semestre.fim)}</p>
        <ul>{semestre.ofertas.map(o => <li key={o.disciplina}>
          {o.nome} · {situacoes[o.situacao]} · {o.inscritos}/60 inscritos
        </li>)}</ul>
        <div className="acoes">
          {!semestre.encerrado && new Date(semestre.fim) <= new Date() && <button
            disabled={ocupado} onClick={() => executar(async () => {
              await api(caminho(semestre.codigo) + '/encerrar', 'POST');
              await carregar();
              if (cobrancas?.codigo === semestre.codigo) await carregarCobrancas(semestre.codigo);
            }, 'Período encerrado.')}>Encerrar matrículas</button>}
          <button disabled={ocupado} onClick={() => executar(() => carregarCobrancas(semestre.codigo))}>
            Ver notificações de cobrança
          </button>
        </div>
        {cobrancas?.codigo === semestre.codigo && <>
          <h4>Notificações de cobrança</h4>
          {!cobrancas.registros.length ? <p>Nenhuma notificação registrada.</p> : (
            <ul>{cobrancas.registros.map((registro, indice) => <li key={indice}>
              {dataLocal(registro.confirmadaEm)} · {registro.aluno} · {registro.disciplinas.join(', ') || 'Sem disciplinas a cobrar'}
            </li>)}</ul>
          )}
        </>}
      </article>)}
    </section>
  );
}
