package com.example.kebumy_app.ui.payment

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.kebumy_app.R
import com.example.kebumy_app.data.local.CartManager
import com.example.kebumy_app.data.local.PreferencesManager
import com.example.kebumy_app.data.models.CreateOrderRequest
import com.example.kebumy_app.data.repository.OrderRepository
import com.example.kebumy_app.data.repository.StripePaymentRepository
import com.example.kebumy_app.data.api.ApiResult
import com.example.kebumy_app.databinding.ActivityPaymentBinding
import com.example.kebumy_app.ui.client.ClientActivity
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

/**
 * Activity para procesar el pago del carrito
 * Incluye múltiples métodos de pago y simulación de procesamiento
 */
class PaymentActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityPaymentBinding
    private lateinit var preferencesManager: PreferencesManager
    private lateinit var cartManager: CartManager
    private lateinit var orderRepository: OrderRepository
    private lateinit var stripePaymentRepository: StripePaymentRepository
    
    private var selectedPaymentMethod = ""
    private var totalAmount = 0
    private var shippingCost = 3000 // Costo fijo de envío
    
    companion object {
        const val EXTRA_TOTAL_AMOUNT = "total_amount"
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPaymentBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        initializeComponents()
        setupUI()
        setupPaymentMethods()
        setupButtons()
        
        // Obtener total del carrito
        totalAmount = intent.getIntExtra(EXTRA_TOTAL_AMOUNT, 0)
        updateTotalDisplay()
    }
    
    private fun initializeComponents() {
        preferencesManager = PreferencesManager(this)
        cartManager = CartManager(this)
        orderRepository = OrderRepository(this, preferencesManager)
        stripePaymentRepository = StripePaymentRepository(this, preferencesManager)
        
        // Inicializar Stripe
        stripePaymentRepository.initializeStripe()
    }
    
    private fun setupUI() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = "Procesar Pago"
        }
        
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }
    
    private fun setupPaymentMethods() {
        // PayPal
        binding.cardPaypal.setOnClickListener {
            selectPaymentMethod("paypal", binding.cardPaypal)
        }
        
        // WebPay (Transbank)
        binding.cardWebpay.setOnClickListener {
            selectPaymentMethod("webpay", binding.cardWebpay)
        }
        
        // Tarjeta de Crédito
        binding.cardCreditCard.setOnClickListener {
            selectPaymentMethod("credit_card", binding.cardCreditCard)
        }
        
        // Transferencia Bancaria
        binding.cardBankTransfer.setOnClickListener {
            selectPaymentMethod("bank_transfer", binding.cardBankTransfer)
        }
    }
    
    private fun selectPaymentMethod(method: String, selectedCard: View) {
        // Resetear selección anterior
        binding.cardPaypal.setBackgroundResource(R.drawable.card_background)
        binding.cardWebpay.setBackgroundResource(R.drawable.card_background)
        binding.cardCreditCard.setBackgroundResource(R.drawable.card_background)
        binding.cardBankTransfer.setBackgroundResource(R.drawable.card_background)
        
        // Seleccionar nuevo método
        selectedCard.setBackgroundResource(R.drawable.card_background_selected)
        selectedPaymentMethod = method
        
        // Actualizar información específica del método
        when (method) {
            "paypal" -> {
                binding.textPaymentInfo.text = "Serás redirigido a PayPal para completar el pago de forma segura."
            }
            "webpay" -> {
                binding.textPaymentInfo.text = "Utiliza WebPay de Transbank para pagar con tarjetas chilenas de forma segura."
            }
            "credit_card" -> {
                binding.textPaymentInfo.text = "Ingresa los datos de tu tarjeta de crédito o débito."
                showCreditCardForm()
            }
            "bank_transfer" -> {
                binding.textPaymentInfo.text = "Recibirás los datos bancarios para realizar la transferencia."
            }
        }
        
        binding.btnProcessPayment.isEnabled = true
    }
    
    private fun showCreditCardForm() {
        binding.layoutCreditCardForm.visibility = View.VISIBLE
    }
    
    private fun hideCreditCardForm() {
        binding.layoutCreditCardForm.visibility = View.GONE
    }
    
    private fun setupButtons() {
        binding.btnProcessPayment.setOnClickListener {
            if (validatePaymentData()) {
                processPayment()
            }
        }
        
        binding.btnProcessPayment.isEnabled = false
    }
    
    private fun validatePaymentData(): Boolean {
        if (selectedPaymentMethod.isEmpty()) {
            Toast.makeText(this, "Selecciona un método de pago", Toast.LENGTH_SHORT).show()
            return false
        }
        
        val address = binding.editDeliveryAddress.text.toString().trim()
        val phone = binding.editDeliveryPhone.text.toString().trim()
        
        if (address.isEmpty()) {
            binding.editDeliveryAddress.error = "Ingresa una dirección de envío"
            return false
        }
        
        if (phone.isEmpty()) {
            binding.editDeliveryPhone.error = "Ingresa un teléfono de contacto"
            return false
        }
        
        // Validar datos de tarjeta de crédito si es necesario
        if (selectedPaymentMethod == "credit_card") {
            val cardNumber = binding.editCardNumber.text.toString().trim()
            val expiryDate = binding.editCardExpiry.text.toString().trim()
            val cvv = binding.editCardCvv.text.toString().trim()
            val cardName = binding.editCardName.text.toString().trim()
            
            if (cardNumber.isEmpty() || cardNumber.length < 16) {
                binding.editCardNumber.error = "Número de tarjeta inválido"
                return false
            }
            
            if (expiryDate.isEmpty() || !expiryDate.matches(Regex("\\d{2}/\\d{2}"))) {
                binding.editCardExpiry.error = "Fecha de vencimiento inválida (MM/AA)"
                return false
            }
            
            if (cvv.isEmpty() || cvv.length < 3) {
                binding.editCardCvv.error = "CVV inválido"
                return false
            }
            
            if (cardName.isEmpty()) {
                binding.editCardName.error = "Ingresa el nombre del titular"
                return false
            }
        }
        
        return true
    }
    
    private fun processPayment() {
        binding.btnProcessPayment.isEnabled = false
        binding.progressPayment.visibility = View.VISIBLE
        binding.textPaymentStatus.text = "Procesando pago..."
        
        lifecycleScope.launch {
            try {
                when (selectedPaymentMethod) {
                    "credit_card" -> {
                        // Procesar con Stripe para tarjetas de crédito
                        processStripePayment()
                    }
                    "paypal", "webpay", "bank_transfer" -> {
                        // Mantener simulación para otros métodos por ahora
                        simulatePaymentProcessing()
                        createOrder()
                    }
                    else -> {
                        throw Exception("Método de pago no soportado")
                    }
                }
            } catch (e: Exception) {
                handlePaymentError(e)
            }
        }
    }
    
    /**
     * Procesar pago real con Stripe (SIMULADO para desarrollo)
     */
    private suspend fun processStripePayment() {
        binding.textPaymentStatus.text = "Validando datos de tarjeta..."
        
        // Obtener datos de la tarjeta con los IDs correctos
        val cardNumber = binding.editCardNumber.text.toString().replace(" ", "")
        val expiryDate = binding.editCardExpiry.text.toString().trim()
        val cvc = binding.editCardCvv.text.toString().trim()
        val holderName = binding.editCardName.text.toString().trim()
        
        // Validar datos de entrada
        if (!validateCardInputs(cardNumber, expiryDate, cvc, holderName)) {
            throw Exception("Por favor verifica los datos de la tarjeta")
        }
        
        // Parsear fecha de expiración
        val expiryParts = expiryDate.split("/")
        if (expiryParts.size != 2) {
            throw Exception("Formato de fecha de expiración inválido (MM/YY)")
        }
        
        val expiryMonth = expiryParts[0].toIntOrNull() ?: throw Exception("Mes de expiración inválido")
        val expiryYear = 2000 + (expiryParts[1].toIntOrNull() ?: throw Exception("Año de expiración inválido"))
        
        // Validar datos con Stripe (simulado)
        binding.textPaymentStatus.text = "Validando tarjeta..."
        val validationResult = stripePaymentRepository.validateCardData(cardNumber, expiryMonth, expiryYear, cvc)
        
        if (!validationResult.isValid) {
            throw Exception("Datos de tarjeta inválidos: ${validationResult.errorMessage ?: "Verifica la información"}")
        }
        
        // Crear Payment Intent (simulado)
        binding.textPaymentStatus.text = "Creando transacción..."
        val totalInDollars = (totalAmount + shippingCost) / 1000.0 // Convertir a dólares
        val currentUser = preferencesManager.getLoggedInUser()
        
        val paymentIntentResult = stripePaymentRepository.createPaymentIntent(
            amount = totalInDollars,
            currency = "usd",
            description = "Compra en Kebumy App",
            customerEmail = currentUser?.email,
            orderMetadata = mapOf(
                "user_id" to (currentUser?.id?.toString() ?: "unknown"),
                "total_amount" to totalAmount.toString()
            )
        )
        
        when (paymentIntentResult) {
            is ApiResult.Success -> {
                val paymentIntent = paymentIntentResult.data
                
                // Crear Payment Method (simulado)
                binding.textPaymentStatus.text = "Procesando pago..."
                val paymentMethodResult = stripePaymentRepository.createPaymentMethod(
                    cardNumber, expiryMonth, expiryYear, cvc, holderName
                )
                
                when (paymentMethodResult) {
                    is ApiResult.Success -> {
                        val paymentMethod = paymentMethodResult.data
                        
                        // Simular procesamiento exitoso
                        binding.textPaymentStatus.text = "Confirmando pago..."
                        kotlinx.coroutines.delay(2000)
                        
                        // Confirmar pago en el servidor (simulado)
                        val confirmResult = stripePaymentRepository.confirmPayment(
                            paymentIntentId = paymentIntent.paymentIntentId,
                            paymentMethodId = paymentMethod.id
                        )
                        
                        when (confirmResult) {
                            is ApiResult.Success -> {
                                // ✅ CREAR ORDEN - Se enviará tanto al admin como al usuario
                                binding.textPaymentStatus.text = "Creando pedido..."
                                createOrder()
                            }
                            is ApiResult.Error -> {
                                throw Exception("Error al confirmar pago: ${confirmResult.message}")
                            }
                            else -> {
                                throw Exception("Error desconocido al confirmar pago")
                            }
                        }
                    }
                    is ApiResult.Error -> {
                        throw Exception("Error al procesar tarjeta: ${paymentMethodResult.message}")
                    }
                    else -> {
                        throw Exception("Error desconocido al procesar tarjeta")
                    }
                }
            }
            is ApiResult.Error -> {
                throw Exception("Error al crear transacción: ${paymentIntentResult.message}")
            }
            else -> {
                throw Exception("Error desconocido al crear transacción")
            }
        }
    }
    
    /**
     * Validar inputs de tarjeta
     */
    private fun validateCardInputs(cardNumber: String, expiryDate: String, cvc: String, holderName: String): Boolean {
        return cardNumber.isNotBlank() && cardNumber.length >= 13 &&
               expiryDate.matches(Regex("\\d{2}/\\d{2}")) &&
               cvc.isNotBlank() && cvc.length in 3..4 &&
               holderName.isNotBlank()
    }
    
    private suspend fun simulatePaymentProcessing() {
        // Simular tiempo de procesamiento según el método de pago
        val processingTime = when (selectedPaymentMethod) {
            "paypal" -> 3000L
            "webpay" -> 2000L
            "credit_card" -> 2500L
            "bank_transfer" -> 1000L
            else -> 2000L
        }
        
        binding.textPaymentStatus.text = "Conectando con ${getPaymentMethodName()}..."
        kotlinx.coroutines.delay(processingTime / 2)
        
        binding.textPaymentStatus.text = "Validando pago..."
        kotlinx.coroutines.delay(processingTime / 2)
        
        // Simular éxito del pago (en producción sería respuesta real del procesador)
        val paymentSuccess = true // En producción esto vendría de la API de pago
        
        if (!paymentSuccess) {
            throw Exception("El pago fue rechazado. Verifica los datos e intenta nuevamente.")
        }
    }
    
    private suspend fun createOrder() {
        val currentUser = preferencesManager.getLoggedInUser()
        if (currentUser == null) {
            throw Exception("Usuario no encontrado")
        }
        
        val cartItems = cartManager.getCartItems()
        if (cartItems.isEmpty()) {
            throw Exception("El carrito está vacío")
        }
        
        val currentDate = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        
        val deliveryAddress = binding.editDeliveryAddress.text.toString().trim()
        val deliveryPhone = binding.editDeliveryPhone.text.toString().trim()
        val orderNotes = binding.editOrderNotes.text.toString().trim().ifEmpty { null }
        
        // Log para depuración
        Log.d("PaymentActivity", "Datos de envío - Dirección: '$deliveryAddress', Teléfono: '$deliveryPhone', Notas: '$orderNotes'")
        
        val orderRequest = CreateOrderRequest(
            userId = currentUser.id,
            orderDate = currentDate,
            status = "pending",
            shippingTotal = shippingCost,
            purchaseTotal = totalAmount,
            paymentMethod = selectedPaymentMethod,
            paymentStatus = "paid",
            deliveryAddress = deliveryAddress,
            deliveryPhone = deliveryPhone,
            notes = orderNotes
        )
        
        val result = orderRepository.createOrder(orderRequest, cartItems)
        
        when (result) {
            is com.example.kebumy_app.data.api.ApiResult.Success -> {
                // Limpiar carrito después de orden exitosa
                cartManager.clearCart()
                
                // Mostrar éxito y mostrar opciones de navegación
                binding.progressPayment.visibility = View.GONE
                binding.textPaymentStatus.text = "¡Pedido creado exitosamente! #${result.data.id}"
                
                Toast.makeText(this@PaymentActivity, "¡Pedido creado exitosamente! ID: ${result.data.id}", Toast.LENGTH_LONG).show()
                
                // Mostrar diálogo con opciones de navegación
                showNavigationOptionsDialog()
            }
            is com.example.kebumy_app.data.api.ApiResult.Error -> {
                throw Exception("Error al crear el pedido: ${result.message}")
            }
            else -> {
                throw Exception("Error desconocido al crear el pedido")
            }
        }
    }
    
    private fun handlePaymentError(error: Throwable) {
        binding.progressPayment.visibility = View.GONE
        binding.textPaymentStatus.text = "Error en el pago"
        binding.btnProcessPayment.text = "Intentar Nuevamente"
        binding.btnProcessPayment.isEnabled = true
        
        Toast.makeText(this, error.message ?: "Error desconocido", Toast.LENGTH_LONG).show()
    }
    
    private fun getPaymentMethodName(): String {
        return when (selectedPaymentMethod) {
            "paypal" -> "PayPal"
            "webpay" -> "WebPay"
            "credit_card" -> "Tarjeta de Crédito"
            "bank_transfer" -> "Transferencia Bancaria"
            else -> "Procesador de Pago"
        }
    }
    
    private fun updateTotalDisplay() {
        val subtotal = totalAmount
        val total = subtotal + shippingCost
        
        binding.textSubtotal.text = "$$subtotal"
        binding.textShipping.text = "$$shippingCost"
        binding.textTotal.text = "$$total"
    }
    
    private fun goToOrders() {
        val intent = Intent(this, ClientActivity::class.java)
        intent.putExtra("open_orders", true)
        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
        startActivity(intent)
        finish()
    }
    
    private fun showNavigationOptionsDialog() {
        val dialog = android.app.AlertDialog.Builder(this)
            .setTitle("¡Pedido Exitoso! 🎉")
            .setMessage("Tu pedido ha sido creado exitosamente. ¿Qué te gustaría hacer ahora?")
            .setPositiveButton("Ver Mis Pedidos") { _, _ ->
                goToOrders()
            }
            .setNeutralButton("Seguir Comprando") { _, _ ->
                goToCatalog()
            }
            .setNegativeButton("Salir") { _, _ ->
                finish()
            }
            .setCancelable(false)
            .create()
            
        dialog.show()
    }
    
    private fun goToCatalog() {
        val intent = Intent(this, ClientActivity::class.java)
        intent.putExtra("open_catalog", true)
        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
        startActivity(intent)
        finish()
    }
}