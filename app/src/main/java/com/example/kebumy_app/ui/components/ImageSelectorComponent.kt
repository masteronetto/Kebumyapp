package com.example.kebumy_app.ui.components

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.LinearLayout
import androidx.activity.result.ActivityResultLauncher
import androidx.lifecycle.lifecycleScope
import com.example.kebumy_app.R
import com.example.kebumy_app.databinding.ComponentImageSelectorBinding
import com.example.kebumy_app.utils.ImageLoader
import com.example.kebumy_app.utils.ImageManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

/**
 * Componente reutilizable para selección de imágenes
 * Permite cargar desde URL, galería o cámara
 */
class ImageSelectorComponent @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {
    
    private val binding: ComponentImageSelectorBinding
    private val imageManager = ImageManager(context)
    
    // Callbacks
    var onImageSelected: ((ImageManager.Companion.ImageResult) -> Unit)? = null
    var onImageRemoved: (() -> Unit)? = null
    
    // ActivityResultLaunchers (deben ser configurados desde la Activity)
    private var galleryLauncher: ActivityResultLauncher<Intent>? = null
    private var cameraLauncher: ActivityResultLauncher<Intent>? = null
    
    // Estado actual
    private var currentImageUri: Uri? = null
    private var hasImage = false
    
    init {
        binding = ComponentImageSelectorBinding.inflate(LayoutInflater.from(context), this, true)
        setupViews()
        setupClickListeners()
        
        // Aplicar atributos personalizados si los hay
        attrs?.let {
            val typedArray = context.obtainStyledAttributes(it, R.styleable.ImageSelectorComponent)
            try {
                val title = typedArray.getString(R.styleable.ImageSelectorComponent_selectorTitle)
                val showUrlOption = typedArray.getBoolean(R.styleable.ImageSelectorComponent_showUrlOption, true)
                val showCameraOption = typedArray.getBoolean(R.styleable.ImageSelectorComponent_showCameraOption, true)
                
                if (!title.isNullOrBlank()) {
                    binding.tvImageTitle.text = title
                }
                
                binding.btnLoadFromUrl.isEnabled = showUrlOption
                binding.btnTakePhoto.isEnabled = showCameraOption
                
                if (!showUrlOption) binding.btnLoadFromUrl.visibility = GONE
                if (!showCameraOption) binding.btnTakePhoto.visibility = GONE
                
            } finally {
                typedArray.recycle()
            }
        }
    }
    
    /**
     * Configurar ActivityResultLaunchers desde la Activity
     */
    fun setupLaunchers(
        galleryLauncher: ActivityResultLauncher<Intent>,
        cameraLauncher: ActivityResultLauncher<Intent>
    ) {
        this.galleryLauncher = galleryLauncher
        this.cameraLauncher = cameraLauncher
    }
    
    private fun setupViews() {
        updateImageState()
    }
    
    private fun setupClickListeners() {
        binding.btnSelectImage.setOnClickListener {
            showImageSourceDialog()
        }
        
        binding.btnLoadFromUrl.setOnClickListener {
            showUrlInputDialog()
        }
        
        binding.btnSelectGallery.setOnClickListener {
            selectFromGallery()
        }
        
        binding.btnTakePhoto.setOnClickListener {
            takePhoto()
        }
        
        binding.btnRemoveImage.setOnClickListener {
            removeImage()
        }
        
        binding.ivSelectedImage.setOnClickListener {
            if (hasImage) {
                showImagePreviewDialog()
            }
        }
    }
    
    private fun showImageSourceDialog() {
        val options = mutableListOf<String>()
        val actions = mutableListOf<() -> Unit>()
        
        // Opción URL
        if (binding.btnLoadFromUrl.isEnabled) {
            options.add("Cargar desde URL")
            actions.add { showUrlInputDialog() }
        }
        
        // Opción Galería
        options.add("Seleccionar de galería")
        actions.add { selectFromGallery() }
        
        // Opción Cámara
        if (binding.btnTakePhoto.isEnabled && imageManager.hasCameraPermissions()) {
            options.add("Tomar foto")
            actions.add { takePhoto() }
        }
        
        MaterialAlertDialogBuilder(context)
            .setTitle("Seleccionar imagen")
            .setItems(options.toTypedArray()) { _, which ->
                actions[which].invoke()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
    
    private fun showUrlInputDialog() {
        val input = TextInputEditText(context).apply {
            hint = "https://ejemplo.com/imagen.jpg"
            setSingleLine(true)
        }
        
        MaterialAlertDialogBuilder(context)
            .setTitle("Cargar imagen desde URL")
            .setView(input)
            .setPositiveButton("Cargar") { _, _ ->
                val url = input.text.toString().trim()
                if (url.isNotBlank()) {
                    loadImageFromUrl(url)
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
    
    private fun selectFromGallery() {
        galleryLauncher?.let { launcher ->
            val intent = imageManager.createGalleryIntent()
            launcher.launch(intent)
        } ?: run {
            showError("Error: Launcher de galería no configurado")
        }
    }
    
    private fun takePhoto() {
        if (!imageManager.hasCameraPermissions()) {
            showError("Se necesitan permisos de cámara")
            return
        }
        
        cameraLauncher?.let { launcher ->
            val intent = imageManager.createCameraIntent()
            if (intent != null) {
                launcher.launch(intent)
            } else {
                showError("Error al inicializar cámara")
            }
        } ?: run {
            showError("Error: Launcher de cámara no configurado")
        }
    }
    
    private fun loadImageFromUrl(url: String) {
        if (!imageManager.isValidImageUrl(url)) {
            showError("URL de imagen no válida")
            return
        }
        
        setLoadingState(true)
        
        // Usar lifecycleScope desde el contexto si es una Activity
        if (context is androidx.lifecycle.LifecycleOwner) {
            (context as androidx.lifecycle.LifecycleOwner).lifecycleScope.launch {
                val result = imageManager.loadImageFromUrl(url)
                setLoadingState(false)
                handleImageResult(result)
            }
        } else {
            showError("Error: Contexto no válido para cargar imagen")
        }
    }
    
    fun handleGalleryResult(data: Intent?) {
        if (context is androidx.lifecycle.LifecycleOwner) {
            (context as androidx.lifecycle.LifecycleOwner).lifecycleScope.launch {
                val result = imageManager.processGalleryResult(data)
                handleImageResult(result)
            }
        }
    }
    
    fun handleCameraResult() {
        if (context is androidx.lifecycle.LifecycleOwner) {
            (context as androidx.lifecycle.LifecycleOwner).lifecycleScope.launch {
                val result = imageManager.processCameraResult()
                handleImageResult(result)
            }
        }
    }
    
    private fun handleImageResult(result: ImageManager.Companion.ImageResult) {
        if (result.success && result.uri != null) {
            currentImageUri = result.uri
            hasImage = true
            updateImageState()
            
            // Cargar imagen en el ImageView
            ImageLoader.loadRoundedImage(
                context = context,
                imageView = binding.ivSelectedImage,
                source = result.uri,
                cornerRadius = 12
            )
            
            onImageSelected?.invoke(result)
            showSuccess("Imagen cargada exitosamente")
        } else {
            showError(result.error ?: "Error al cargar imagen")
        }
    }
    
    private fun removeImage() {
        currentImageUri = null
        hasImage = false
        updateImageState()
        binding.ivSelectedImage.setImageResource(R.drawable.ic_launcher_foreground)
        onImageRemoved?.invoke()
        showSuccess("Imagen eliminada")
    }
    
    private fun updateImageState() {
        if (hasImage) {
            binding.btnSelectImage.text = "Cambiar imagen"
            binding.btnRemoveImage.visibility = VISIBLE
            binding.tvImageStatus.text = "Imagen seleccionada"
        } else {
            binding.btnSelectImage.text = "Seleccionar imagen"
            binding.btnRemoveImage.visibility = GONE
            binding.tvImageStatus.text = "Sin imagen"
        }
    }
    
    private fun setLoadingState(loading: Boolean) {
        binding.btnSelectImage.isEnabled = !loading
        binding.btnLoadFromUrl.isEnabled = !loading
        binding.btnSelectGallery.isEnabled = !loading
        binding.btnTakePhoto.isEnabled = !loading
        
        if (loading) {
            binding.tvImageStatus.text = "Cargando imagen..."
        }
    }
    
    private fun showImagePreviewDialog() {
        currentImageUri?.let { uri ->
            // TODO: Implementar dialog de preview de imagen completa
            showSuccess("Imagen actual: ${imageManager.getFileName(uri)}")
        }
    }
    
    private fun showSuccess(message: String) {
        Snackbar.make(this, message, Snackbar.LENGTH_SHORT).show()
    }
    
    private fun showError(message: String) {
        Snackbar.make(this, message, Snackbar.LENGTH_LONG).show()
    }
    
    /**
     * Métodos públicos para control externo
     */
    fun setImageFromUrl(url: String) {
        if (url.isNotBlank()) {
            loadImageFromUrl(url)
        }
    }
    
    fun setImageFromUri(uri: Uri) {
        currentImageUri = uri
        hasImage = true
        updateImageState()
        ImageLoader.loadRoundedImage(context, binding.ivSelectedImage, uri)
    }
    
    fun getCurrentImageUri(): Uri? = currentImageUri
    
    fun hasSelectedImage(): Boolean = hasImage
    
    fun clearImage() {
        removeImage()
    }
}