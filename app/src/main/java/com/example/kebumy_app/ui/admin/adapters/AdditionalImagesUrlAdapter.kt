package com.example.kebumy_app.ui.admin.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.example.kebumy_app.R
import com.example.kebumy_app.utils.ImageLoader

/**
 * Adaptador para mostrar imágenes adicionales desde URLs con opción de eliminar
 */
class AdditionalImagesUrlAdapter(
    private val imageUrls: MutableList<String>,
    private val onImageRemoved: (position: Int) -> Unit
) : RecyclerView.Adapter<AdditionalImagesUrlAdapter.ImageViewHolder>() {

    class ImageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imageView: ImageView = itemView.findViewById(R.id.img_selected)
        val btnRemove: ImageButton = itemView.findViewById(R.id.btn_remove_image)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ImageViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_selected_image, parent, false)
        return ImageViewHolder(view)
    }

    override fun onBindViewHolder(holder: ImageViewHolder, position: Int) {
        val imageUrl = imageUrls[position]
        
        // Cargar imagen usando ImageLoader
        ImageLoader.loadImage(
            context = holder.itemView.context,
             imageView = holder.imageView,
            source = imageUrl,
            placeholder = R.drawable.ic_launcher_background
        )

        // Configurar botón de eliminación
        holder.btnRemove.setOnClickListener {
            val currentPosition = holder.adapterPosition
            if (currentPosition != RecyclerView.NO_POSITION) {
                imageUrls.removeAt(currentPosition)
                notifyItemRemoved(currentPosition)
                notifyItemRangeChanged(currentPosition, imageUrls.size)
                onImageRemoved(currentPosition)
            }
        }
    }

    override fun getItemCount(): Int = imageUrls.size

    fun addImageUrl(imageUrl: String) {
        imageUrls.add(imageUrl)
        notifyItemInserted(imageUrls.size - 1)
    }

    fun clearImages() {
        val size = imageUrls.size
        imageUrls.clear()
        notifyItemRangeRemoved(0, size)
    }

    fun getImageUrls(): List<String> = imageUrls.toList()
}
