# Prueba de Autenticación - Kebumy App

## URLs de API Xano Configuradas:
- **Authentication**: `https://x8ki-letl-twmt.n7.xano.io/api:RCmljNgo/`
- **E-commerce**: `https://x8ki-letl-twmt.n7.xano.io/api:SqCPXNfl/`
- **Users**: `https://x8ki-letl-twmt.n7.xano.io/api:AAyeSx3m/`

## Endpoints de Autenticación:
1. **Login**: `POST /auth/login`
2. **Registro**: `POST /auth/signup`
3. **Validar Token**: `GET /auth/me`

## Estructura AuthResponse Actualizada:
```json
{
  "authToken": "token_string",
  "id": 123,
  "created_at": 1234567890,
  "name": "Usuario",
  "email": "email@example.com",
  "role": "usuario"
}
```

## Pasos para Probar:

### 1. Verificar Red
- [ ] Confirmar que el emulador tiene conexión a internet
- [ ] Verificar que las URLs de Xano son accesibles

### 2. Probar Registro
- [ ] Abrir app en emulador
- [ ] Ir a pantalla de registro
- [ ] Completar formulario con datos de prueba
- [ ] Verificar respuesta en logs

### 3. Probar Login
- [ ] Usar credenciales del registro anterior
- [ ] Verificar autenticación exitosa
- [ ] Confirmar navegación a pantalla correspondiente (admin/cliente)

### 4. Verificar Iconos
- [ ] Confirmar que el icono de la app en el launcher es el logo de Kebumy
- [ ] Verificar que las pantallas de login/registro muestran el logo de Kebumy
- [ ] Confirmar que no aparece el símbolo de Android

## Datos de Prueba:
- **Email**: test@kebumy.com
- **Nombre**: Usuario Prueba
- **Contraseña**: Test123!
- **Rol**: usuario (para probar cliente) / administrador (para probar admin)