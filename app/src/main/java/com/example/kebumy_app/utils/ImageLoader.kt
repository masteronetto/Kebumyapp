package com.example.kebumy_app.utils

import android.content.Context
import android.graphics.drawable.Drawable
import android.net.Uri
import android.widget.ImageView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.load.resource.bitmap.CenterCrop
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.Target
import com.example.kebumy_app.R

/**
 * Helper para cargar imágenes con Glide
 * Maneja URLs, URIs locales, recursos y estados de error
 */
object ImageLoader {
    
    /**
     * Carga imagen desde cualquier fuente con configuración básica
     */
    fun loadImage(
        context: Context,
        imageView: ImageView,
        source: Any?, // String (URL), Uri, File, Resource ID
        placeholder: Int = R.mipmap.ic_launcher,
        error: Int = R.mipmap.ic_launcher,
        onLoadSuccess: (() -> Unit)? = null,
        onLoadError: (() -> Unit)? = null
    ) {
        Glide.with(context)
            .load(source)
            .placeholder(placeholder)
            .error(error)
            .centerCrop()
            .listener(object : RequestListener<Drawable> {
                override fun onLoadFailed(
                    e: GlideException?,
                    model: Any?,
                    target: Target<Drawable>?,
                    isFirstResource: Boolean
                ): Boolean {
                    onLoadError?.invoke()
                    return false
                }
                
                override fun onResourceReady(
                    resource: Drawable?,
                    model: Any?,
                    target: Target<Drawable>?,
                    dataSource: DataSource?,
                    isFirstResource: Boolean
                ): Boolean {
                    onLoadSuccess?.invoke()
                    return false
                }
            })
            .into(imageView)
    }
    
    /**
     * Carga imagen con esquinas redondeadas
     */
    fun loadRoundedImage(
        context: Context,
        imageView: ImageView,
        source: Any?,
        cornerRadius: Int = 16,
        placeholder: Int = R.mipmap.ic_launcher,
        error: Int = R.mipmap.ic_launcher
    ) {
        Glide.with(context)
            .load(source)
            .placeholder(placeholder)
            .error(error)
            .transform(CenterCrop(), RoundedCorners(cornerRadius))
            .into(imageView)
    }
    
    /**
     * Carga imagen circular (para avatares)
     */
    fun loadCircularImage(
        context: Context,
        imageView: ImageView,
        source: Any?,
        placeholder: Int = R.mipmap.ic_launcher,
        error: Int = R.mipmap.ic_launcher
    ) {
        Glide.with(context)
            .load(source)
            .placeholder(placeholder)
            .error(error)
            .circleCrop()
            .into(imageView)
    }
    
    /**
     * Carga imagen de producto con configuración específica
     */
    fun loadProductImage(
        context: Context,
        imageView: ImageView,
        imageUrl: String?,
        onLoadSuccess: (() -> Unit)? = null,
        onLoadError: (() -> Unit)? = null
    ) {
        val source = if (imageUrl.isNullOrBlank()) {
            R.drawable.ic_launcher_foreground // Placeholder para productos sin imagen
        } else {
            // Si es una URL de Xano, asegurar que tenga el protocolo correcto
            if (imageUrl.startsWith("http")) {
                imageUrl
            } else if (imageUrl.startsWith("//")) {
                "https:$imageUrl"
            } else if (imageUrl.startsWith("/")) {
                "https://x8ki-letl-twmt.n7.xano.io$imageUrl"
            } else {
                imageUrl
            }
        }
        
        loadRoundedImage(
            context = context,
            imageView = imageView,
            source = source,
            cornerRadius = 12,
            placeholder = R.drawable.ic_launcher_foreground,
            error = R.drawable.ic_launcher_foreground
        )
        
        // Agregar listeners si se proporcionan
        if (onLoadSuccess != null || onLoadError != null) {
            Glide.with(context)
                .load(source)
                .listener(object : RequestListener<Drawable> {
                    override fun onLoadFailed(
                        e: GlideException?,
                        model: Any?,
                        target: Target<Drawable>?,
                        isFirstResource: Boolean
                    ): Boolean {
                        onLoadError?.invoke()
                        return false
                    }
                    
                    override fun onResourceReady(
                        resource: Drawable?,
                        model: Any?,
                        target: Target<Drawable>?,
                        dataSource: DataSource?,
                        isFirstResource: Boolean
                    ): Boolean {
                        onLoadSuccess?.invoke()
                        return false
                    }
                })
                .into(imageView)
        }
    }
    
    /**
     * Carga imagen de usuario/avatar
     */
    fun loadUserAvatar(
        context: Context,
        imageView: ImageView,
        avatarUrl: String?
    ) {
        loadCircularImage(
            context = context,
            imageView = imageView,
            source = if (avatarUrl.isNullOrBlank()) {
                R.drawable.ic_launcher_foreground // Icono por defecto de usuario
            } else {
                avatarUrl
            },
            placeholder = R.drawable.ic_launcher_foreground,
            error = R.drawable.ic_launcher_foreground
        )
    }
    
    /**
     * Precargar imagen en caché
     */
    fun preloadImage(context: Context, url: String) {
        Glide.with(context)
            .load(url)
            .preload()
    }
    
    /**
     * Precargar múltiples imágenes
     */
    fun preloadImages(context: Context, urls: List<String>) {
        urls.forEach { url ->
            preloadImage(context, url)
        }
    }
    
    /**
     * Limpiar caché de Glide
     */
    fun clearCache(context: Context) {
        Glide.get(context).clearMemory()
        Thread {
            Glide.get(context).clearDiskCache()
        }.start()
    }
}