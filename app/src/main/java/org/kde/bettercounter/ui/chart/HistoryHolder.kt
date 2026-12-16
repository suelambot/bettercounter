package org.kde.bettercounter.ui.chart

import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.kde.bettercounter.R
import org.kde.bettercounter.databinding.FragmentHistoryBinding
import org.kde.bettercounter.databinding.HistoryRowBinding
import org.kde.bettercounter.persistence.Entry

class HistoryHolder(
    private val binding: FragmentHistoryBinding,
) {
    private var refresh: Job? = null

    init {
        with(binding.header) {
            listOf(number, elapsed, total).forEach { it.setTypeface(it.typeface, Typeface.BOLD) }
        }
    }

    fun start(scope: CoroutineScope, entriesFlow: Flow<List<Entry>>) {
        stop()
        refresh = scope.launch {
            val entries = entriesFlow.first()
            binding.empty.isVisible = entries.isEmpty()
            binding.rows.isVisible = entries.isNotEmpty()
            if (entries.isEmpty()) return@launch

            val adapter = HistoryAdapter(entries.asReversed())
            binding.rows.adapter = adapter
            while (true) {
                delay(60_000)
                adapter.updateTime()
            }
        }
    }

    fun stop() {
        refresh?.cancel()
        binding.rows.adapter = null
    }
}

private class HistoryAdapter(private val entries: List<Entry>) :
    RecyclerView.Adapter<HistoryAdapter.Row>() {

    class Row(val binding: HistoryRowBinding) : RecyclerView.ViewHolder(binding.root)

    private var now = System.currentTimeMillis()

    fun updateTime() {
        now = System.currentTimeMillis()
        notifyItemRangeChanged(0, itemCount, now)
    }

    override fun getItemCount() = entries.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Row {
        return Row(HistoryRowBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    }

    override fun onBindViewHolder(holder: Row, position: Int) = with(holder.binding) {
        val time = entries[position].date.time
        val next = if (position == 0) now else entries[position - 1].date.time
        number.text = (entries.size - position).toString()
        elapsed.text = duration(next - time)
        total.text = duration(now - time)
    }

    private fun HistoryRowBinding.duration(millis: Long): String {
        val minutes = millis.coerceAtLeast(0) / 60_000
        return when {
            minutes == 0L -> root.context.getString(R.string.history_under_minute)
            minutes < 60 -> root.context.getString(R.string.history_minutes, minutes)
            else -> root.context.getString(R.string.history_hours, minutes / 60, minutes % 60)
        }
    }
}
