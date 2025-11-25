package com.example.kebumy_app.ui.components.carousel

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.viewpager2.widget.ViewPager2
import com.example.kebumy_app.R
import com.example.kebumy_app.databinding.LayoutImageCarouselBinding

/**
 * Componente de carrusel de imágenes reutilizable
 * Muestra múltiples imágenes con indicadores y navegación opcional
 */
class ImageCarouselComponent @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    private val binding: LayoutImageCarouselBinding
    private val carouselAdapter: ImageCarouselAdapter
    private var onImageClickListener: ((String, Int) -> Unit)? = null
    
    private var showNavigationButtons = false
    private var showIndicators = true
    
    init {
        binding = LayoutImageCarouselBinding.inflate(LayoutInflater.from(context), this, true)
        
        // Configurar adapter
        carouselAdapter = ImageCarouselAdapter { imageUrl, position ->
            onImageClickListener?.invoke(imageUrl, position)
        }
        
        // Configurar ViewPager2
        binding.viewPagerImages.adapter = carouselAdapter
        binding.viewPagerImages.orientation = ViewPager2.ORIENTATION_HORIZONTAL
        
        // Configurar listener para los indicadores
        binding.viewPagerImages.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                updateIndicators(position)
            }
        })
        
        // Configurar botones de navegación
        binding.btnPrevImage.setOnClickListener {
            val current = binding.viewPagerImages.currentItem
            if (current > 0) {
                binding.viewPagerImages.currentItem = current - 1
            }
        }
        
        binding.btnNextImage.setOnClickListener {
            val current = binding.viewPagerImages.currentItem
            if (current < carouselAdapter.itemCount - 1) {
                binding.viewPagerImages.currentItem = current + 1
            }
        }
        
        // Procesar atributos personalizados
        processAttributes(attrs)
    }
    
    private fun processAttributes(attrs: AttributeSet?) {
        attrs?.let {
            val typedArray = context.obtainStyledAttributes(it, R.styleable.ImageCarouselComponent)
            
            try {
                showNavigationButtons = typedArray.getBoolean(R.styleable.ImageCarouselComponent_showNavigationButtons, false)
                showIndicators = typedArray.getBoolean(R.styleable.ImageCarouselComponent_showIndicators, true)
                
                updateUI()
            } finally {
                typedArray.recycle()
            }
        }
    }
    
    private fun updateUI() {
        binding.btnPrevImage.isVisible = showNavigationButtons
        binding.btnNextImage.isVisible = showNavigationButtons
        binding.layoutIndicators.isVisible = showIndicators
    }
    
    /**
     * Establecer las imágenes para mostrar en el carrusel
     */
    fun setImages(imageUrls: List<String>) {
        if (imageUrls.isEmpty()) {
            // Ocultar el carrusel si no hay imágenes
            visibility = View.GONE
            return
        }
        
        visibility = View.VISIBLE
        carouselAdapter.updateImages(imageUrls)
        
        // Actualizar visibilidad de controles según la cantidad de imágenes
        val hasMultipleImages = imageUrls.size > 1
        binding.layoutIndicators.isVisible = showIndicators && hasMultipleImages
        binding.btnPrevImage.isVisible = showNavigationButtons && hasMultipleImages
        binding.btnNextImage.isVisible = showNavigationButtons && hasMultipleImages
        
        // Crear indicadores
        setupIndicators(imageUrls.size)
        
        // Resetear a la primera imagen
        if (imageUrls.isNotEmpty()) {
            binding.viewPagerImages.currentItem = 0
            updateIndicators(0)
        }
    }
    
    /**
     * Establecer listener para clics en las imágenes
     */
    fun setOnImageClickListener(listener: (String, Int) -> Unit) {
        onImageClickListener = listener
    }
    
    /**
     * Configurar indicadores de página
     */
    private fun setupIndicators(count: Int) {
        binding.layoutIndicators.removeAllViews()
        
        if (count <= 1) return
        
        val indicators = arrayOfNulls<ImageView>(count)
        val layoutParams = LayoutParams(
            resources.getDimensionPixelSize(R.dimen.indicator_size),
            resources.getDimensionPixelSize(R.dimen.indicator_size)
        ).apply {
            setMargins(
                resources.getDimensionPixelSize(R.dimen.indicator_margin),
                0,
                resources.getDimensionPixelSize(R.dimen.indicator_margin),
                0
            )
        }
        
        for (i in indicators.indices) {
            indicators[i] = ImageView(context)
            indicators[i]?.setImageDrawable(
                ContextCompat.getDrawable(context, R.drawable.indicator_dot)
            )
            indicators[i]?.layoutParams = layoutParams
            indicators[i]?.isSelected = i == 0
            binding.layoutIndicators.addView(indicators[i])
        }
    }
    
    /**
     * Actualizar indicadores según la posición actual
     */
    private fun updateIndicators(position: Int) {
        val childCount = binding.layoutIndicators.childCount
        for (i in 0 until childCount) {
            val indicator = binding.layoutIndicators.getChildAt(i) as ImageView
            indicator.isSelected = i == position
        }
    }
    
    /**
     * Obtener la posición actual del carrusel
     */
    fun getCurrentPosition(): Int = binding.viewPagerImages.currentItem
    
    /**
     * Ir a una posición específica
     */
    fun goToPosition(position: Int, smoothScroll: Boolean = true) {
        binding.viewPagerImages.setCurrentItem(position, smoothScroll)
    }
}