package com.example.lab7

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.NumberPicker

class TimePickerDialog(
    context: Context,
    private val onTimeSelected: (minutes: Int, seconds: Int) -> Unit
) : Dialog(context) {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.dialog_time_picker)

        val minutePicker = findViewById<NumberPicker>(R.id.minutePicker)
        val secondPicker = findViewById<NumberPicker>(R.id.secondPicker)
        val buttonOk = findViewById<Button>(R.id.buttonOk)
        val buttonCancel = findViewById<Button>(R.id.buttonCancel)

        // Настройка выбора минут (0-59)
        minutePicker.minValue = 0
        minutePicker.maxValue = 59
        minutePicker.value = 3 // значение по умолчанию

        // Настройка выбора секунд (0-59)
        secondPicker.minValue = 0
        secondPicker.maxValue = 59
        secondPicker.value = 0 // значение по умолчанию

        buttonOk.setOnClickListener {
            val minutes = minutePicker.value
            val seconds = secondPicker.value
            onTimeSelected(minutes, seconds)
            dismiss()
        }

        buttonCancel.setOnClickListener {
            dismiss()
        }
    }
}