package com.example.kebumy_app.ui.components

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.example.kebumy_app.R

class QuantitySelector @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    private val decreaseButton: Button
    private val increaseButton: Button
    private val quantityText: TextView
    
    private var quantity: Int = 1
        set(value) {
            field = maxOf(1, value) // Mínimo 1
            updateDisplay()
            onQuantityChanged?.invoke(field)
        }
    
    private var maxQuantity: Int = 99
    private var minQuantity: Int = 1
    
    var onQuantityChanged: ((Int) -> Unit)? = null

    init {
        orientation = HORIZONTAL
        
        // Inflar el layout
        LayoutInflater.from(context).inflate(R.layout.quantity_selector, this, true)
        
        // Obtener referencias
        decreaseButton = findViewById(R.id.btn_decrease)
        increaseButton = findViewById(R.id.btn_increase)
        quantityText = findViewById(R.id.txt_quantity)
        
        // Configurar listeners
        setupClickListeners()
        updateDisplay()
        updateButtonStates()
    }
    
    private fun setupClickListeners() {
        decreaseButton.setOnClickListener {
            if (quantity > minQuantity) {
                quantity--
            }
        }
        
        increaseButton.setOnClickListener {
            if (quantity < maxQuantity) {
                quantity++
            }
        }
    }
    
    private fun updateDisplay() {
        quantityText.text = quantity.toString()
        updateButtonStates()
    }
    
    private fun updateButtonStates() {
        decreaseButton.isEnabled = quantity > minQuantity
        increaseButton.isEnabled = quantity < maxQuantity
        
        // Cambiar alpha para indicar estado
        decreaseButton.alpha = if (decreaseButton.isEnabled) 1.0f else 0.5f
        increaseButton.alpha = if (increaseButton.isEnabled) 1.0f else 0.5f
    }
    
    // Métodos públicos
    fun setQuantityValue(newQuantity: Int) {
        quantity = newQuantity
    }
    
    fun getQuantity(): Int = quantity
    
    fun setRange(min: Int, max: Int) {
        minQuantity = min
        maxQuantity = max
        if (quantity < min) quantity = min
        if (quantity > max) quantity = max
        updateButtonStates()
    }
}