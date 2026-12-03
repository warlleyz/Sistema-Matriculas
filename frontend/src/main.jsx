import { useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import { api } from './api';
import Aluno from './Aluno';
import Professor from './Professor';
import Secretaria from './Secretaria';
import './estilos.css';

const telas = { ALUNO: Aluno, PROFESSOR: Professor, SECRETARIA: Secretaria };
const perfis = { ALUNO: 'Aluno', PROFESSOR: 'Professor', SECRETARIA: 'Secretaria' };

function App() {
  const [usuario, setUsuario] = useState(null);
  const [carregando, setCarregando] = useState(true);
  const [ocupado, setOcupado] = useState(false);
  const [mensagem, setMensagem] = useState(null);

  function falha(erro) {
    if (erro.status === 401) setUsuario(null);
    setMensagem({ texto: erro.message, erro: true });
  }

  useEffect(() => {
    api('/sessao').then(setUsuario).catch(erro => {
      if (erro.status !== 401) falha(erro);
    }).finally(() => setCarregando(false));
  }, []);

  async function executar(acao, texto) {
    setOcupado(true);
    setMensagem(null);
    try {
      await acao();
      if (texto) setMensagem({ texto });
    } catch (erro) {
      falha(erro);
    } finally {
      setOcupado(false);
    }
  }

  function entrar(evento) {
    evento.preventDefault();
    const dados = new URLSearchParams(new FormData(evento.currentTarget));
    executar(async () => {
      await api('/login', 'POST', dados);
      setUsuario(await api('/sessao'));
    });
  }

  const Tela = usuario && telas[usuario.perfil];

  return (
    <>
      <header>
        <div className="barra">
          <h1>Sistema de Matrículas</h1>
          {usuario && <div className="sessao">
            <span>{usuario.nome} · {perfis[usuario.perfil]}</span>
            <button type="button" disabled={ocupado} onClick={() => executar(async () => {
              await api('/sair', 'POST');
              setUsuario(null);
            })}>Sair</button>
          </div>}
        </div>
      </header>
      <main>
        {mensagem && <p className={mensagem.erro ? 'erro' : 'sucesso'}
          role={mensagem.erro ? 'alert' : 'status'}>{mensagem.texto}</p>}
        {carregando ? <p role="status">Carregando…</p> : Tela ? (
          <Tela executar={executar} falha={falha} ocupado={ocupado} />
        ) : (
          <form className="login painel" onSubmit={entrar}>
            <h2>Acessar o sistema</h2>
            <label>Usuário<input name="username" autoComplete="username" required /></label>
            <label>Senha<input name="password" type="password" autoComplete="current-password" required /></label>
            <button disabled={ocupado}>Entrar</button>
          </form>
        )}
      </main>
    </>
  );
}

createRoot(document.getElementById('root')).render(<App />);
