package org.kde.bettercounter.ui.main

import android.annotation.SuppressLint
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar
import io.github.douglasjunior.androidSimpleTooltip.SimpleTooltip.OnDismissListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.kde.bettercounter.R
import org.kde.bettercounter.boilerplate.DragAndSwipeTouchHelper
import org.kde.bettercounter.databinding.CompactFragmentEntryBinding
import org.kde.bettercounter.databinding.FragmentEntryBinding
import org.kde.bettercounter.persistence.CounterSummary
import org.kde.bettercounter.persistence.Tutorial
import org.kde.bettercounter.logic.CounterFilter
import org.kde.bettercounter.logic.DataAggregation
import org.kde.bettercounter.logic.VirtualFolders
import org.kde.bettercounter.logic.activeFolder
import org.kde.bettercounter.logic.reorderVisibleCounters
import java.util.Calendar
import java.util.Date

class EntryListViewAdapter(
    private val activity: MainActivity,
    private val viewModel: MainActivityViewModel,
    initialPath: List<String>,
    private val listObserver: EntryListObserver,
) : RecyclerView.Adapter<EntryViewHolder>(), DragAndSwipeTouchHelper.ListGesturesCallback {

    val coroutineScope = CoroutineScope(Dispatchers.Main)

    interface EntryListObserver {
        fun onItemSelected(position: Int, counter: CounterSummary)
        fun onSelectedItemUpdated(position: Int, counter: CounterSummary)
        fun onItemAdded(position: Int)
        fun onNavigate()
        fun onFolderChanged(title: String?, canGoUp: Boolean)
        fun cancelFilter()
    }

    var currentSelectedCounterName: String? = null

    fun clearItemSelected() {
        currentSelectedCounterName = null
    }

    private val inflater: LayoutInflater = LayoutInflater.from(activity)
    private var counters: MutableList<String> = mutableListOf()
    private var filteredCounters: MutableList<String> = mutableListOf()
    private val counterFilter = CounterFilter()

    private var folders = viewModel.folderSeparator()?.let { VirtualFolders(it, initialPath) }
    private val activeFolder get() = counterFilter.activeFolder(folders)
    val newCounterPrefix get() = activeFolder?.counterPrefix.orEmpty()
    val folderPath get() = folders?.path.orEmpty()
    internal val folderAdapter = FolderAdapter { name ->
        activeFolder?.open(name)
        navigate()
    }

    fun goUp() {
        activeFolder?.up()
        navigate()
    }

    fun updateFolderSettings() {
        val separator = viewModel.folderSeparator()
        if (separator == folders?.separator) return
        folders = separator?.let { VirtualFolders(it) }
        navigate()
    }

    private fun navigate() {
        clearItemSelected()
        refreshFilter()
        listObserver.onNavigate()
    }

    fun displayName(name: String) = activeFolder?.displayName(name) ?: name

    private fun listPosition(name: String) = folderAdapter.itemCount + filteredCounters.indexOf(name)

    override fun getItemCount(): Int = filteredCounters.size

    override fun getItemViewType(position: Int): Int =
        if (viewModel.isMinusButtonShown()) 1 else 0

    private val touchHelper = ItemTouchHelper(DragAndSwipeTouchHelper(this))

    override fun onAttachedToRecyclerView(view: RecyclerView) {
        touchHelper.attachToRecyclerView(view)
        super.onAttachedToRecyclerView(view)
    }

    init {
        viewModel.observeCounterChange(object : MainActivityViewModel.CounterObserver {

            fun observeNewCounter(counterName: String) {
                coroutineScope.launch {
                    viewModel.getCounterSummary(counterName).collect {
                        val position = filteredCounters.indexOf(it.name)
                        if (position >= 0) {
                            notifyItemChanged(position, Unit)
                            if (currentSelectedCounterName == it.name) {
                                listObserver.onSelectedItemUpdated(folderAdapter.itemCount + position, it)
                            }
                        }
                    }
                }
            }

            @SuppressLint("NotifyDataSetChanged")
            override fun onInitialCountersLoaded() {
                activity.runOnUiThread {
                    counters = viewModel.getCounterList().toMutableList()
                    refreshFilter()
                    for (counterName in counters) {
                        observeNewCounter(counterName)
                    }
                }
            }

            override fun onCounterAdded(counterName: String) {
                activity.runOnUiThread {
                    cancelFilter()
                    counters.add(counterName)
                    if (folders == null) {
                        filteredCounters.add(counterName)
                        notifyItemInserted(filteredCounters.lastIndex)
                    } else {
                        folders?.showCounter(counterName)
                        refreshFilter()
                    }
                    observeNewCounter(counterName)
                    listObserver.onItemAdded(listPosition(counterName))
                }
            }

            override fun onCounterRemoved(counterName: String) {
                cancelFilter()
                val position = counters.indexOf(counterName)
                counters.removeAt(position)

                if (currentSelectedCounterName == counterName) {
                    currentSelectedCounterName = null
                }
                if (folders == null) {
                    filteredCounters.removeAt(position)
                    notifyItemRemoved(position)
                } else {
                    refreshFilter()
                }
            }

            override fun onCounterRenamed(oldName: String, newName: String) {
                cancelFilter()
                val position = counters.indexOf(oldName)
                counters[position] = newName
                if (folders == null) {
                    filteredCounters[position] = newName
                    notifyItemChanged(position, Unit)
                } else {
                    folders?.showCounter(newName)
                    refreshFilter()
                }
                if (currentSelectedCounterName == oldName) {
                    currentSelectedCounterName = newName
                    listObserver.onSelectedItemUpdated(listPosition(newName), viewModel.getCounterSummary(newName).value)
                }

            }

            override fun onCounterDecremented(counterName: String, oldEntryDate: Date) {
                Snackbar.make(
                    activity.binding.snackbar,
                    activity.getString(R.string.decreased_entry, counterName),
                    Snackbar.LENGTH_LONG
                )
                    .setAction(R.string.undo) {
                        viewModel.incrementCounter(counterName, oldEntryDate)
                    }
                    .show()
            }
        })
    }

    private fun cancelFilter() {
        applyFilter("")
        listObserver.cancelFilter()
    }

    fun applyFilter(query: String, regexEnabled: Boolean = false): Boolean {
        val update = counterFilter.update(query, regexEnabled)
        if (update == CounterFilter.Update.Changed) {
            refreshFilter()
            if (folders != null) activity.binding.recycler.scrollToPosition(0)
        }
        return update != CounterFilter.Update.Invalid
    }

    private fun refreshFilter() {
        val folder = activeFolder
        val listing = folder?.list(counters)
        folderAdapter.names = listing?.folders.orEmpty()
        filteredCounters = listing?.counters ?: counterFilter.filter(counters)
        listObserver.onFolderChanged(folder?.title, folder != null && folder.path.isNotEmpty())
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EntryViewHolder {
        val binding = if (viewModel.isMinusButtonShown()) {
            EntryBinding(FragmentEntryBinding.inflate(inflater, parent, false))
        } else {
            EntryBinding(CompactFragmentEntryBinding.inflate(inflater, parent, false))
        }
        return EntryViewHolder(
            binding,
            ::selectCounter,
            ::incrementCounter,
            ::decrementCounter,
            ::pickDate,
            ::dragRequested,
        )
    }

    private fun incrementCounter(counter: CounterSummary, tutorialAnchor: View) {
        viewModel.incrementCounter(counter.name)
        if (!viewModel.isTutorialShown(Tutorial.PICK_DATE)) {
            viewModel.setTutorialShown(Tutorial.PICK_DATE)
            Tutorial.PICK_DATE.show(activity, tutorialAnchor)
        }
    }

    private fun decrementCounter(counter: CounterSummary) {
        viewModel.decrementCounter(counter.name)
    }

    private fun pickDate(counter: CounterSummary) {
        activity.lifecycleScope.launch {
            val entries = viewModel.getAllEntriesSortedByDate(counter.name).first()
            val calendarDecorator = CalendarDecorator(DataAggregation.computeHasEntriesByDay(entries))
            if (!activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) ||
                activity.supportFragmentManager.isStateSaved
            ) {
                return@launch
            }
            showDateTimePicker(activity, Calendar.getInstance(), calendarDecorator) { pickedDateTime ->
                viewModel.incrementCounter(counter.name, pickedDateTime.time)
            }
        }
    }

    fun selectCounter(counter: CounterSummary) {
        currentSelectedCounterName = counter.name
        listObserver.onItemSelected(listPosition(counter.name), counter)
    }

    override fun onViewAttachedToWindow(holder: EntryViewHolder) {
        super.onViewAttachedToWindow(holder)
        if (canDrag() && filteredCounters.size > 1 && !viewModel.isTutorialShown(Tutorial.DRAG)) {
            viewModel.setTutorialShown(Tutorial.DRAG)
            showDragTutorial(holder)
        }
    }

    fun dragRequested(holder: EntryViewHolder): Boolean {
        if (canDrag()) {
            touchHelper.startDrag(holder)
            return true
        }
        return false
    }

    fun showDragTutorial(holder: EntryViewHolder, onDismissListener: OnDismissListener? = null) {
        Tutorial.DRAG.show(activity, holder.binding.countText, onDismissListener)
    }

    fun showPickDateTutorial(holder: EntryViewHolder, onDismissListener: OnDismissListener? = null) {
        Tutorial.PICK_DATE.show(activity, holder.binding.increaseButton, onDismissListener)
    }

    override fun onBindViewHolder(holder: EntryViewHolder, position: Int) {
        val counterName = filteredCounters[position]
        val counter = viewModel.getCounterSummary(counterName).value
        holder.onBind(counter, displayName(counterName))
    }

    override fun onMove(fromPosition: Int, toPosition: Int) {
        if (fromPosition !in filteredCounters.indices || toPosition !in filteredCounters.indices) return
        filteredCounters.add(toPosition, filteredCounters.removeAt(fromPosition))
        notifyItemMoved(fromPosition, toPosition)
        // Do not store individual movements, store the final result in `onDragEnd`
    }

    override fun onDragStart(viewHolder: RecyclerView.ViewHolder?) {
        @Suppress("DEPRECATION")
        (viewHolder as? EntryViewHolder)?.binding?.root?.performHapticFeedback(
            HapticFeedbackConstants.LONG_PRESS,
            HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING,
        )
    }

    override fun onDragEnd(viewHolder: RecyclerView.ViewHolder?) {
        counters = reorderVisibleCounters(counters, filteredCounters)
        viewModel.saveCounterOrder(counters.toList())
    }

    fun firstVisibleCounter() = filteredCounters.firstOrNull()

    fun canDrag(): Boolean {
        return counterFilter.isEmpty
    }
}
