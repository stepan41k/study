package com.example.lab2app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.CalendarContract
import android.util.Patterns
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.lifecycleScope
import com.example.lab2app.databinding.ActivityMainBinding
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointForward
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private val Context.dataStore by preferencesDataStore(name = "order_draft")

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    // Selected delivery slot (milliseconds). Null means "not chosen".
    private var selectedDateTimeMillis: Long? = null

    // Holds the last confirmed order so the user can add it to calendar.
    private var lastConfirmedOrder: Order? = null

    // Runtime permission launcher (POST_NOTIFICATIONS on Android 13+).
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                showSnackbar(getString(R.string.perm_notifications_granted))
            } else {
                // Do not block the app: explain and continue.
                showSnackbar(getString(R.string.perm_notifications_denied))
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupInputListeners()
        setupClickListeners()
        restoreDraft()
    }

    override fun onPause() {
        super.onPause()
        // Save draft when leaving the screen so data survives process death / rotation gaps.
        saveDraft()
    }

    // ---------------------- UI setup ----------------------

    private fun setupInputListeners() {
        // Clear validation errors as the user types (live feedback).
        binding.nameEdit.doAfterTextChanged {
            if (!it.isNullOrBlank()) binding.nameLayout.error = null
        }
        binding.phoneEdit.doAfterTextChanged {
            val value = it?.toString()?.trim().orEmpty()
            if (value.isNotEmpty() && Patterns.PHONE.matcher(value).matches()) {
                binding.phoneLayout.error = null
            }
        }
        binding.addressEdit.doAfterTextChanged {
            if (!it.isNullOrBlank()) binding.addressLayout.error = null
        }
        binding.paymentGroup.setOnCheckedChangeListener { _, _ ->
            binding.paymentErrorText.visibility = View.GONE
        }
    }

    private fun setupClickListeners() {
        binding.pickDateTimeButton.setOnClickListener { openDateTimePicker() }
        binding.dateTimeLayout.setEndIconOnClickListener { openDateTimePicker() }
        binding.dateTimeEdit.setOnClickListener { openDateTimePicker() }

        binding.submitButton.setOnClickListener { onSubmitClicked() }
        binding.clearButton.setOnClickListener { confirmClear() }
        binding.addToCalendarButton.setOnClickListener {
            val order = lastConfirmedOrder
            if (order == null) {
                showSnackbar(getString(R.string.error_datetime))
            } else {
                addOrderToCalendar(order)
            }
        }
    }

    // ---------------------- Validation ----------------------

    private fun validateForm(): Boolean {
        var ok = true

        val name = binding.nameEdit.text?.toString()?.trim().orEmpty()
        if (name.isEmpty()) {
            binding.nameLayout.error = getString(R.string.error_required_name)
            ok = false
        } else {
            binding.nameLayout.error = null
        }

        val phone = binding.phoneEdit.text?.toString()?.trim().orEmpty()
        if (phone.isEmpty() || !Patterns.PHONE.matcher(phone).matches()) {
            binding.phoneLayout.error = getString(R.string.error_phone)
            ok = false
        } else {
            binding.phoneLayout.error = null
        }

        val address = binding.addressEdit.text?.toString()?.trim().orEmpty()
        if (address.isEmpty()) {
            binding.addressLayout.error = getString(R.string.error_address)
            ok = false
        } else {
            binding.addressLayout.error = null
        }

        if (binding.paymentGroup.checkedRadioButtonId == -1) {
            binding.paymentErrorText.text = getString(R.string.error_payment)
            binding.paymentErrorText.visibility = View.VISIBLE
            ok = false
        } else {
            binding.paymentErrorText.visibility = View.GONE
        }

        if (selectedDateTimeMillis == null) {
            binding.dateTimeLayout.error = getString(R.string.error_datetime)
            ok = false
        } else {
            binding.dateTimeLayout.error = null
        }

        return ok
    }

    private fun collectOrder(): Order {
        return Order(
            name = binding.nameEdit.text?.toString()?.trim().orEmpty(),
            phone = binding.phoneEdit.text?.toString()?.trim().orEmpty(),
            address = binding.addressEdit.text?.toString()?.trim().orEmpty(),
            comment = binding.commentEdit.text?.toString()?.trim().orEmpty(),
            promo = binding.promoEdit.text?.toString()?.trim().orEmpty(),
            paymentMethod = selectedPaymentMethod(),
            deliveryDateTimeMillis = selectedDateTimeMillis ?: 0L
        )
    }

    private fun selectedPaymentMethod(): String {
        return when (binding.paymentGroup.checkedRadioButtonId) {
            R.id.paymentCash -> getString(R.string.payment_cash)
            R.id.paymentCard -> getString(R.string.payment_card)
            R.id.paymentOnline -> getString(R.string.payment_online)
            else -> ""
        }
    }

    // ---------------------- Date & time picker ----------------------

    private fun openDateTimePicker() {
        val constraints = CalendarConstraints.Builder()
            .setValidator(DateValidatorPointForward.now())
            .build()

        val datePicker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(R.string.label_datetime)
            .setSelection(selectedDateTimeMillis ?: MaterialDatePicker.todayInUtcMilliseconds())
            .setCalendarConstraints(constraints)
            .build()

        datePicker.addOnPositiveButtonClickListener { utcDate ->
            // MaterialDatePicker returns UTC midnight for the chosen date.
            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                timeInMillis = utcDate
            }
            openTimePicker(utcCal.get(Calendar.YEAR), utcCal.get(Calendar.MONTH), utcCal.get(Calendar.DAY_OF_MONTH))
        }
        datePicker.show(supportFragmentManager, "date_picker")
    }

    private fun openTimePicker(year: Int, month: Int, day: Int) {
        val now = Calendar.getInstance()
        val timePicker = MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_24H)
            .setHour(now.get(Calendar.HOUR_OF_DAY))
            .setMinute(now.get(Calendar.MINUTE))
            .setTitleText(R.string.label_datetime)
            .build()

        timePicker.addOnPositiveButtonClickListener {
            val picked = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, day)
                set(Calendar.HOUR_OF_DAY, timePicker.hour)
                set(Calendar.MINUTE, timePicker.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            // Do not accept a time in the past.
            if (picked.timeInMillis <= System.currentTimeMillis()) {
                binding.dateTimeLayout.error = getString(R.string.error_datetime)
                showSnackbar(getString(R.string.error_datetime))
                return@addOnPositiveButtonClickListener
            }

            selectedDateTimeMillis = picked.timeInMillis
            binding.dateTimeEdit.setText(formatDateTime(picked.timeInMillis))
            binding.dateTimeLayout.error = null
        }
        timePicker.show(supportFragmentManager, "time_picker")
    }

    private fun formatDateTime(millis: Long): String {
        val sdf = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("ru"))
        return sdf.format(millis)
    }

    // ---------------------- Submit / dialog ----------------------

    private fun onSubmitClicked() {
        if (!validateForm()) {
            showSnackbar("Проверьте поля формы")
            return
        }

        val order = collectOrder()
        val summary = buildSummary(order)

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_title)
            .setMessage(summary)
            .setNegativeButton(R.string.dialog_back, null)
            .setPositiveButton(R.string.dialog_confirm) { _, _ ->
                confirmOrder(order)
            }
            .show()
    }

    private fun buildSummary(order: Order): String {
        val comment = order.comment.ifBlank { getString(R.string.summary_no_comment) }
        val promo = order.promo.ifBlank { getString(R.string.summary_no_promo) }
        return listOf(
            getString(R.string.summary_name, order.name),
            getString(R.string.summary_phone, order.phone),
            getString(R.string.summary_address, order.address),
            getString(R.string.summary_comment, comment),
            getString(R.string.summary_promo, promo),
            getString(R.string.summary_payment, order.paymentMethod),
            getString(R.string.summary_datetime, formatDateTime(order.deliveryDateTimeMillis))
        ).joinToString("\n")
    }

    private fun confirmOrder(order: Order) {
        lastConfirmedOrder = order
        binding.addToCalendarButton.isEnabled = true

        // Clear draft after successful submission.
        clearFormFields()
        lifecycleScope.launch {
            clearDraftFromStore()
        }

        showSnackbar(getString(R.string.msg_submitted))
        maybeRequestNotificationPermission()
    }

    private fun confirmClear() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_clear_title)
            .setMessage(R.string.dialog_clear_message)
            .setNegativeButton(R.string.dialog_back, null)
            .setPositiveButton(R.string.btn_clear) { _, _ ->
                clearFormFields()
                lastConfirmedOrder = null
                binding.addToCalendarButton.isEnabled = false
                lifecycleScope.launch { clearDraftFromStore() }
                showSnackbar(getString(R.string.msg_cleared))
            }
            .show()
    }

    private fun clearFormFields() {
        binding.nameEdit.text?.clear()
        binding.phoneEdit.text?.clear()
        binding.addressEdit.text?.clear()
        binding.commentEdit.text?.clear()
        binding.promoEdit.text?.clear()
        binding.paymentGroup.clearCheck()
        binding.dateTimeEdit.text?.clear()
        selectedDateTimeMillis = null

        binding.nameLayout.error = null
        binding.phoneLayout.error = null
        binding.addressLayout.error = null
        binding.dateTimeLayout.error = null
        binding.paymentErrorText.visibility = View.GONE
    }

    // ---------------------- Draft storage (DataStore) ----------------------

    private fun saveDraft() {
        val name = binding.nameEdit.text?.toString().orEmpty()
        val phone = binding.phoneEdit.text?.toString().orEmpty()
        val address = binding.addressEdit.text?.toString().orEmpty()
        val comment = binding.commentEdit.text?.toString().orEmpty()
        val promo = binding.promoEdit.text?.toString().orEmpty()
        val payment = selectedPaymentMethod()
        val dateTime = selectedDateTimeMillis?.toString().orEmpty()

        // Don't write an empty draft over an empty store unnecessarily, but it's cheap; keep it simple.
        lifecycleScope.launch {
            dataStore.edit { prefs ->
                prefs[Keys.NAME] = name
                prefs[Keys.PHONE] = phone
                prefs[Keys.ADDRESS] = address
                prefs[Keys.COMMENT] = comment
                prefs[Keys.PROMO] = promo
                prefs[Keys.PAYMENT] = payment
                prefs[Keys.DATETIME] = dateTime
            }
        }
    }

    private fun restoreDraft() {
        lifecycleScope.launch {
            val prefs = dataStore.data.first()
            val name = prefs[Keys.NAME].orEmpty()
            val phone = prefs[Keys.PHONE].orEmpty()
            val address = prefs[Keys.ADDRESS].orEmpty()
            val comment = prefs[Keys.COMMENT].orEmpty()
            val promo = prefs[Keys.PROMO].orEmpty()
            val payment = prefs[Keys.PAYMENT].orEmpty()
            val dateTimeStr = prefs[Keys.DATETIME].orEmpty()

            if (name.isEmpty() && phone.isEmpty() && address.isEmpty() && comment.isEmpty() &&
                promo.isEmpty() && payment.isEmpty() && dateTimeStr.isEmpty()
            ) {
                return@launch
            }

            binding.nameEdit.setText(name)
            binding.phoneEdit.setText(phone)
            binding.addressEdit.setText(address)
            binding.commentEdit.setText(comment)
            binding.promoEdit.setText(promo)

            when (payment) {
                getString(R.string.payment_cash) -> binding.paymentGroup.check(R.id.paymentCash)
                getString(R.string.payment_card) -> binding.paymentGroup.check(R.id.paymentCard)
                getString(R.string.payment_online) -> binding.paymentGroup.check(R.id.paymentOnline)
            }

            val millis = dateTimeStr.toLongOrNull()
            if (millis != null && millis > 0L) {
                selectedDateTimeMillis = millis
                binding.dateTimeEdit.setText(formatDateTime(millis))
            }

            showSnackbar(getString(R.string.msg_saved_draft))
        }
    }

    private suspend fun clearDraftFromStore() {
        dataStore.edit { it.clear() }
    }

    // ---------------------- Runtime permission ----------------------

    private fun maybeRequestNotificationPermission() {
        // POST_NOTIFICATIONS is a runtime permission only on Android 13+.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

        when {
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED -> {
                // Already granted; nothing to do.
            }
            shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) -> {
                // Explain why we ask, then request.
                MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.perm_notifications_title)
                    .setMessage(R.string.perm_notifications_rationale)
                    .setNegativeButton(R.string.perm_not_now, null)
                    .setPositiveButton(R.string.perm_allow) { _, _ ->
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    .show()
            }
            else -> {
                // First time (or "don't ask again" not handled specially here): request directly.
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // ---------------------- Calendar intent ----------------------

    private fun addOrderToCalendar(order: Order) {
        val beginMs = order.deliveryDateTimeMillis
        val endMs = beginMs + 60 * 60 * 1000L // 1 hour delivery slot

        val description = buildString {
            append(getString(R.string.summary_name, order.name))
            append('\n')
            append(getString(R.string.summary_phone, order.phone))
            append('\n')
            append(getString(R.string.summary_address, order.address))
            append('\n')
            val comment = order.comment.ifBlank { getString(R.string.summary_no_comment) }
            append(getString(R.string.summary_comment, comment))
        }

        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, getString(R.string.calendar_title))
            putExtra(CalendarContract.Events.DESCRIPTION, description)
            putExtra(CalendarContract.Events.EVENT_LOCATION, order.address)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, beginMs)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMs)
            putExtra(CalendarContract.Events.HAS_ALARM, 1)
        }

        // Defensive check: there may be no calendar app on the device.
        if (intent.resolveActivity(packageManager) != null) {
            startActivity(intent)
            showSnackbar(getString(R.string.calendar_added))
        } else {
            showSnackbar(getString(R.string.calendar_no_app))
        }
    }

    // ---------------------- Utils ----------------------

    private fun showSnackbar(message: String) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
    }

    private data class Order(
        val name: String,
        val phone: String,
        val address: String,
        val comment: String,
        val promo: String,
        val paymentMethod: String,
        val deliveryDateTimeMillis: Long
    )

    private object Keys {
        val NAME = stringPreferencesKey("draft_name")
        val PHONE = stringPreferencesKey("draft_phone")
        val ADDRESS = stringPreferencesKey("draft_address")
        val COMMENT = stringPreferencesKey("draft_comment")
        val PROMO = stringPreferencesKey("draft_promo")
        val PAYMENT = stringPreferencesKey("draft_payment")
        val DATETIME = stringPreferencesKey("draft_datetime")
    }
}
