package org.kde.bettercounter.ui.main

import android.view.View
import androidx.recyclerview.widget.RecyclerView
import org.kde.bettercounter.R
import org.kde.bettercounter.persistence.CounterColors
import org.kde.bettercounter.persistence.CounterSummary
import org.kde.bettercounter.persistence.RepetitionProgress

internal val RepetitionProgress.iconRes: Int
    get() = if (repetitionsComplete) R.drawable.ic_check_repetitions else R.drawable.ic_repeat

internal val RepetitionProgress.descriptionRes: Int
    get() = if (repetitionsComplete) R.string.repetitions_complete else R.string.repetitions_progress

class EntryViewHolder(
    val binding: EntryBinding,
    private val onClickListener: (counter: CounterSummary) -> Unit,
    private val onIncrement: (counter: CounterSummary, tutorialAnchor: View) -> Unit,
    private val onDecrement: (counter: CounterSummary) -> Unit,
    private val onPickDate: (counter: CounterSummary) -> Unit,
    private val onDragRequest: (EntryViewHolder) -> Boolean
) : RecyclerView.ViewHolder(binding.root) {

    fun onBind(counter: CounterSummary) {
        binding.root.setBackgroundColor(counter.color.colorInt)
        val rippleRes = CounterColors.getInstance(binding.root.context).getRippleDrawableRes(counter.color)
        if (rippleRes != null) {
            binding.increaseButton.setBackgroundResource(rippleRes)
            binding.decreaseButton?.setBackgroundResource(rippleRes)
        } else {
            binding.increaseButton.background = null
            binding.decreaseButton?.background = null
        }
        binding.increaseButton.setOnClickListener {
            onIncrement(counter, binding.increaseButton)
        }
        binding.increaseButton.setOnLongClickListener {
            onPickDate(counter)
            true
        }
        binding.decreaseButton?.setOnClickListener { onDecrement(counter) }
        binding.draggableArea.setOnClickListener { onClickListener(counter) }
        binding.draggableArea.setOnLongClickListener { onDragRequest(this) }
        binding.nameText.text = counter.name
        val progress = counter.repetitionProgress
        binding.countText.text = progress?.cycleText ?: counter.getFormattedCount()

        val completed = progress?.cycleComplete ?: counter.isGoalMet()
        val checkDrawable = if (completed) R.drawable.ic_check else 0
        binding.countText.setCompoundDrawablesRelativeWithIntrinsicBounds(checkDrawable, 0, 0, 0)

        binding.repetitionsText.apply {
            visibility = if (progress == null) View.GONE else View.VISIBLE
            if (progress != null) {
                text = progress.repetitionsText
                contentDescription = context.getString(
                    progress.descriptionRes, progress.completedRepetitions, progress.repetitions
                )
                setCompoundDrawablesRelativeWithIntrinsicBounds(progress.iconRes, 0, 0, 0)
            }
        }

        val mostRecentDate = counter.mostRecent
        if (mostRecentDate != null) {
            binding.timestampText.referenceTime = mostRecentDate.time
            binding.decreaseButton?.isEnabled = true
        } else {
            binding.timestampText.referenceTime = -1L
            binding.decreaseButton?.isEnabled = false
        }
    }
}
