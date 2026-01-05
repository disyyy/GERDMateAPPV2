package com.gerdcare.app.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.gerdcare.app.R
import com.gerdcare.app.adapters.HistoryAdapter
import com.gerdcare.app.database.AppDatabase
import com.gerdcare.app.database.entities.WaterLogEntity
import com.gerdcare.app.models.DailySummary
import com.gerdcare.app.repository.GerdRepository
import com.gerdcare.app.utils.DummyDataManager
import com.gerdcare.app.utils.InsightEngine
import com.gerdcare.app.utils.PdfGenerator
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class HistoryFragment : Fragment() {

    private lateinit var repository: GerdRepository
    private lateinit var dummyManager: DummyDataManager
    private lateinit var adapter: HistoryAdapter

    private lateinit var barChart: BarChart
    private lateinit var lineChart: LineChart

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_history, container, false)

        val db = AppDatabase.getDatabase(requireContext())
        repository = GerdRepository(db)
        dummyManager = DummyDataManager(requireContext(), repository)

        setupViews(view)
        loadData(view)

        return view
    }

    private fun setupViews(view: View) {
        val recycler = view.findViewById<RecyclerView>(R.id.recycler_history)
        barChart = view.findViewById(R.id.chart_water)
        lineChart = view.findViewById(R.id.chart_mood)

        val btnPdf = view.findViewById<View>(R.id.btn_pdf)

        adapter = HistoryAdapter()
        recycler.layoutManager = LinearLayoutManager(requireContext())
        recycler.adapter = adapter

        btnPdf.setOnClickListener {
            exportPdf()
        }
    }

    /* ===================== PDF ===================== */

    private fun exportPdf() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val chartBitmap = withContext(Dispatchers.Main) {
                    if (barChart.data != null && barChart.data.entryCount > 0)
                        barChart.chartBitmap
                    else null
                }

                val waterLogs = repository.getLast7DaysWaterLogs()
                val symptomLogs = repository.getAllSymptomLogs()

                val symptomMap = symptomLogs
                    .groupBy { dateKey(it.timestamp) }
                    .mapValues { it.value.map { s -> s.severity }.average().toFloat() }

                val waterMap = waterLogs.associate { it.date to it.count }
                val dates = (waterMap.keys + symptomMap.keys).distinct().sortedDescending()

                val summaries = dates.map {
                    DailySummary(
                        date = formatDate(it),
                        waterCount = waterMap[it] ?: 0,
                        avgSymptomSeverity = symptomMap[it]
                    )
                }

                val pdf = PdfGenerator(requireContext())
                    .generateWeeklyReport(summaries, chartBitmap)

                withContext(Dispatchers.Main) {
                    openPdf(pdf)
                }

            } catch (_: Exception) { }
        }
    }

    private fun openPdf(file: File) {
        val uri = FileProvider.getUriForFile(
            requireContext(),
            "${requireContext().packageName}.fileprovider",
            file
        )

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(intent)
    }

    /* ===================== DATA ===================== */

    private fun loadData(view: View) {
        lifecycleScope.launch {
            val waterLogs = repository.getLast7DaysWaterLogs()
            val symptomLogs = repository.getAllSymptomLogs()

            val symptomMap = symptomLogs
                .groupBy { dateKey(it.timestamp) }
                .mapValues { it.value.map { s -> s.severity }.average().toFloat() }

            updateWaterChart(waterLogs)
            updateMoodChart(symptomMap)

            val waterMap = waterLogs.associate { it.date to it.count }
            val dates = (waterMap.keys + symptomMap.keys).distinct().sortedDescending()

            val list = dates.map {
                DailySummary(
                    date = formatDate(it),
                    waterCount = waterMap[it] ?: 0,
                    avgSymptomSeverity = symptomMap[it]
                )
            }

            adapter.submitList(list)

            val insight = InsightEngine().analyze(list)
            view.findViewById<TextView>(R.id.tv_insight_title).text = insight.title
            view.findViewById<TextView>(R.id.tv_insight_message).text = insight.message
        }
    }

    /* ===================== CHART ===================== */

    private fun updateWaterChart(logs: List<WaterLogEntity>) {
        val entries = logs.sortedBy { it.date }.mapIndexed { i, l ->
            BarEntry(i.toFloat(), l.count.toFloat())
        }
        barChart.data = BarData(BarDataSet(entries, "Air"))
        barChart.invalidate()
    }

    private fun updateMoodChart(map: Map<String, Float>) {
        val entries = map.entries.sortedBy { it.key }.mapIndexed { i, e ->
            Entry(i.toFloat(), e.value)
        }
        if (entries.isEmpty()) return
        lineChart.data = LineData(LineDataSet(entries, "Mood"))
        lineChart.invalidate()
    }

    /* ===================== DATE ===================== */

    private fun dateKey(ts: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(ts))

    private fun formatDate(raw: String): String =
        try {
            val i = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val o = SimpleDateFormat("EEEE, dd MMM", Locale("id", "ID"))
            o.format(i.parse(raw)!!)
        } catch (_: Exception) {
            raw
        }
}
