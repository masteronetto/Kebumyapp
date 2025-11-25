package com.example.kebumy_app.ui.admin.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.kebumy_app.R

/**
 * Adaptador para mostrar imágenes adicionales con opción de eliminar
 */
class AdditionalImagesEditAdapter(
    private val onRemoveImage: (String) -> Unit
) : RecyclerView.Adapter<AdditionalImagesEditAdapter.ImageViewHolder>() {

    private val images = mutableListOf<String>()

    fun updateImages(newImages: List<String>) {
        val diffCallback = object : DiffUtil.Callback() {
            override fun getOldListSize() = images.size
            override fun getNewListSize() = newImages.size
            override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int) =
                images[oldItemPosition] == newImages[newItemPosition]
            override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int) =
                images[oldItemPosition] == newImages[newItemPosition]
        }
        val diffResult = DiffUtil.calculateDiff(diffCallback)
        images.clear()
        images.addAll(newImages)
        diffResult.dispatchUpdatesTo(this)
    }

    fun removeImage(imageUrl: String) {
        val position = images.indexOf(imageUrl)
        if (position != -1) {
            images.removeAt(position)
            notifyItemRemoved(position)
            onRemoveImage(imageUrl)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ImageViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_additional_image_edit, parent, false)
        return ImageViewHolder(view)
    }

    override fun onBindViewHolder(holder: ImageViewHolder, position: Int) {
        holder.bind(images[position])
    }

    override fun getItemCount() = images.size

    inner class ImageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val imageView: ImageView = itemView.findViewById(R.id.imageView)
        private val btnRemove: ImageButton = itemView.findViewById(R.id.btnRemoveImage)

        fun bind(imageUrl: String) {
            Glide.with(itemView.context)
                .load(imageUrl)
                .centerCrop()
                .placeholder(R.drawable.ic_launcher_foreground)
                .error(R.drawable.ic_launcher_foreground)
                .into(imageView)

            btnRemove.setOnClickListener {
                removeImage(imageUrl)
            }
        }
    }
}
