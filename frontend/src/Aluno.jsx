import { useEffect, useState } from 'react';
import { api, dataLocal, situacoes } from './api';

export default function Aluno({ executar, falha, ocupado }) {
  const [semestres, setSemestres] = useState([]);
  const [codigo, setCodigo] = useState('');
  const [matriculas, setMatriculas] = useState([]);
  const [pronto, setPronto] = useState(false);
  const semestre = semestres.find(item => item.codigo === codigo);
  const rota = '/aluno/semestres/' + codigo;

  useEffect(() => {
    api('/aluno/semestres').then(lista => {
      setSemestres(lista);
      setCodigo((lista.find(item => item.aberto) ?? lista[0])?.codigo ?? '');
      if (!lista.length) setPronto(true);
    }).catch(falha);
  }, []);

  useEffect(() => {
    if (!codigo) return;
    let ativo = true;
    api(rota + '/matriculas').then(lista => {
      if (ativo) {
        setMatriculas(lista);
        setPronto(true);
      }
    }).catch(erro => {
      if (ativo) falha(erro);
    });
    return () => { ativo = false; };
  }, [codigo]);

  function alterar(caminho, metodo, dados, mensagem) {
    executar(async () => {
      await api(rota + caminho, metodo, dados);
      const [inscricoes, periodos] = await Promise.all([
        api(rota + '/matriculas'),
        api('/aluno/semestres'),
      ]);
      setMatriculas(inscricoes);
      setSemestres(periodos);
    }, mensagem);
  }

  return (
    <section>
      <h2>Minhas matrículas</h2>
      {!semestres.length && <p>{pronto ? 'Nenhum semestre disponível.' : 'Carregando semestres…'}</p>}
      {semestre && <>
        <label>Semestre
          <select value={codigo} disabled={ocupado} onChange={e => {
            setPronto(false);
            setCodigo(e.target.value);
          }}>
            {semestres.map(item => <option key={item.codigo}>{item.codigo}</option>)}
          </select>
        </label>
        <p>
          {semestre.encerrado ? 'Semestre encerrado' : semestre.aberto ? 'Matrículas abertas' : 'Matrículas fechadas'}
          {' · '}{dataLocal(semestre.inicio)} a {dataLocal(semestre.fim)}
        </p>
        {pronto && <>
          <p>Obrigatórias {matriculas.filter(m => m.opcao === 'OBRIGATORIA').length}/4
            {' · '}Optativas {matriculas.filter(m => m.opcao === 'OPTATIVA').length}/2</p>
          <ul className="lista">
            {semestre.ofertas.map(oferta => {
              const inscricao = matriculas.find(item => item.disciplina === oferta.disciplina);
              const caminho = '/matriculas/' + encodeURIComponent(oferta.disciplina);
              const semVaga = oferta.inscritos >= 60 && !inscricao;
              return <li className="painel linha" key={oferta.disciplina}>
                <div>
                  <strong>{oferta.nome}</strong>
                  <div>{situacoes[oferta.situacao]} · {oferta.inscritos}/60 vagas preenchidas</div>
                  {!semestre.aberto && inscricao && <div>
                    {inscricao.opcao === 'OBRIGATORIA' ? 'Obrigatória' : 'Optativa'}
                  </div>}
                </div>
                {semestre.aberto && <label>Opção
                  <select disabled={ocupado || semVaga} value={inscricao?.opcao ?? ''}
                    onChange={e => e.target.value
                      ? alterar(caminho, 'PUT', { opcao: e.target.value }, 'Inscrição salva.')
                      : alterar(caminho, 'DELETE', undefined, 'Inscrição cancelada.')}>
                    <option value="">{inscricao ? 'Cancelar inscrição' : semVaga ? 'Sem vagas' : 'Selecione'}</option>
                    <option value="OBRIGATORIA">Obrigatória</option>
                    <option value="OPTATIVA">Optativa</option>
                  </select>
                </label>}
              </li>;
            })}
          </ul>
          {semestre.aberto && <button disabled={ocupado || !matriculas.length}
            onClick={() => alterar('/confirmar', 'POST', undefined, 'Matrícula confirmada. Cobranças notificadas.')}>
            Confirmar matrícula
          </button>}
        </>}
      </>}
    </section>
  );
}
