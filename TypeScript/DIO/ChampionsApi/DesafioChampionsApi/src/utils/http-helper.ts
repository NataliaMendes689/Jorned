import { HttpResponse } from "../models/http-response-model";

export const ok = (body: unknown): HttpResponse => ({ statusCode: 200, body });
export const created = (body: unknown): HttpResponse => ({ statusCode: 201, body });
export const noContent = (): HttpResponse => ({ statusCode: 204 });
export const badRequest = (message: string): HttpResponse => ({ statusCode: 400, body: { message } });
export const notFound = (message: string): HttpResponse => ({ statusCode: 404, body: { message } });
