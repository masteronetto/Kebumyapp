package com.example.kebumy_app.ui.components.carousel

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.DiffUtil
import com.example.kebumy_app.databinding.ItemCarouselImageBinding
import com.example.kebumy_app.utils.ImageUtils

/**
 * Adaptador para el carrusel de imágenes usando ViewPager2
 */
class ImageCarouselAdapter(
    private var imageUrls: List<String> = emptyList(),
    private val onImageClick: ((String, Int) -> Unit)? = null
) : RecyclerView.Adapter<ImageCarouselAdapter.ImageViewHolder>() {

    fun updateImages(newImageUrls: List<String>) {
        val diffCallback = object : DiffUtil.Callback() {
            override fun getOldListSize() = imageUrls.size
            override fun getNewListSize() = newImageUrls.size
            override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                return imageUrls[oldItemPosition] == newImageUrls[newItemPosition]
            }
            override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                return imageUrls[oldItemPosition] == newImageUrls[newItemPosition]
            }
        }
        val diffResult = DiffUtil.calculateDiff(diffCallback)
        imageUrls = newImageUrls
        diffResult.dispatchUpdatesTo(this)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ImageViewHolder {
        val binding = ItemCarouselImageBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ImageViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ImageViewHolder, position: Int) {
        holder.bind(imageUrls[position], position)
    }

    override fun getItemCount(): Int = imageUrls.size

    inner class ImageViewHolder(
        private val binding: ItemCarouselImageBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(imageUrl: String, position: Int) {
            // Cargar imagen usando ImageUtils
            ImageUtils.loadProductImage(
                context = binding.root.context,
                imageView = binding.imageView,
                imageUrl = imageUrl,
                placeholder = com.example.kebumy_app.R.drawable.ic_image_placeholder
            )

            // Configurar click listener
            binding.imageView.setOnClickListener {
                onImageClick?.invoke(imageUrl, position)
            }
        }
    }
}