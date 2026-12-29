import http from 'k6/http';
import { check, sleep } from 'k6';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const TROCA_OLEO = '7b1e2f00-0000-4000-8000-000000000001';
const ALINHAMENTO = '7b1e2f00-0000-4000-8000-000000000002';

export const options = {
  scenarios: {
    pico: {
      executor: 'ramping-vus',
      startVUs: 1,
      stages: [
        { duration: '30s', target: Number(__ENV.VUS || 40) },
        { duration: __ENV.DURACAO || '4m', target: Number(__ENV.VUS || 40) },
        { duration: '30s', target: 0 },
      ],
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.05'],
  },
};

export function setup() {
  const resposta = http.post(`${BASE_URL}/api/auth/login`, JSON.stringify({
    username: __ENV.ADMIN_USERNAME || 'admin',
    password: __ENV.ADMIN_PASSWORD || 'admin123',
  }), { headers: { 'Content-Type': 'application/json' } });
  check(resposta, { 'login 200': (r) => r.status === 200 });
  return { token: resposta.json('accessToken') };
}

function cpfAleatorio() {
  const base = Array.from({ length: 9 }, () => Math.floor(Math.random() * 10));
  const digito = (numeros, peso) => {
    const soma = numeros.reduce((acc, n, i) => acc + n * (peso - i), 0);
    const resto = soma % 11;
    return resto < 2 ? 0 : 11 - resto;
  };
  const d1 = digito(base, 10);
  const d2 = digito([...base, d1], 11);
  return [...base, d1, d2].join('');
}

function placaAleatoria() {
  const letra = () => String.fromCharCode(65 + Math.floor(Math.random() * 26));
  const numero = () => Math.floor(Math.random() * 10);
  return `${letra()}${letra()}${letra()}${numero()}${letra()}${numero()}${numero()}`;
}

export default function (dados) {
  const headers = { 'Content-Type': 'application/json', Authorization: `Bearer ${dados.token}` };
  const os = http.post(`${BASE_URL}/api/admin/ordens-servico`, JSON.stringify({
    cliente: { documento: cpfAleatorio(), nome: 'Cliente Carga', email: 'carga@exemplo.com' },
    veiculo: { placa: placaAleatoria(), marca: 'Fiat', modelo: 'Argo', ano: 2022 },
    descricaoProblema: 'Revisão (teste de carga)',
    servicos: [{ servicoId: TROCA_OLEO }, { servicoId: ALINHAMENTO }],
  }), { headers });
  check(os, { 'OS aberta (201)': (r) => r.status === 201 });

  if (os.status === 201) {
    const id = os.json('id');
    check(http.get(`${BASE_URL}/api/admin/ordens-servico/${id}/status`, { headers }),
      { 'status 200': (r) => r.status === 200 });
  }
  sleep(0.2);
}
