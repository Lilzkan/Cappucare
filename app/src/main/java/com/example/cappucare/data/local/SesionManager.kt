package com.example.cappucare.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.cappucare.BuildConfig
import com.example.cappucare.data.model.RolUsuario
import com.example.cappucare.data.model.Usuario

class SesionManager(context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences("cappucare_session_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_USERNAME = "key_username"
        private const val KEY_NOMBRE = "key_nombre"
        private const val KEY_ROL = "key_rol"

        // Credenciales de respaldo para desarrollo sin red. Coinciden con el
        // perfil `local` del backend (application-local.properties).
        val USUARIOS_SEMILLA: List<Triple<String, String, Usuario>> = if (BuildConfig.DEBUG) {
            listOf(
                Triple("admin", "admin123", Usuario("admin", "Administrador Principal", RolUsuario.ADMIN, "token_admin_mock")),
                Triple("trabajador", "trabajador123", Usuario("trabajador", "Juan Pérez (Bodega)", RolUsuario.TRABAJADOR, "token_work_mock"))
            )
        } else {
            emptyList()
        }
    }

    fun guardarSesion(usuario: Usuario) {
        CifradoToken.guardarToken(appContext, usuario.token)
        prefs.edit()
            .putString(KEY_USERNAME, usuario.username)
            .putString(KEY_NOMBRE, usuario.nombreCompleto)
            .putString(KEY_ROL, usuario.rol.name)
            .apply()
    }

    fun obtenerUsuarioActual(): Usuario? {
        val username = prefs.getString(KEY_USERNAME, null) ?: return null
        val nombre = prefs.getString(KEY_NOMBRE, "Usuario Cappucare") ?: "Usuario Cappucare"
        val rolStr = prefs.getString(KEY_ROL, RolUsuario.TRABAJADOR.name) ?: RolUsuario.TRABAJADOR.name
        // Sin token no hay sesión válida: se evita mostrar la app como
        // autenticada y disparar peticiones que el backend rechazará con 401.
        val token = CifradoToken.obtenerToken(appContext) ?: return null

        val rol = try {
            RolUsuario.valueOf(rolStr)
        } catch (_: Exception) {
            RolUsuario.TRABAJADOR
        }

        return Usuario(
            username = username,
            nombreCompleto = nombre,
            rol = rol,
            token = token
        )
    }

    fun obtenerTokenJwt(): String? {
        return CifradoToken.obtenerToken(appContext)
    }

    fun cerrarSesion() {
        CifradoToken.borrarToken(appContext)
        prefs.edit().clear().apply()
    }

    fun validarLoginOffline(user: String, pass: String): Usuario? {
        if (!BuildConfig.DEBUG) return null
        val encontrado = USUARIOS_SEMILLA.find {
            it.first.equals(user.trim(), ignoreCase = true) && it.second == pass.trim()
        }
        return encontrado?.third
    }
}
