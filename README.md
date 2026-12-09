# Cappucare - Control e Inventario Inteligente de Insumos Médicos

**Cappucare** es una aplicación nativa para Android desarrollada con **Kotlin** y **Jetpack Compose**, orientada al control de inventario de insumos y materiales médicos en clínicas, bodegas y centros de salud.

---

## 📋 1. Nombre del Proyecto e Integrantes

- **Nombre del Proyecto:** Cappucare (Sistema de Gestión e Inventario Clínico)
- **Asignatura:** Desarrollo de Aplicaciones Móviles (Duoc UC - DSY1105)
- **Integrantes:** Ignacio Torres
- **Repositorio Público GitHub:** [https://github.com/Lilzkan/Cappucare](https://github.com/Lilzkan/Cappucare)

---

## ⚡ 2. Funcionalidades Principales

1. **Autenticación y Control de Acceso por Perfiles (RBAC):**
   - **Administrador (`ADMIN`):** botón `+`, edición/eliminación de insumos y acceso a las acciones de administración.
   - **Trabajador (`TRABAJADOR`):** consulta del catálogo y registro de entradas/salidas, con visibilidad de sus propios movimientos.
2. **Catálogo de Insumos:** búsqueda por nombre/SKU/ubicación, barras de progreso de stock y filtros por categorías médicas.
3. **Registro de Movimientos (Entradas y Salidas):** formulario validado con atajos (*Recepción Proveedor, Devolución Cliente, Venta, Merma*), confirmación animada y bloqueo de doble envío.
4. **Clima y Jornada Clínica (API Externa):** encabezado meteorológico con fecha en español, temperatura e íconos de día/noche usando Open-Meteo.
5. **Alertas de Stock Bajo:** indicador visual en las tarjetas y **notificación local** en la barra de estado (no se usa Firebase/FCM ni push remoto).
6. **Modo Offline con Sincronización:** persistencia local con **Room (SQLite)**. Las **entradas** pueden guardarse sin conexión y se reintentan automáticamente; las **salidas** requieren conexión para validar stock en el servidor.
7. **Panel Web de Administración (en el backend):** dashboard con auto-polling cada 2 segundos, métricas KPI y tabla de desempeño por trabajador. **Este panel no forma parte de la app Android.**

---

## 📡 3. Endpoints Utilizados por el Backend

Base de producción: `https://cappucare-backend-production.up.railway.app/api/`

| Método HTTP | Endpoint | Descripción | Rol Requerido |
| :---: | :--- | :--- | :---: |
| `POST` | `/api/auth/login` | Autentica y devuelve `{ token, username, nombre, rol }`. | Público |
| `GET` | `/api/productos` | Lista completa del catálogo. | Público (solo lectura) |
| `GET` | `/api/productos/{id}` | Detalle de un insumo. | Público (solo lectura) |
| `POST` | `/api/productos` | Crea un insumo. | `ADMIN` |
| `PUT` | `/api/productos/{id}` | Edita un insumo (el stock **no** se modifica por esta vía). | `ADMIN` |
| `DELETE` | `/api/productos/{id}` | Elimina un insumo. | `ADMIN` |
| `GET` | `/api/movimientos` | Historial de movimientos. | `ADMIN`, `TRABAJADOR` |
| `POST` | `/api/movimientos` | Registra un ingreso o salida de forma atómica. | `ADMIN`, `TRABAJADOR` |

> **Nota de alcance:** la app Android consume actualmente `GET /api/productos`, `POST /api/movimientos` y `POST /api/auth/login`. El panel web usa login, catálogo y movimientos; el CRUD remoto de productos existe en la API pero la app no lo consume y gestiona su catálogo localmente (ver *Limitaciones conocidas*).

### API externa de clima (Open-Meteo)
- **URL Base:** `https://api.open-meteo.com/`
- **Endpoint:** `@GET("v1/forecast")`
- **Parámetros:** `latitude=-33.4489`, `longitude=-70.6693`, `current_weather=true`, `timezone=auto`

---

## 🛠️ 4. Requisitos y Ejecución

### Requisitos previos
- **Android Studio** compatible con **Android Gradle Plugin 8.13.1** (Narwhal 3 Feature Drop 2025.1.3 o superior). Ladybug (2024.2.1) **no** soporta AGP 8.13.
- **JDK 21** para el daemon de Gradle (`gradle/gradle-daemon-jvm.properties`). El código compila con `sourceCompatibility`/`targetCompatibility` **17**.
- Dispositivo o emulador con **Android 11 (API 30)** o superior. `minSdk = 30`, `targetSdk = 35`.

### Pasos
1. Clonar el repositorio:
   ```bash
   git clone https://github.com/Lilzkan/Cappucare.git
   ```
2. Abrir la carpeta `Cappucare` en Android Studio y sincronizar Gradle.
3. Configurar la firma en `local.properties` (ver sección 5). El archivo **no** se versiona.
4. Ejecutar el módulo `app` en un emulador o dispositivo.
5. Pruebas unitarias:
   ```bash
   ./gradlew testDebugUnitTest
   ```

---

## 🔐 5. Firma Digital y Generación de APK

El proyecto **no incluye** el keystore en el repositorio (está excluido por `.gitignore`). Genéralo localmente:

```bash
keytool -genkeypair -v \
  -keystore app/cappucare-release-key \
  -alias cappucarekey \
  -keyalg RSA -keysize 2048 -validity 10000
```

Luego crea `local.properties` en la raíz con valores propios (no los subas al repositorio):

```properties
KEYSTORE_PASSWORD=<tu-password>
KEY_ALIAS=cappucarekey
KEY_PASSWORD=<tu-password>
```

El build `release` usa `signingConfigs.release`, **R8 y reducción de recursos habilitados** (`isMinifyEnabled` + `isShrinkResources`) y las reglas de `app/proguard-rules.pro`. Genera el APK con:

```bash
./gradlew assembleRelease
```

Salida esperada: `app/build/outputs/apk/release/app-release.apk`.

> ⚠️ Nunca publiques contraseñas, alias ni el archivo del keystore. Si un keystore se filtró, genera uno nuevo y rota la firma.

---

## 🧱 6. Arquitectura y Decisiones Técnicas

- **UI:** Jetpack Compose + Material 3, navegación con `NavHost`.
- **Datos locales:** Room (`AppDatabase`, versión 4) con `fallbackToDestructiveMigration()`.
- **Red:** Retrofit + OkHttp + Gson. El token JWT se inyecta con un interceptor.
- **Token:** se guarda en `EncryptedSharedPreferences`; **no** se duplica en preferencias planas.
- **Sincronización:** `WorkManager` (cada 15 min + reintento inmediato) y polling en primer plano con backoff. Cada movimiento lleva un `clienteUuid` para que el backend descarte reenvíos duplicados sin tocar el stock.
- **Sesión:** si el backend responde `401/403`, la app limpia el token y vuelve al login; el filtro del backend también invalida usuarios desactivados.
- **Seguridad Android:** `allowBackup="false"` y `usesCleartextTraffic="false"` (todas las URLs son HTTPS).
- **Datos de demostración:** `MockData` solo se siembra en builds **debug** y con la base local vacía; los SKU coinciden con los insumos base del backend. En debug, el login muestra atajos con las credenciales del perfil local (`admin/admin123`, `trabajador/trabajador123`).

---

## ⚠️ 7. Limitaciones Conocidas

- La app **no descarga** el historial de movimientos del backend: el historial visible es local. El backend sí expone `GET /api/movimientos`.
- El **CRUD de productos de la app es local**: crear/editar/eliminar desde la app no se propaga al backend (la API expone el CRUD para administración, pero la app no lo consume).
- No hay **panel de métricas** ni **notificaciones push** dentro de la app; las métricas viven en el panel web y la notificación de stock bajo es local.
- Al cerrar sesión, los movimientos pendientes permanecen en el dispositivo y se reintentan al volver a iniciar sesión con el mismo usuario.
- La app no implementa *rate limiting* (eso corresponde al backend).
