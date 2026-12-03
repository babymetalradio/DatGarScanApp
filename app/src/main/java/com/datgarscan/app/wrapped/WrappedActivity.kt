package com.datgarscan.app.wrapped

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.datgarscan.app.BaseActivity
import com.datgarscan.app.databinding.ActivityWrappedBinding
import com.datgarscan.app.webapi.WrappedResponse
import com.datgarscan.app.webapi.WrappedStats
import kotlinx.coroutines.launch

/**
 * Pantalla del Wrapped personal: el resumen del año del usuario en
 * Dat Gar Scan, estilo tarjetas (mangas, capítulos, días, racha,
 * manga más leído y garritas).
 *
 * Solo se abre desde Mi Perfil cuando el endpoint respondió activo=true.
 * Si al cargar el endpoint dice activo=false, se muestra "aún no está
 * disponible" en vez de números vacíos.
 *
 * Nota: en release BaseActivity bloquea las capturas de pantalla
 * (FLAG_SECURE), así que compartir es por texto, no por imagen.
 */
class WrappedActivity : BaseActivity() {

    companion object {
        fun crearIntent(context: Context): Intent = Intent(context, WrappedActivity::class.java)
    }

    private lateinit var binding: ActivityWrappedBinding
    private var statsActuales: WrappedStats? = null
    private var anioActual: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWrappedBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.tvVolver.setOnClickListener { finish() }
        binding.btnReintentar.setOnClickListener { cargarWrapped() }
        binding.btnCompartir.setOnClickListener { compartirWrapped() }

        cargarWrapped()
    }

    private fun cargarWrapped() {
        mostrarSolo(binding.layoutCargando)
        lifecycleScope.launch {
            val respuesta = WrappedManager.obtenerWrapped()
            when {
                respuesta.success && respuesta.activo && respuesta.stats != null ->
                    pintar(respuesta)

                respuesta.success && !respuesta.activo -> {
                    binding.tvNoDisponibleTexto.text =
                        "Tu Wrapped ${respuesta.anio} aún no está disponible.\n\nVuelve en diciembre para ver tu resumen del año."
                    mostrarSolo(binding.layoutNoDisponible)
                }

                else -> mostrarSolo(binding.layoutError)
            }
        }
    }

    private fun mostrarSolo(vista: View) {
        binding.layoutCargando.visibility = if (vista == binding.layoutCargando) View.VISIBLE else View.GONE
        binding.layoutError.visibility = if (vista == binding.layoutError) View.VISIBLE else View.GONE
        binding.layoutNoDisponible.visibility = if (vista == binding.layoutNoDisponible) View.VISIBLE else View.GONE
        binding.layoutContenido.visibility = if (vista == binding.layoutContenido) View.VISIBLE else View.GONE
    }

    private fun pintar(respuesta: WrappedResponse) {
        val stats = respuesta.stats ?: return
        statsActuales = stats
        anioActual = respuesta.anio

        binding.tvHeroAnio.text = respuesta.anio.toString()
        binding.tvHeroTitulo.text = "Tu año en Dat Gar Scan"

        binding.tvNumMangas.text = stats.mangas_leidos.toString()
        binding.tvNumCapitulos.text = stats.capitulos_leidos.toString()
        binding.tvNumDias.text = stats.dias_leyendo.toString()
        binding.tvNumRacha.text = stats.mejor_racha.toString()
        binding.tvNumGarritas.text = stats.garritas_saldo.toString()

        // El conteo de capítulos puede salir parcial: el servidor lo avisa
        // con capitulos_parcial + capitulos_nota (texto en español). Se
        // muestra tal cual, sin inventar números.
        if (stats.capitulos_parcial) {
            binding.cardNotaCapitulos.visibility = View.VISIBLE
            binding.tvNotaCapitulos.text = stats.capitulos_nota
                ?: "El conteo de capítulos puede estar incompleto."
        } else {
            binding.cardNotaCapitulos.visibility = View.GONE
        }

        val top = stats.manga_mas_leido
        if (top != null) {
            binding.cardTopManga.visibility = View.VISIBLE
            binding.tvTopTitulo.text = top.title
            binding.tvTopCapitulos.text = if (top.capitulos != null) {
                "${top.capitulos} capítulos leídos en ${respuesta.anio}"
            } else {
                "El último que leíste en ${respuesta.anio}"
            }
            if (!top.cover_url.isNullOrBlank()) {
                Glide.with(this).load(top.cover_url).centerCrop().into(binding.ivPortada)
            }
        } else {
            binding.cardTopManga.visibility = View.GONE
        }

        mostrarSolo(binding.layoutContenido)
    }

    private fun compartirWrapped() {
        val stats = statsActuales ?: return
        val top = stats.manga_mas_leido
        val texto = buildString {
            append("Mi Wrapped $anioActual en Dat Gar Scan 🐾\n\n")
            append("📚 ${stats.mangas_leidos} mangas leídos\n")
            append("📖 ${stats.capitulos_leidos} capítulos leídos\n")
            append("📅 ${stats.dias_leyendo} días leyendo\n")
            append("🔥 Mejor racha: ${stats.mejor_racha} días\n")
            if (top != null) {
                append("⭐ Mi manga más leído: ${top.title}\n")
            }
            append("🐾 ${stats.garritas_saldo} garritas")
            if (stats.capitulos_parcial) {
                append("\n(El conteo de capítulos puede estar incompleto.)")
            }
        }
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, texto)
            }
            startActivity(Intent.createChooser(intent, "Compartir mi Wrapped"))
        } catch (e: Exception) {
            Toast.makeText(this, "No se pudo compartir.", Toast.LENGTH_SHORT).show()
        }
    }
}
