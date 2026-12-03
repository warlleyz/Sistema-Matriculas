export async function api(rota, metodo = 'GET', dados) {
  const cabecalhos = {};

  if (metodo !== 'GET') {
    const respostaToken = await fetch('/api/csrf');
    if (!respostaToken.ok) throw new Error('Não foi possível iniciar a requisição.');
    const token = await respostaToken.json();
    cabecalhos[token.headerName] = token.token;
  }

  let corpo;
  if (dados instanceof URLSearchParams) {
    corpo = dados;
  } else if (dados !== undefined) {
    cabecalhos['Content-Type'] = 'application/json';
    corpo = JSON.stringify(dados);
  }

  const resposta = await fetch('/api' + rota, {
    method: metodo,
    headers: cabecalhos,
    body: corpo,
  });

  if (!resposta.ok) {
    const erro = await resposta.json().catch(() => ({}));
    const mensagem = {
      400: 'Confira os dados enviados.',
      401: rota === '/login' ? 'Usuário ou senha inválidos.' : 'Sua sessão terminou. Entre novamente.',
      403: 'Acesso negado. Atualize a página se sua sessão expirou.',
    }[resposta.status];
    throw Object.assign(new Error(erro.mensagem || mensagem || 'Não foi possível concluir a operação.'), {
      status: resposta.status,
    });
  }
  return resposta.status === 204 ? null : resposta.json();
}

export function dataLocal(data) {
  return new Date(data).toLocaleString('pt-BR');
}

export const situacoes = { PREVISTA: 'Prevista', ATIVA: 'Ativa', CANCELADA: 'Cancelada' };
