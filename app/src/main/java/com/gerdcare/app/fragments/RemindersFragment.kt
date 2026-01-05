package com.gerdcare.app.fragments

import android.app.TimePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.gerdcare.app.R
import com.gerdcare.app.adapters.ReminderAdapter
import com.gerdcare.app.models.Reminder
import com.gerdcare.app.utils.ReminderManager
import java.util.*

class RemindersFragment : Fragment() {

    private lateinit var reminderManager: ReminderManager
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: ReminderAdapter
    private lateinit var btnAdd: Button
    private lateinit var emptyView: LinearLayout

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_reminders, container, false)

        reminderManager = ReminderManager(requireContext())
        initViews(view)
        setupRecyclerView()
        loadReminders()

        return view
    }

    private fun initViews(view: View) {
        recyclerView = view.findViewById(R.id.recycler_view_reminders)
        btnAdd = view.findViewById(R.id.fab_add_reminder)
        emptyView = view.findViewById(R.id.empty_view)

        btnAdd.setOnClickListener {
            showAddReminderDialog()
        }
    }

    private fun setupRecyclerView() {
        adapter = ReminderAdapter(
            onToggle = { reminder ->
                lifecycleScope.launch {
                    reminderManager.toggleReminderEnabled(reminder.id)
                    loadReminders()
                }
            },
            onDelete = { reminder ->
                lifecycleScope.launch {
                    reminderManager.deleteReminder(reminder.id)
                    loadReminders()
                }
            },
            onItemClick = { reminder ->
                showAddReminderDialog(reminder)
            }
        )

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter
    }

    private fun loadReminders() {
        lifecycleScope.launch {
            val reminders = reminderManager.getReminders()
            adapter.submitList(reminders)

            if (reminders.isEmpty()) {
                recyclerView.visibility = View.GONE
                emptyView.visibility = View.VISIBLE
            } else {
                recyclerView.visibility = View.VISIBLE
                emptyView.visibility = View.GONE
            }
        }
    }

    private fun showAddReminderDialog(reminderToEdit: Reminder? = null) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_reminder, null)
        val etName = dialogView.findViewById<EditText>(R.id.et_reminder_name)
        val tvTime = dialogView.findViewById<TextView>(R.id.tv_reminder_time)
        val btnSelectTime = dialogView.findViewById<Button>(R.id.btn_select_time)

        val calendar = Calendar.getInstance()
        var hour = calendar.get(Calendar.HOUR_OF_DAY)
        var minute = calendar.get(Calendar.MINUTE)

        if (reminderToEdit != null) {
            etName.setText(reminderToEdit.name)
            val parts = reminderToEdit.time.split(":")
            if (parts.size == 2) {
                hour = parts[0].toInt()
                minute = parts[1].toInt()
            }
        }

        var selectedTime = String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
        tvTime.text = selectedTime

        btnSelectTime.setOnClickListener {
            TimePickerDialog(
                requireContext(),
                { _, h, m ->
                    hour = h
                    minute = m
                    selectedTime = String.format(Locale.getDefault(), "%02d:%02d", h, m)
                    tvTime.text = selectedTime
                },
                hour,
                minute,
                true
            ).show()
        }

        val title = if (reminderToEdit != null) "Ubah Pengingat" else "Tambah Pengingat"
        val positiveText = if (reminderToEdit != null) "Simpan" else "Tambah"

        val dialog = androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle(title)
            .setView(dialogView)
            .setPositiveButton(positiveText) { _, _ ->
                val name = etName.text.toString().trim()
                if (name.isNotEmpty()) {
                    lifecycleScope.launch {
                        if (reminderToEdit != null) {
                            reminderManager.updateReminder(
                                reminderToEdit.copy(name = name, time = selectedTime)
                            )
                        } else {
                            reminderManager.addReminder(
                                Reminder(
                                    id = System.currentTimeMillis().toString(),
                                    name = name,
                                    time = selectedTime,
                                    enabled = true
                                )
                            )
                        }
                        loadReminders()
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .create()

        dialog.show()

        // warna tombol biar keliatan
        dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE)
            .setTextColor(requireContext().getColor(R.color.green_700))

        dialog.getButton(android.app.AlertDialog.BUTTON_NEGATIVE)
            .setTextColor(requireContext().getColor(R.color.red_500))
    }
}
