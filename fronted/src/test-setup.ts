import { getTestBed } from '@angular/core/testing';
import { afterEach, beforeEach } from 'vitest';

// Polyfill de matchMedia para el entorno jsdom de las pruebas unitarias.
// Algunos componentes (gráficos, toasts) consultan prefers-reduced-motion.
if (typeof window !== 'undefined' && typeof window.matchMedia !== 'function') {
  Object.defineProperty(window, 'matchMedia', {
    writable: true,
    configurable: true,
    value: (query: string) => ({
      matches: false,
      media: query,
      onchange: null,
      addListener: () => undefined,
      removeListener: () => undefined,
      addEventListener: () => undefined,
      removeEventListener: () => undefined,
      dispatchEvent: () => false,
    }),
  });
}

// Aísla cada prueba aunque el runner reutilice el mismo entorno entre archivos
// o una prueba anterior haya fallado antes de limpiar su módulo.
beforeEach(() => getTestBed().resetTestingModule());
afterEach(() => getTestBed().resetTestingModule());
