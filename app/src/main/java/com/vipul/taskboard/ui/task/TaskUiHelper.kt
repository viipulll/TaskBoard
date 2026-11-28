package com.vipul.taskboard.ui.task

import android.app.DatePickerDialog
import android.content.Context
import android.content.res.ColorStateList
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.vipul.taskboard.R
import com.vipul.taskboard.data.model.TaskPriority
import com.vipul.taskboard.data.model.TaskStatus
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Shared UI helpers for status/priority toggle buttons and date selection across Create/Edit task screens.
 */
object TaskUiHelper {

    fun updateStatusButtons(
        context: Context,
        selected: TaskStatus,
        btnTodo: MaterialButton,
        btnInProgress: MaterialButton,
        btnDone: MaterialButton
    ) {
        val mapping = listOf(
            btnTodo to TaskStatus.TODO,
            btnInProgress to TaskStatus.IN_PROGRESS,
            btnDone to TaskStatus.COMPLETED
        )
        val primaryColor = ContextCompat.getColor(context, R.color.primary)
        val onPrimaryColor = ContextCompat.getColor(context, R.color.on_primary)
        val transparent = ContextCompat.getColor(context, android.R.color.transparent)
        val onSurface = ContextCompat.getColor(context, R.color.on_surface)
        val outlineColor = ContextCompat.getColor(context, R.color.outline)

        for ((button, status) in mapping) {
            val isSelected = status == selected
            if (isSelected) {
                button.backgroundTintList = ColorStateList.valueOf(primaryColor)
                button.setTextColor(onPrimaryColor)
                button.strokeWidth = 0
            } else {
                button.backgroundTintList = ColorStateList.valueOf(transparent)
                button.setTextColor(onSurface)
                button.strokeColor = ColorStateList.valueOf(outlineColor)
                button.strokeWidth = 2
            }
        }
    }

    fun updatePriorityButtons(
        context: Context,
        selected: TaskPriority,
        btnLow: MaterialButton,
        btnMedium: MaterialButton,
        btnHigh: MaterialButton
    ) {
        val transparent = ContextCompat.getColor(context, android.R.color.transparent)
        val onSurface = ContextCompat.getColor(context, R.color.on_surface)
        val outlineColor = ContextCompat.getColor(context, R.color.outline)
        val primaryFixed = ContextCompat.getColor(context, R.color.primary_fixed)
        val onPrimaryFixed = ContextCompat.getColor(context, R.color.on_primary_fixed)
        val tertiaryContainer = ContextCompat.getColor(context, R.color.tertiary_container)
        val tertiary = ContextCompat.getColor(context, R.color.tertiary)
        val errorContainer = ContextCompat.getColor(context, R.color.error_container)
        val error = ContextCompat.getColor(context, R.color.error)

        val mapping = listOf(
            Triple(btnLow, TaskPriority.LOW, tertiaryContainer to tertiary),
            Triple(btnMedium, TaskPriority.MEDIUM, primaryFixed to onPrimaryFixed),
            Triple(btnHigh, TaskPriority.HIGH, errorContainer to error)
        )

        for ((button, priority, colors) in mapping) {
            if (priority == selected) {
                button.backgroundTintList = ColorStateList.valueOf(colors.first)
                button.setTextColor(colors.second)
                button.strokeWidth = 0
            } else {
                button.backgroundTintList = ColorStateList.valueOf(transparent)
                button.setTextColor(onSurface)
                button.strokeColor = ColorStateList.valueOf(outlineColor)
                button.strokeWidth = 2
            }
        }
    }

    fun showDueDatePicker(context: Context, onDateSelected: (String) -> Unit) {
        val cal = Calendar.getInstance()
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                cal.set(year, month, dayOfMonth)
                val formatter = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                onDateSelected(formatter.format(cal.time))
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }
}
