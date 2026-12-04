/** Resultado que o service devolve ao controller: status HTTP e corpo opcional. */
export interface HttpResponse {
  statusCode: number;
  body?: unknown;
}
