package com.example.kebumy_app.ui.components

import android.content.Context
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.RelativeLayout
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.Target
import com.example.kebumy_app.R
import com.example.kebumy_app.utils.ImageUtils

/**
 * Componente de imagen inteligente para productos Kebumy
 * - Carga automática desde múltiples fuentes
 * - Fallback inteligente a assets locales
 * - Indicador de carga
 * - Manejo de errores con placeholder
 * - Optimización automática
 */
class SmartProductImageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : RelativeLayout(context, attrs, defStyleAttr) {
    
    companion object {
        private const val TAG = "SmartProductImageView"
    }
    
    private val imageView: ImageView
    private val progressBar: ProgressBar
    private val errorIcon: ImageView
    
    private var productName: String? = null
    private var imagePath: String? = null
    private var showProgress: Boolean = true
    
    init {
        // Crear ImageView principal
        imageView = ImageView(context).apply {
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = ContextCompat.getDrawable(context, R.drawable.bg_image_placeholder)
        }
        addView(imageView)
        
        // Crear ProgressBar
        progressBar = ProgressBar(context).apply {
            layoutParams = LayoutParams(
                LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT
            ).apply {
                addRule(CENTER_IN_PARENT)
            }
            visibility = View.GONE
        }
        addView(progressBar)
        
        // Crear icono de error
        errorIcon = ImageView(context).apply {
            layoutParams = LayoutParams(
                resources.getDimensionPixelSize(R.dimen.error_icon_size),
                resources.getDimensionPixelSize(R.dimen.error_icon_size)
            ).apply {
                addRule(CENTER_IN_PARENT)
            }
            setImageResource(R.drawable.ic_image_error)
            visibility = View.GONE
            alpha = 0.6f
        }
        addView(errorIcon)
        
        // Procesar atributos personalizados si los hay
        context.theme.obtainStyledAttributes(
            attrs,
            R.styleable.SmartProductImageView,
            0, 0
        ).apply {
            try {
                showProgress = getBoolean(R.styleable.SmartProductImageView_showProgress, true)
                val defaultImagePath = getString(R.styleable.SmartProductImageView_defaultImagePath)
                val defaultProductName = getString(R.styleable.SmartProductImageView_productName)
                
                if (!defaultImagePath.isNullOrEmpty()) {
                    setImagePath(defaultImagePath)
                }
                if (!defaultProductName.isNullOrEmpty()) {
                    setProductName(defaultProductName)
                }
            } finally {
                recycle()
            }
        }
    }
    
    /**
     * Establecer nombre del producto para carga automática de imagen
     */
    fun setProductName(name: String) {
        this.productName = name
        loadProductImage()
    }
    
    /**
     * Establecer path de imagen específica
     */
    fun setImagePath(path: String?) {
        this.imagePath = path
        loadProductImage()
    }
    
    /**
     * Establecer tanto nombre como path (el path tiene prioridad)
     */
    fun setProductInfo(name: String?, path: String?) {
        this.productName = name
        this.imagePath = path
        loadProductImage()
    }
    
    /**
     * Cargar imagen del producto con fallback inteligente
     */
    private fun loadProductImage() {
        showProgress()
        hideError()
        
        // Estrategia de carga por prioridad
        when {
            // 1. Imagen específica desde path/URL
            !imagePath.isNullOrEmpty() -> {
                Log.d(TAG, "🔄 Cargando imagen desde path: $imagePath")
                loadFromPath(imagePath!!)
            }
            
            // 2. Imagen desde assets basada en nombre del producto
            !productName.isNullOrEmpty() -> {
                Log.d(TAG, "🔄 Cargando imagen para producto: $productName")
                loadFromProductName(productName!!)
            }
            
            // 3. Placeholder por defecto
            else -> {
                Log.w(TAG, "⚠️ Sin información para cargar imagen, usando placeholder")
                showPlaceholder()
            }
        }
    }
    
    /**
     * Cargar imagen desde path específico (URL o local)
     */
    private fun loadFromPath(path: String) {
        Glide.with(context)
            .load(path)
            .diskCacheStrategy(DiskCacheStrategy.ALL)
            .placeholder(R.drawable.bg_image_placeholder)
            .error(R.drawable.ic_image_placeholder)
            .listener(object : RequestListener<Drawable> {
                override fun onLoadFailed(
                    e: GlideException?,
                    model: Any?,
                    target: Target<Drawable>?,
                    isFirstResource: Boolean
                ): Boolean {
                    Log.w(TAG, "❌ Error cargando imagen desde path: $path")
                    hideProgress()
                    
                    // Fallback: intentar cargar desde assets si tenemos nombre de producto
                    if (!productName.isNullOrEmpty()) {
                        Log.d(TAG, "🔄 Fallback: intentando cargar desde assets para $productName")
                        loadFromProductName(productName!!)
                    } else {
                        showError()
                    }
                    
                    return false
                }
                
                override fun onResourceReady(
                    resource: Drawable?,
                    model: Any?,
                    target: Target<Drawable>?,
                    dataSource: DataSource?,
                    isFirstResource: Boolean
                ): Boolean {
                    Log.d(TAG, "✅ Imagen cargada exitosamente desde path: $path")
                    hideProgress()
                    return false
                }
            })
            .into(imageView)
    }
    
    /**
     * Cargar imagen desde assets basada en nombre del producto
     */
    private fun loadFromProductName(name: String) {
        try {
            ImageUtils.loadProductImage(
                context = context,
                imageView = imageView,
                imageUrl = null, // Sin URL, solo usar el nombre del producto
                productName = name,
                placeholder = R.drawable.ic_image_placeholder
            )
            
            Log.d(TAG, "✅ Imagen de assets cargada para producto: $name")
            hideProgress()
            
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error cargando imagen de assets para $name: ${e.message}")
            hideProgress()
            showError()
        }
    }
    
    /**
     * Mostrar placeholder por defecto
     */
    private fun showPlaceholder() {
        imageView.setImageResource(R.drawable.ic_image_placeholder)
        hideProgress()
    }
    
    /**
     * Mostrar indicador de carga
     */
    private fun showProgress() {
        if (showProgress) {
            progressBar.visibility = View.VISIBLE
        }
        errorIcon.visibility = View.GONE
    }
    
    /**
     * Ocultar indicador de carga
     */
    private fun hideProgress() {
        progressBar.visibility = View.GONE
    }
    
    /**
     * Mostrar indicador de error
     */
    private fun showError() {
        errorIcon.visibility = View.VISIBLE
        imageView.setImageResource(R.drawable.ic_image_placeholder)
    }
    
    /**
     * Ocultar indicador de error
     */
    private fun hideError() {
        errorIcon.visibility = View.GONE
    }
    
    /**
     * Recargar imagen (útil para reintentos)
     */
    fun reload() {
        loadProductImage()
    }
    
    /**
     * Limpiar imagen y estado
     */
    fun clear() {
        imageView.setImageResource(R.drawable.ic_image_placeholder)
        hideProgress()
        hideError()
        productName = null
        imagePath = null
    }
}