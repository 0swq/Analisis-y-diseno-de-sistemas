import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ActivatedRoute, provideRouter } from '@angular/router';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { RecuperarContrasenaPage } from './recuperar-contrasena';
import { StorageService } from '../../../_services/storage.service';
import { environment } from '../../../../environments/environment';

describe('Enlaces de acceso a la cuenta', () => {
  let http: HttpTestingController;
  let storage: { limpiarSesion: ReturnType<typeof vi.fn> };
  function crear(modo: string, token = 'enlace-de-prueba') {
    storage = { limpiarSesion: vi.fn() };
    TestBed.configureTestingModule({ imports: [RecuperarContrasenaPage], providers: [
      provideHttpClient(), provideHttpClientTesting(), provideRouter([]),
      { provide: StorageService, useValue: storage },
      { provide: ActivatedRoute, useValue: { snapshot: { data: { modo }, queryParamMap: { get: (key: string) => key === 'token' ? token : null, has: () => false } } } },
    ] });
    http = TestBed.inject(HttpTestingController);
    return TestBed.createComponent(RecuperarContrasenaPage).componentInstance;
  }
  afterEach(() => http.verify());
  function responder(ruta: string) {
    const request = http.expectOne(`${environment.apiUrl}/auth/${ruta}`);
    expect(request.request.method).toBe('POST');
    request.flush({ success: true, message: 'Solicitud completada' });
    return request;
  }
  it('valida el correo antes de solicitar recuperación', () => {
    const page = crear('recuperar'); page.correo = 'incorrecto'; page.enviar();
    expect(page.error).toContain('correo válido'); http.expectNone(`${environment.apiUrl}/auth/recuperar`);
    page.correo = ' ana@example.com '; page.enviar();
    const request = responder('recuperar');
    expect(request.request.body).toEqual({ correo: 'ana@example.com' });
    expect(page.completado).toBe(true);
  });
  it('reenvía la verificación de correo', () => {
    const page = crear('reenviar'); page.correo = 'ana@example.com'; page.enviar();
    responder('reenviar-verificacion'); expect(page.cargando).toBe(false);
  });
  it('rechaza contraseñas distintas sin consumir el enlace', () => {
    const page = crear('restablecer'); page.contrasena = 'Nueva123456'; page.repetir = 'Otra123456'; page.enviar();
    expect(page.error).toContain('no coinciden'); http.expectNone(`${environment.apiUrl}/auth/restablecer`);
  });
  it('restablece la contraseña y limpia los campos y la sesión anterior', () => {
    const page = crear('restablecer'); page.contrasena = page.repetir = 'Nueva123456'; page.enviar();
    const request = responder('restablecer');
    expect(request.request.body).toEqual({ token: 'enlace-de-prueba', contrasena: 'Nueva123456' });
    expect(page.contrasena).toBe(''); expect(page.repetir).toBe('');
    expect(storage.limpiarSesion).toHaveBeenCalledOnce();
  });
  it('confirma el correo y cierra la sesión de la dirección anterior', () => {
    const page = crear('confirmar'); page.enviar(); responder('confirmar-cambio-correo');
    expect(storage.limpiarSesion).toHaveBeenCalledOnce(); expect(page.completado).toBe(true);
  });
  it('verifica el correo una sola vez', () => {
    const page = crear('verificar'); page.enviar(); responder('verificar-correo'); page.enviar();
    http.expectNone(`${environment.apiUrl}/auth/verificar-correo`); expect(storage.limpiarSesion).not.toHaveBeenCalled();
  });
  it('muestra un enlace vencido y permite volver a intentar', () => {
    const page = crear('verificar'); page.enviar();
    http.expectOne(`${environment.apiUrl}/auth/verificar-correo`).flush({ message: 'Enlace vencido' }, { status: 400, statusText: 'Bad Request' });
    expect(page.error).toBe('Enlace vencido'); expect(page.cargando).toBe(false); expect(page.completado).toBe(false);
    page.enviar(); responder('verificar-correo');
  });
});
