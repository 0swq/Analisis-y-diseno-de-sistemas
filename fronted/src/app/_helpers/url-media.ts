import { environment } from '../../environments/environment';

/**
 * Normaliza la URL de una imagen servida por el backend.
 * Las rutas relativas (`/api/storage/...`) se resuelven contra el origen de la API
 * para que funcionen igual en local, en Vercel o en cualquier dominio.
 */
export function resolverUrlMedia(url: string | null | undefined): string | null {
  if (!url) return null;
  const base = environment.apiUrl.replace(/\/api\/?$/, '');
  const storage = url.match(/\/api\/storage\/[^\s]*$/);
  if (storage) return base + storage[0];
  if (url.startsWith('/')) return base + url;
  return url;
}
