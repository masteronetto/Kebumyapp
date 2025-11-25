package com.example.kebumy_app.ui.admin.adapters

import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.example.kebumy_app.R
import com.example.kebumy_app.utils.ImageUtils

class SelectedImagesAdapter(
    private val images: MutableList<Uri>,
    private val onImageRemoved: (position: Int) -> Unit
) : RecyclerView.Adapter<SelectedImagesAdapter.ImageViewHolder>() {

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
        val imageUri = images[position]
        
        // Cargar imagen usando ImageUtils
        ImageUtils.loadImageFromAnySource(
            context = holder.itemView.context,
            imageView = holder.imageView,
            imageSource = imageUri.toString(),
            placeholder = R.drawable.ic_image_placeholder
        )

        // Configurar botón de eliminación
        holder.btnRemove.setOnClickListener {
            val currentPosition = holder.adapterPosition
            if (currentPosition != RecyclerView.NO_POSITION) {
                images.removeAt(currentPosition)
                notifyItemRemoved(currentPosition)
                notifyItemRangeChanged(currentPosition, images.size)
                onImageRemoved(currentPosition)
            }
        }
    }

    override fun getItemCount(): Int = images.size

    fun addImages(newImages: List<Uri>) {
        val startPosition = images.size
        images.addAll(newImages)
        notifyItemRangeInserted(startPosition, newImages.size)
    }

    fun addImage(imageUri: Uri) {
        images.add(imageUri)
        notifyItemInserted(images.size - 1)
    }

    fun clearImages() {
        val size = images.size
        images.clear()
        notifyItemRangeRemoved(0, size)
    }

    fun getImages(): List<Uri> = images.toList()
}