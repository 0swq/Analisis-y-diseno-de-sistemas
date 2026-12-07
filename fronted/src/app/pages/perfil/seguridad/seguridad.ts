import { Component, DestroyRef, OnInit, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators, AbstractControl, ValidationErrors } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';
import { toast } from 'ngx-sonner';
import { PerfilService } from '../../../_services/perfil.service';
import { AuthService } from '../../../_services/auth.service';
import { Router } from '@angular/router';
function coinciden(a: string, b: string) { return (form: AbstractControl): ValidationErrors | null => form.get(a)?.value === form.get(b)?.value ? null : { noCoinciden: true }; }
@Component({ selector: 'app-seguridad-page', standalone: true, imports: [ReactiveFormsModule], templateUrl: './seguridad.html', styleUrl: './seguridad.css' })
export class SeguridadPage implements OnInit {
  private auth = inject(AuthService); private router = inject(Router);
  private service = inject(PerfilService); private fb = inject(FormBuilder); private destroyRef = inject(DestroyRef);
  correoActual = ''; correoVerificado = true; correoPendiente = ''; cargando = true; errorCarga = ''; ocupado = ''; errorPassword = ''; errorCorreo = ''; avisoCorreo = ''; verPasswords = false;
  password = this.fb.nonNullable.group({ contrasenaActual: ['', [Validators.required, Validators.maxLength(200)]], contrasenaNueva: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72), Validators.pattern(/.*\S.*/)]], confirmacionContrasena: ['', [Validators.required, Validators.maxLength(72)]] }, { validators: coinciden('contrasenaNueva', 'confirmacionContrasena') });
  correo = this.fb.nonNullable.group({ correoNuevo: ['', [Validators.required, Validators.email, Validators.maxLength(254)]], confirmacionCorreo: ['', [Validators.required, Validators.email, Validators.maxLength(254)]], contrasenaActual: ['', [Validators.required, Validators.maxLength(200)]] }, { validators: control => {
    const a = control.get('correoNuevo')?.value.trim().toLowerCase(); const b = control.get('confirmacionCorreo')?.value.trim().toLowerCase(); return a === b ? null : { noCoinciden: true };
  } });
  ngOnInit(): void { this.cargar(); }
  cargar(): void { this.cargando = true; this.errorCarga = ''; this.service.obtener().pipe(finalize(() => this.cargando = false), takeUntilDestroyed(this.destroyRef)).subscribe({ next: u => { this.correoActual = u.correo; this.correoVerificado = u.correoVerificado !== false; this.correoPendiente = u.correoPendiente || ''; }, error: () => this.errorCarga = 'No pudimos consultar tu cuenta. Vuelve a intentarlo.' }); }
  private bloquear(tipo: string): void { this.ocupado = tipo; this.password.disable(); this.correo.disable(); }
  private liberar(): void { this.ocupado = ''; this.password.enable(); this.correo.enable(); }
  guardarPassword(): void {
    if (this.ocupado) return; this.errorPassword = ''; this.password.markAllAsTouched(); if (this.password.invalid) return;
    const datos = this.password.getRawValue();
    if (new TextEncoder().encode(datos.contrasenaNueva).length > 72) { this.errorPassword = 'La contraseña es demasiado larga. Usa menos caracteres especiales.'; return; }
    if (datos.contrasenaActual === datos.contrasenaNueva) { this.errorPassword = 'La nueva contraseña debe ser diferente de la actual.'; return; }
    this.bloquear('password');
    this.service.cambiarPassword(datos).pipe(finalize(() => this.liberar()), takeUntilDestroyed(this.destroyRef)).subscribe({
      next: () => { this.password.reset(); this.verPasswords = false; this.auth.logout(); toast.success('Contraseña actualizada. Inicia sesión con tu nueva contraseña.'); void this.router.navigate(['/iniciar-sesion']); },
      error: e => { this.errorPassword = e.error?.message || e.message || 'No se pudo cambiar la contraseña.'; toast.error(this.errorPassword); },
    });
  }
  guardarCorreo(): void {
    if (this.ocupado) return; this.errorCorreo = ''; this.avisoCorreo = ''; this.correo.markAllAsTouched(); if (this.correo.invalid) return;
    const datos = this.correo.getRawValue(); datos.correoNuevo = datos.correoNuevo.trim().toLowerCase(); datos.confirmacionCorreo = datos.confirmacionCorreo.trim().toLowerCase();
    if (datos.correoNuevo === this.correoActual.toLowerCase()) { this.errorCorreo = 'El nuevo correo debe ser diferente del actual.'; return; }
    this.bloquear('correo');
    this.service.cambiarCorreo(datos).pipe(finalize(() => this.liberar()), takeUntilDestroyed(this.destroyRef)).subscribe({
      next: mensaje => { this.correoPendiente = datos.correoNuevo; this.correo.reset(); this.avisoCorreo = mensaje; toast.success('Revisa tu nuevo correo para confirmar el cambio.'); },
      error: e => { this.errorCorreo = e.error?.message || e.message || 'No se pudo solicitar el cambio de correo.'; toast.error(this.errorCorreo); },
    });
  }
  reenviarCambio(): void {
    if (this.ocupado) return;
    this.ocupado = 'reenviar'; this.errorCorreo = ''; this.avisoCorreo = '';
    this.service.reenviarCambioCorreo().pipe(finalize(() => this.ocupado = ''), takeUntilDestroyed(this.destroyRef)).subscribe({
      next: mensaje => { this.avisoCorreo = mensaje; toast.success('Enlace reenviado.'); },
      error: e => { this.errorCorreo = e.error?.message || e.message || 'No se pudo reenviar el enlace.'; toast.error(this.errorCorreo); },
    });
  }
  reenviarVerificacion(): void {
    if (this.ocupado) return;
    this.ocupado = 'verificar'; this.errorCorreo = ''; this.avisoCorreo = '';
    this.service.reenviarVerificacion(this.correoActual).pipe(finalize(() => this.ocupado = ''), takeUntilDestroyed(this.destroyRef)).subscribe({
      next: mensaje => { this.avisoCorreo = mensaje; toast.success('Enlace de verificación enviado.'); },
      error: e => { this.errorCorreo = e.error?.message || e.message || 'No se pudo enviar el enlace.'; toast.error(this.errorCorreo); },
    });
  }
}
