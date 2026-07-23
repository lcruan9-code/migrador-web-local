function ensureHttpUrl(value: string) {
  if (!value) return "";
  if (value.startsWith("http://") || value.startsWith("https://")) {
    return value;
  }
  return `http://${value}`;
}

export function getWorkerUrl() {
  const raw =
    process.env.WORKER_URL ||
    process.env.NEXT_PUBLIC_WORKER_URL ||
    // Usa 127.0.0.1 explícito (IPv4) em vez de "localhost"
    // para evitar resolução IPv6 (::1) quando Next.js vincula a 0.0.0.0
    "http://127.0.0.1:8080";

  return ensureHttpUrl(raw.replace(/\/$/, ""));
}

/** fetch com timeout para o worker não deixar a requisição pendurada */
export async function fetchWorker(
  path: string,
  init?: RequestInit,
  timeoutMs = 5000
): Promise<Response> {
  const url = `${getWorkerUrl()}${path}`;
  const signal = AbortSignal.timeout(timeoutMs);
  return fetch(url, { ...init, signal });
}
