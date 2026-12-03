package com.datgarscan.app.wrapped

import android.util.Log
import com.datgarscan.app.webapi.WebApiClient
import com.datgarscan.app.webapi.WrappedResponse

/**
 * Wrapped personal del usuario (resumen del año, api/wrapped.php).
 *
 * El endpoint responde {success, activo, año, config, stats} con el JWT
 * que la app ya usa para todo lo demás (el interceptor de WebApiClient
 * agrega el Authorization Bearer). Sin sesión el servidor responde 401.
 *
 * Regla de visibilidad: el Wrapped solo existe en la app cuando el
 * endpoint responde activo=true (activo_app prendido en el panel admin
 * para ese año). Si responde activo=false, o si el endpoint aún no está
 * en el servidor, la app no muestra ninguna entrada al Wrapped.
 *
 * Nunca lanza excepciones: cualquier fallo (endpoint inexistente, sin
 * red, respuesta inesperada) se devuelve como success=false y la
 * pantalla muestra el estado de error con reintento.
 */
object WrappedManager {

    private const val TAG = "WrappedManager"

    suspend fun obtenerWrapped(): WrappedResponse {
        return try {
            WebApiClient.get().obtenerWrapped()
        } catch (e: Exception) {
            Log.d(TAG, "api/wrapped.php aún no disponible: ${e.message}")
            WrappedResponse(success = false, activo = false)
        }
    }
}
