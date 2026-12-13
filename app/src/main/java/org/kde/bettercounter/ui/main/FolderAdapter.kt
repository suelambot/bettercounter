package org.kde.bettercounter.ui.main

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import org.kde.bettercounter.databinding.FolderRowBinding

internal class FolderAdapter(private val open: (String) -> Unit) : RecyclerView.Adapter<FolderAdapter.Holder>() {
    class Holder(val binding: FolderRowBinding) : RecyclerView.ViewHolder(binding.root)

    var names: List<String> = emptyList()
        set(value) {
            if (field == value) return
            field = value
            notifyDataSetChanged()
        }

    override fun getItemCount() = names.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(FolderRowBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val name = names[position]
        holder.binding.folderName.text = name
        holder.binding.folderName.setOnClickListener { open(name) }
        holder.binding.divider.visibility = if (position == names.lastIndex) View.VISIBLE else View.GONE
    }
}
