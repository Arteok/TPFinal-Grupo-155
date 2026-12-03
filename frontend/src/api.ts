import type { Sesion } from './types';
const base = (import.meta.env.VITE_API_URL ?? '').replace(/\/$/, '');
let csrf = '';
export async function sesion(): Promise<Sesion> {
  const r = await fetch(`${base}/api/auth/sesion`, { credentials: 'include' });
  if (!r.ok) throw new Error('No se pudo conectar con el servidor.');
  const d = (await r.json()) as Sesion;
  csrf = d.csrfToken;
  return d;
}
export async function api<T>(path: string, method = 'GET', data?: unknown): Promise<T> {
  const write = method !== 'GET';
  if (write && !csrf) await sesion();
  const form = data instanceof URLSearchParams;
  const r = await fetch(`${base}/api${path}`, {
    method,
    credentials: 'include',
    headers: {
      ...(write ? { 'X-CSRF-TOKEN': csrf } : {}),
      ...(data === undefined
        ? {}
        : { 'Content-Type': form ? 'application/x-www-form-urlencoded' : 'application/json' }),
    },
    body: data === undefined ? undefined : form ? data : JSON.stringify(data),
  });
  if (!r.ok) {
    const e = (await r.json().catch(() => ({}))) as { mensaje?: string };
    throw new Error(e.mensaje ?? 'No se pudo completar la operación.');
  }
  const body = await r.text();
  return body ? (JSON.parse(body) as T) : (undefined as T);
}
export const mensaje = (e: unknown) =>
  e instanceof Error ? e.message : 'Ocurrió un error. Reintentá.';
export const zona = 'America/Argentina/Ushuaia';
export const fechaLarga = (v: string) =>
  new Date(v).toLocaleString('es-AR', { timeZone: zona, dateStyle: 'medium', timeStyle: 'short' });
export const hora = (v: string) =>
  new Date(v).toLocaleTimeString('es-AR', { timeZone: zona, hour: '2-digit', minute: '2-digit' });
export const hoy = () => new Intl.DateTimeFormat('sv-SE', { timeZone: zona }).format(new Date());
export const dinero = (v: number) =>
  new Intl.NumberFormat('es-AR', {
    style: 'currency',
    currency: 'ARS',
    maximumFractionDigits: 2,
  }).format(v);
export const dias: Record<string, string> = {
  MONDAY: 'Lunes',
  TUESDAY: 'Martes',
  WEDNESDAY: 'Miércoles',
  THURSDAY: 'Jueves',
  FRIDAY: 'Viernes',
  SATURDAY: 'Sábado',
  SUNDAY: 'Domingo',
};
